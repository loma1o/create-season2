param([string]$RepoRoot = (Split-Path -Parent $PSScriptRoot))
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$root = (Resolve-Path -LiteralPath $RepoRoot).Path
$versions = @{}
$dependencies = @()

function Field([string]$body, [string]$name) {
    $match = [regex]::Match($body, '(?m)^\s*' + [regex]::Escape($name) + '\s*=\s*"([^"]+)"')
    if ($match.Success) { return $match.Groups[1].Value }
    return ''
}

foreach ($meta in Get-ChildItem (Join-Path $root 'test/mods') -Filter 'friends*.pw.toml') {
    $body = [IO.File]::ReadAllText($meta.FullName)
    $filename = Field $body 'filename'
    if (!$filename.StartsWith('friends-') -or !(Field $body 'url').StartsWith('https://loma1o.github.io/create-season2/artifacts/')) { continue }
    $expectedHash = Field $body 'hash'
    $jar = Join-Path (Join-Path $root 'artifacts') $filename
    if (!(Test-Path -LiteralPath $jar)) { throw "Missing artifact $filename" }
    if ((Get-FileHash -LiteralPath $jar -Algorithm SHA256).Hash -ne $expectedHash) { throw "Artifact hash mismatch $filename" }
    $archive = [IO.Compression.ZipFile]::OpenRead($jar)
    try {
        $entry = $archive.GetEntry('META-INF/neoforge.mods.toml')
        if (!$entry) { throw "Missing mod metadata $filename" }
        $reader = [IO.StreamReader]::new($entry.Open())
        try { $toml = $reader.ReadToEnd() } finally { $reader.Dispose() }
        $sections = [regex]::Matches($toml, '(?ms)^\s*\[\[([^\]]+)\]\]\s*\r?\n(.*?)(?=^\s*\[\[|\z)')
        foreach ($section in $sections) {
            $heading = $section.Groups[1].Value
            $block = $section.Groups[2].Value
            $id = Field $block 'modId'
            if ($heading -eq 'mods') {
                $version = Field $block 'version'
                if (!$id -or !$version -or $versions.ContainsKey($id)) { throw "Invalid or duplicate mod metadata $filename $id" }
                $versions[$id] = $version
            } elseif ($heading.StartsWith('dependencies.') -and $id.StartsWith('friends_') -and (Field $block 'type') -eq 'required') {
                $dependencies += [pscustomobject]@{ Owner = $heading.Substring(13); Target = $id; Range = (Field $block 'versionRange') }
            }
        }
    } finally { $archive.Dispose() }
}

$errors = @()
foreach ($dependency in $dependencies) {
    if (!$versions.ContainsKey($dependency.Target)) { $errors += "$($dependency.Owner): missing $($dependency.Target)"; continue }
    $range = $dependency.Range
    $actual = $versions[$dependency.Target]
    if ($range -match '^\[([^,\]]+)\]$') {
        if ($actual -ne $Matches[1]) { $errors += "$($dependency.Owner): requires $($dependency.Target) $range, found $actual" }
    } else { throw "Review unsupported local dependency range: $($dependency.Owner) $($dependency.Target) $range" }
}
if ($errors.Count) { throw ($errors -join "`n") }
Write-Output "PASS $($versions.Count) pinned Friends mod versions, $($dependencies.Count) required inter-mod exact pins and artifact hashes"
