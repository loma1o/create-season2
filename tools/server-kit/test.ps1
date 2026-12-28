param([Parameter(Mandatory=$true)][string]$WorkPath,
      [Parameter(Mandatory=$true)][string]$JavaPath,
      [Parameter(Mandatory=$true)][string]$BootstrapPath,
      [Parameter(Mandatory=$true)][string]$InstallerPath)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$template = Join-Path $PSScriptRoot 'template'
$repo = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$production = Join-Path $template 'server.ps1'
$tokens = $null; $errors = $null
$ast = [Management.Automation.Language.Parser]::ParseFile($production, [ref]$tokens, [ref]$errors)
if ($errors.Count) { throw ($errors | Out-String) }
# Load only our trusted function definitions: do NOT run the production entrypoint.
foreach ($node in $ast.EndBlock.Statements) {
    if ($node -is [Management.Automation.Language.FunctionDefinitionAst]) {
        . ([scriptblock]::Create($node.Extent.Text))
    }
}
$script:assertions = 0
function Expect([bool]$Condition, [string]$Message) {
    if (-not $Condition) { throw "Assertion failed: $Message" }
    $script:assertions++
}
function Expect-Failure([scriptblock]$Code, [string]$Message) {
    $failed = $false
    try { & $Code } catch { $failed = $true }
    Expect $failed $Message
}
function New-Case([string]$Name) {
    $script:root = Join-Path $WorkPath ($Name + '-' + [Guid]::NewGuid().ToString('N').Substring(0,8))
    $script:runtime = Join-Path $root 'runtime'
    New-Item -ItemType Directory -Force -Path (Join-Path $runtime 'world') | Out-Null
    Copy-Item -LiteralPath (Join-Path $template 'Create-Friends-1024.zip') -Destination $root
    Copy-Item -LiteralPath $BootstrapPath -Destination (Join-Path $root 'packwiz-installer-bootstrap.jar')
    Copy-Item -LiteralPath $InstallerPath -Destination (Join-Path $root 'packwiz-installer.jar')
    $script:manifest = Get-Content -LiteralPath (Join-Path $template 'kit.json') -Raw | ConvertFrom-Json
    $script:settings = @{java=$JavaPath; autoUpdate=$true}
    $script:stateFile = Join-Path $runtime '.friends-applied.json'
    $script:blockedFile = Join-Path $root 'UPDATE-INCOMPLETE.txt'
    $script:Offline = $false
    $script:java = 'Fake-Java'
    $script:updateFails = $false
    $script:fixturePack = Join-Path $root 'fixture-pack.toml'
    Copy-Item -LiteralPath (Join-Path $repo 'test/pack.toml') -Destination $fixturePack
    $script:fixturePreset = Join-Path $root 'fixture-preset.json'
    $script:fixturePin = Join-Path $root 'fixture-pin.toml'
    Copy-Item -LiteralPath (Join-Path $repo 'test/config/paxi/datapacks/create-friends-1024.pw.toml') -Destination $fixturePin
    Copy-Item -LiteralPath (Join-Path $repo 'test/config/reterraforged/presets/Create Friends 1024.json') -Destination $fixturePreset
    Write-Utf8 (Join-Path $runtime 'world/level.dat') 'FAKE WORLD - NO MINECRAFT'
    $script:updates = 0
}
function Invoke-WebRequest {
    param([switch]$UseBasicParsing, [string]$Uri, [string]$OutFile)
    if ($Uri -like '*pack.toml*') { Copy-Item -LiteralPath $fixturePack -Destination $OutFile -Force }
    elseif ($Uri -like '*Create%20Friends%201024.json*') { Copy-Item -LiteralPath $fixturePreset -Destination $OutFile -Force }
    elseif ($Uri -like '*create-friends-1024.pw.toml*') { Copy-Item -LiteralPath $fixturePin -Destination $OutFile -Force }
    else { throw "Unexpected network operation blocked by test: $Uri" }
}
function Fake-Java {
    $script:updates++
    if ($updateFails) { $global:LASTEXITCODE = 7; return }
    $folder = Join-Path $runtime 'config/reterraforged/presets'
    New-Item -ItemType Directory -Force -Path $folder | Out-Null
    Copy-Item -LiteralPath $fixturePreset -Destination (Join-Path $folder 'Create Friends 1024.json') -Force
    $global:LASTEXITCODE = 0
}

