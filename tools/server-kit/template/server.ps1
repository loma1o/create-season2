param(
    [ValidateSet('Install', 'Start', 'Update', 'Backup', 'Check')]
    [string]$Action = 'Check',
    [switch]$Offline
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$root = $PSScriptRoot
$runtime = Join-Path $root 'runtime'
$manifest = Get-Content -LiteralPath (Join-Path $root 'kit.json') -Raw | ConvertFrom-Json
$settings = Get-Content -LiteralPath (Join-Path $root 'settings.json') -Raw | ConvertFrom-Json
$stateFile = Join-Path $runtime '.friends-applied.json'
$blockedFile = Join-Path $root 'UPDATE-INCOMPLETE.txt'
$lock = $null

function Write-Utf8([string]$Path, [string]$Value) {
    [IO.File]::WriteAllText($Path, $Value, (New-Object Text.UTF8Encoding($false)))
}
function Assert-Hash([string]$Path, [string]$Hash) {
    if ((Get-FileHash -LiteralPath $Path -Algorithm SHA256).Hash -ne $Hash) {
        throw "SHA256 mismatch: $Path"
    }
}
function Get-Verified([string]$Url, [string]$Path, [string]$Hash) {
    if (Test-Path -LiteralPath $Path) { Assert-Hash $Path $Hash; return }
    $temp = "$Path.download"
    Invoke-WebRequest -UseBasicParsing -Uri $Url -OutFile $temp
    Assert-Hash $temp $Hash
    Move-Item -LiteralPath $temp -Destination $Path
}
function Assert-Java {
    $script:java = (Get-Command $settings.java -CommandType Application -ErrorAction Stop).Source
    $info = New-Object Diagnostics.ProcessStartInfo
    $info.FileName = $script:java
    $info.Arguments = '-version'
    $info.UseShellExecute = $false
    $info.CreateNoWindow = $true
    $info.WindowStyle = [Diagnostics.ProcessWindowStyle]::Hidden
    $info.RedirectStandardError = $true
    $info.RedirectStandardOutput = $true
    $process = [Diagnostics.Process]::Start($info)
    $output = $process.StandardError.ReadToEnd() + $process.StandardOutput.ReadToEnd()
    $process.WaitForExit()
    if ($process.ExitCode -ne 0 -or $output -notmatch 'version "21(?:\.|"|-)') {
        throw "Java 21 is required. Set java in settings.json to its java.exe. Detected: $output"
    }
    $process.Dispose()
}
function Get-WorldName {
    $name = 'world'
    $properties = Join-Path $runtime 'server.properties'
    if (Test-Path -LiteralPath $properties) {
        $matches = @(Get-Content -LiteralPath $properties | Where-Object { $_ -match '^level-name=' })
        if ($matches.Count) { $name = ($matches[-1] -split '=', 2)[1].Trim() }
    }
    if ($name -notmatch '^[A-Za-z0-9_-][A-Za-z0-9_.-]*$') {
        throw 'Use a simple relative level-name (letters, digits, dot, dash, underscore).'
    }
    return $name
}
function Assert-Stopped {
    $worldName = Get-WorldName
    $session = Join-Path (Join-Path $runtime $worldName) 'session.lock'
    if (Test-Path -LiteralPath $session) {
        $probe = [IO.File]::Open($session, [IO.FileMode]::Open, [IO.FileAccess]::ReadWrite, [IO.FileShare]::None)
        $probe.Dispose()
    }
}
function Backup-Runtime {
    Assert-Stopped
    $backups = Join-Path $root 'backups'
    New-Item -ItemType Directory -Force -Path $backups | Out-Null
    $destination = Join-Path $backups ((Get-Date -Format 'yyyyMMdd-HHmmss') + '-' + [Guid]::NewGuid().ToString('N').Substring(0,8) + '.zip')
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [IO.Compression.ZipFile]::CreateFromDirectory($runtime, $destination, [IO.Compression.CompressionLevel]::Fastest, $false)
    Write-Host "Full stopped-server backup: $destination"
    return $destination
}
function Ensure-Defaults {
    $properties = Join-Path $runtime 'server.properties'
    if (-not (Test-Path -LiteralPath $properties)) {
        Write-Utf8 $properties @"
motd=Create Friends - Test
server-ip=
server-port=25565
level-name=world
level-type=minecraft:normal
gamemode=survival
difficulty=normal
max-players=2147483647
view-distance=10
simulation-distance=6
online-mode=true
white-list=true
enforce-whitelist=true
enable-rcon=false
enable-query=false
enable-command-block=false
spawn-protection=0
allow-flight=true
"@
    }
    $jvm = Join-Path $runtime 'user_jvm_args.txt'
    if (-not (Test-Path -LiteralPath $jvm)) { Write-Utf8 $jvm "-Xms4G`n-Xmx16G`n" }
    $eula = Join-Path $runtime 'eula.txt'
    if (-not (Test-Path -LiteralPath $eula)) { Write-Utf8 $eula "# Read https://aka.ms/MinecraftEULA before accepting.`neula=false`n" }
}
function Ensure-Preset {
    $source = Join-Path $root 'Create-Friends-1024.zip'
    Assert-Hash $source $manifest.worldPresetSha256
    $folder = Join-Path $runtime 'config/paxi/datapacks'
    New-Item -ItemType Directory -Force -Path $folder | Out-Null
    $destination = Join-Path $folder 'Create-Friends-1024.zip'
    if (Test-Path -LiteralPath $destination) { Assert-Hash $destination $manifest.worldPresetSha256 }
    else { Copy-Item -LiteralPath $source -Destination $destination }
}
function Update-Pack([switch]$VerifyFiles) {
    Assert-Stopped
    if ($Offline) { throw 'Offline is supported only with Start or Check.' }
    # Fail before touching pack files when the loader or world preset needs a new kit.
    $cacheBust = '?friends=' + [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
    $packCheck = Join-Path $root 'pack.download.toml'
    Invoke-WebRequest -UseBasicParsing -Uri ($manifest.packUrl + $cacheBust) -OutFile $packCheck
    $text = [IO.File]::ReadAllText($packCheck)
    foreach ($pair in @(@('minecraft', $manifest.minecraft), @('neoforge', $manifest.neoforge))) {
        $pattern = '(?m)^' + $pair[0] + '\s*=\s*"' + [regex]::Escape($pair[1]) + '"\s*$'
        if ($text -notmatch $pattern) { throw 'Minecraft/NeoForge changed. Download a matching new server kit.' }
    }
    $packHash = (Get-FileHash -LiteralPath $packCheck -Algorithm SHA256).Hash.ToLowerInvariant()
    $versionMatch = [regex]::Match($text, '(?m)^version\s*=\s*"([^"]+)"')
    if (-not $versionMatch.Success) { throw 'Invalid pack version.' }
    $presetUrl = $manifest.packUrl.Substring(0, $manifest.packUrl.LastIndexOf('/') + 1) + 'config/reterraforged/presets/Create%20Friends%201024.json'
    $presetCheck = Join-Path $root 'preset-source.download'
    Invoke-WebRequest -UseBasicParsing -Uri ($presetUrl + $cacheBust) -OutFile $presetCheck
    Assert-Hash $presetCheck $manifest.presetSourceSha256
    # Identical generator settings can export different biome rules depending
    # on the loaded mods. Verify the actual server archive before updating.
    $pinUrl = $manifest.packUrl.Substring(0, $manifest.packUrl.LastIndexOf('/') + 1) + 'config/paxi/datapacks/create-friends-1024.pw.toml'
    $pinFile = Join-Path $root 'preset-pin.download.toml'
    Invoke-WebRequest -UseBasicParsing -Uri ($pinUrl + $cacheBust) -OutFile $pinFile
    $pin = [IO.File]::ReadAllText($pinFile)
    $hashes = [regex]::Matches($pin, '(?m)^hash\s*=\s*"([0-9a-f]{64})"\s*$')
    if ($hashes.Count -ne 1 -or $hashes[0].Groups[1].Value -ne $manifest.worldPresetSha256) {
        throw 'World generation archive changed. Download the matching server kit before updating.'
    }
    $old = $null
    if (Test-Path -LiteralPath $stateFile) { $old = Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json }
    $changed = $null -eq $old -or $old.packHash -ne $packHash
    if (-not $changed -and -not $VerifyFiles -and -not (Test-Path -LiteralPath $blockedFile)) {
        Ensure-Preset
        Ensure-Defaults
        Write-Host ('Pack revision unchanged: Test ' + $old.version)
        return
    }
    if ($changed -or $VerifyFiles -or (Test-Path -LiteralPath $blockedFile)) {
        if (@(Get-ChildItem -LiteralPath $runtime -Force).Count) { $null = Backup-Runtime }
    }
    # Remains on disk after any interrupted/failed update; Offline Start refuses it.
    Write-Utf8 $blockedFile 'Update in progress or failed. Re-run UPDATE.cmd successfully, or restore a full backup. Do not start run.bat directly.'
    $bootstrap = Join-Path $root 'packwiz-installer-bootstrap.jar'
    Get-Verified $manifest.bootstrapUrl $bootstrap $manifest.bootstrapSha256
    $installer = Join-Path $root 'packwiz-installer.jar'
    Get-Verified $manifest.packwizUrl $installer $manifest.packwizSha256
    Push-Location $runtime
    try {
        & $script:java -jar $bootstrap --bootstrap-no-update --bootstrap-main-jar $installer -g -s server ($manifest.packUrl + $cacheBust)
        if ($LASTEXITCODE -ne 0) { throw "Packwiz failed ($LASTEXITCODE). Server was not started." }
        # A concurrent publication must not be recorded as the previous revision.
        $afterFile = Join-Path $root 'pack-after.download.toml'
        Invoke-WebRequest -UseBasicParsing -Uri ($manifest.packUrl + '?friends=' + [Guid]::NewGuid().ToString('N')) -OutFile $afterFile
        if ((Get-FileHash -LiteralPath $afterFile -Algorithm SHA256).Hash -ne $packHash) { throw 'Pack changed during update. Re-run UPDATE.cmd.' }
        Assert-Hash (Join-Path $runtime 'config/reterraforged/presets/Create Friends 1024.json') $manifest.presetSourceSha256
        Ensure-Preset
        Ensure-Defaults
        $newState = @{packHash=$packHash; version=$versionMatch.Groups[1].Value; updatedUtc=[DateTime]::UtcNow.ToString('o'); minecraft=$manifest.minecraft; neoforge=$manifest.neoforge}
        Write-Utf8 $stateFile ($newState | ConvertTo-Json)
        Remove-Item -LiteralPath $blockedFile
    } finally { Pop-Location }
    Write-Host ('Pack synchronized: Test ' + $versionMatch.Groups[1].Value)
}
function Install-Loader {
    $argsPath = Join-Path $runtime ("libraries/net/neoforged/neoforge/" + $manifest.neoforge + '/win_args.txt')
    if (Test-Path -LiteralPath $argsPath) { return }
    $installer = Join-Path $root ('neoforge-' + $manifest.neoforge + '-installer.jar')
    Get-Verified $manifest.neoforgeUrl $installer $manifest.neoforgeSha256
    Push-Location $runtime
    try {
        & $script:java -jar $installer --installServer
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $argsPath)) { throw 'NeoForge installation failed.' }
    } finally { Pop-Location }
}
try {
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    $lock = [IO.File]::Open((Join-Path $root '.server-kit.lock'), [IO.FileMode]::OpenOrCreate, [IO.FileAccess]::ReadWrite, [IO.FileShare]::None)
    New-Item -ItemType Directory -Force -Path $runtime | Out-Null
    Assert-Stopped
    Assert-Java
    switch ($Action) {
        'Check' {
            Assert-Hash (Join-Path $root 'Create-Friends-1024.zip') $manifest.worldPresetSha256
            Write-Host 'Java 21 and bundled preset OK. No Minecraft was started.'
            if (Test-Path -LiteralPath $blockedFile) { throw 'An update is incomplete. Re-run UPDATE.cmd.' }
        }
        'Backup' { $null = Backup-Runtime }
        'Install' { Update-Pack; Install-Loader; Write-Host 'Installed. Read README-RU.txt, accept EULA, then use START.cmd.' }
        'Update' { Update-Pack -VerifyFiles; Install-Loader }
        'Start' {
            if (-not $Offline -and $settings.autoUpdate) { Update-Pack; Install-Loader }
            if (Test-Path -LiteralPath $blockedFile) { throw 'An update is incomplete. Re-run UPDATE.cmd.' }
            if (-not (Test-Path -LiteralPath $stateFile)) { throw 'Run INSTALL.cmd first.' }
            $applied = Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json
            if ($applied.minecraft -ne $manifest.minecraft -or $applied.neoforge -ne $manifest.neoforge) { throw 'Applied pack needs a matching kit.' }
            Ensure-Preset
            if (-not (Test-Path -LiteralPath (Join-Path $runtime 'eula.txt')) -or
                -not (Select-String -LiteralPath (Join-Path $runtime 'eula.txt') -Pattern '^eula=true\s*$' -Quiet)) {
                throw 'Read and accept the Minecraft EULA in runtime/eula.txt before starting.'
            }
            Push-Location $runtime
            try {
                # Same idempotent, pinned repairs as Docker, only after the EULA
                # and update guards and only in this kit's runtime directory.
                $repair = Join-Path $runtime 'config/friends/server-startup-fixes.jar'
                if (-not (Test-Path -LiteralPath $repair -PathType Leaf)) { throw 'Server repair package is missing. Run UPDATE.cmd.' }
                & $script:java '--add-exports' 'java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED' -jar $repair $runtime
                if ($LASTEXITCODE -ne 0) { throw 'Startup repair refused the installed files. See the messages above.' }
                Write-Host 'Starting Minecraft. Stop cleanly with the console command: stop'
                & $script:java '@user_jvm_args.txt' ('@libraries/net/neoforged/neoforge/' + $manifest.neoforge + '/win_args.txt') nogui
                if ($LASTEXITCODE -ne 0) { throw "Server exited with code $LASTEXITCODE. See runtime/logs and crash-reports." }
            } finally { Pop-Location }
        }
    }
} catch {
    Write-Host ('ERROR: ' + $_.Exception.Message) -ForegroundColor Red
    exit 1
} finally {
    if ($null -ne $lock) { $lock.Dispose() }
}