New-Case 'update'
Update-Pack
Expect ($updates -eq 1) 'updater invoked once'
Expect (-not (Test-Path -LiteralPath $blockedFile)) 'successful transaction unblocked'
$fixtureVersion = [regex]::Match((Get-Content -LiteralPath $fixturePack -Raw), '(?m)^version\s*=\s*"([^"]+)"').Groups[1].Value
Expect ($fixtureVersion.Length -gt 0) 'baseline version present'
Expect ((Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json).version -eq $fixtureVersion) 'applied version recorded'
Expect ((Get-Content -LiteralPath (Join-Path $runtime 'world/level.dat') -Raw) -eq 'FAKE WORLD - NO MINECRAFT') 'world preserved'
$archives = @(Get-ChildItem -LiteralPath (Join-Path $root 'backups') -Filter '*.zip')
Expect ($archives.Count -eq 1) 'full snapshot exists'
$zip = [IO.Compression.ZipFile]::OpenRead($archives[0].FullName)
try { Expect (@($zip.Entries | Where-Object { $_.FullName.Replace('\','/') -eq 'world/level.dat' }).Count -eq 1) 'snapshot includes world' } finally { $zip.Dispose() }
Update-Pack
Expect ($updates -eq 1) 'same revision skips mutating updater'
Expect (@(Get-ChildItem -LiteralPath (Join-Path $root 'backups') -Filter '*.zip').Count -eq 1) 'same revision skips duplicate backup'
Update-Pack -VerifyFiles
Expect ($updates -eq 2) 'explicit Update verifies even the same revision'
Expect (@(Get-ChildItem -LiteralPath (Join-Path $root 'backups') -Filter '*.zip').Count -eq 2) 'explicit file verification has its own backup'
Write-Utf8 (Join-Path $runtime 'server.properties') "level-name=world`nview-distance=8`n"
Ensure-Defaults
Expect ((Get-Content -LiteralPath (Join-Path $runtime 'server.properties') -Raw) -match 'view-distance=8') 'operator settings preserved'
$oldState = Get-Content -LiteralPath $stateFile -Raw
$nextVersion = $fixtureVersion + '-fixture'
Write-Utf8 $fixturePack ((Get-Content -LiteralPath $fixturePack -Raw).Replace(('version = "' + $fixtureVersion + '"'), ('version = "' + $nextVersion + '"')))
$script:updateFails = $true
Expect-Failure { Update-Pack } 'nonzero updater fails'
Expect (Test-Path -LiteralPath $blockedFile) 'failed update blocks later startup'
Expect ((Get-Content -LiteralPath $stateFile -Raw) -eq $oldState) 'failed update does not claim applied version'
$script:updateFails = $false
Update-Pack
Expect (-not (Test-Path -LiteralPath $blockedFile)) 'successful retry clears transaction marker'
Expect ((Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json).version -eq $nextVersion) 'retry records correct revision'

New-Case 'loader-change'
Write-Utf8 $fixturePack ((Get-Content -LiteralPath $fixturePack -Raw).Replace($manifest.neoforge, '21.1.9999'))
Expect-Failure { Update-Pack } 'loader changes need new kit'
Expect ($updates -eq 0) 'loader gate precedes updater'

New-Case 'preset-change'
Write-Utf8 $fixturePreset '{}'
Expect-Failure { Update-Pack } 'preset source changes need new kit'
Expect ($updates -eq 0) 'preset gate precedes updater'

New-Case 'preset-surface-change'
Write-Utf8 $fixturePin ('hash = "' + ('0' * 64) + '"')
Expect-Failure { Update-Pack } 'archive changed with identical preset source'
Expect ($updates -eq 0) 'archive gate precedes installer'
Expect (-not (Test-Path -LiteralPath $blockedFile)) 'archive gate does not strand a previously installed pack'

New-Case 'locked-world'
$session = Join-Path $runtime 'world/session.lock'
Write-Utf8 $session 'locked'
$held = [IO.File]::Open($session, [IO.FileMode]::Open, [IO.FileAccess]::ReadWrite, [IO.FileShare]::None)
try { Expect-Failure { Assert-Stopped } 'running world lock prevents mutation' } finally { $held.Dispose() }
Write-Utf8 (Join-Path $runtime 'server.properties') 'level-name=../../elsewhere'
Expect-Failure { Assert-Stopped } 'world path traversal rejected'

New-Case 'java-and-eula'
Assert-Java
Expect ([IO.Path]::GetFullPath($script:java) -eq [IO.Path]::GetFullPath($JavaPath)) 'real Java 21 detected without game startup'
Copy-Item -LiteralPath $production -Destination $root
Write-Utf8 (Join-Path $root 'kit.json') ($manifest | ConvertTo-Json)
Write-Utf8 (Join-Path $root 'settings.json') ($settings | ConvertTo-Json)
Write-Utf8 $stateFile (@{minecraft=$manifest.minecraft; neoforge=$manifest.neoforge} | ConvertTo-Json)
Ensure-Defaults
# A real entrypoint invocation must stop before any Java server invocation.
& powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root 'server.ps1') -Action Start -Offline
Expect ($LASTEXITCODE -eq 1) 'production entrypoint refuses unaccepted EULA'
Expect (-not (Test-Path -LiteralPath (Join-Path $runtime 'logs'))) 'no Minecraft logs/world startup'
Write-Utf8 $blockedFile 'interrupted update'
$blockedOutput = & powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root 'server.ps1') -Action Start -Offline
Expect ($LASTEXITCODE -eq 1 -and ($blockedOutput -join ' ') -match 'update is incomplete') 'production Offline Start refuses interrupted update before EULA'
Remove-Item -LiteralPath $blockedFile
& powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root 'server.ps1') -Action Check
Expect ($LASTEXITCODE -eq 0) 'production Check succeeds offline'
$rootLock = [IO.File]::Open((Join-Path $root '.server-kit.lock'), [IO.FileMode]::Open, [IO.FileAccess]::ReadWrite, [IO.FileShare]::None)
try {
    & powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root 'server.ps1') -Action Check
    Expect ($LASTEXITCODE -eq 1) 'second kit invocation blocked'
} finally { $rootLock.Dispose() }
Write-Utf8 (Join-Path $root 'Create-Friends-1024.zip') 'bad archive'
& powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root 'server.ps1') -Action Check
Expect ($LASTEXITCODE -eq 1) 'tampered bundled preset rejected'
Write-Host ("PASS: $assertions assertions. Web/updater mocked; only Java -version executed. No Minecraft startup.")
