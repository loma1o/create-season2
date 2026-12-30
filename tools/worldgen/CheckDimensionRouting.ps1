param(
    [Parameter(Mandatory=$true)][string]$ModsDir,
    [Parameter(Mandatory=$true)][string]$MinecraftJar,
    [Parameter(Mandatory=$true)][string]$DatapacksDir,
    [string]$PresetZip = (Join-Path $PSScriptRoot '../../tools/server-kit/template/Create-Friends-1024.zip')
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$packs = Join-Path $repo 'test/config/paxi/datapacks'
function Check($condition, [string]$label) { if (!$condition) { throw $label } }
function Pinned([string]$meta, [string]$directory) {
    $text = [IO.File]::ReadAllText((Join-Path $repo $meta))
    $file = [regex]::Match($text, '(?m)^filename = "([^"]+)"').Groups[1].Value
    $format = [regex]::Match($text, '(?m)^hash-format = "([^"]+)"').Groups[1].Value
    $hash = [regex]::Match($text, '(?m)^hash = "([^"]+)"').Groups[1].Value
    $path = Join-Path $directory $file
    Check ((Get-FileHash -LiteralPath $path -Algorithm $format).Hash.ToLowerInvariant() -eq $hash) "$meta pin mismatch"
    return $path
}
$archives = @((Resolve-Path $MinecraftJar).Path)
foreach ($name in @('reterraforged','terralith','nullscape','northstar-redux')) {
    $archives += Pinned "test/mods/$name.pw.toml" $ModsDir
}
foreach ($name in @('amplified-nether','amplified-nether-height','northstar-mars-expansion','northstar-venus-expansion')) {
    $archives += Pinned "test/config/paxi/datapacks/$name.pw.toml" $DatapacksDir
}
$archives += (Resolve-Path $PresetZip).Path
$data = @{}; $rtf = @{}
foreach ($archive in $archives) {
    $zip = [IO.Compression.ZipFile]::OpenRead($archive)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -notmatch '^data/[^/]+/worldgen/(?:density_function|noise_settings|noise)/.+\.json$') { continue }
            $reader = [IO.StreamReader]::new($entry.Open())
            try { $data[$entry.FullName] = $reader.ReadToEnd() | ConvertFrom-Json -Depth 100 -AsHashtable } finally { $reader.Dispose() }
            if ($archive -eq $archives[-1]) { $rtf[$entry.FullName] = $true }
        }
        if ($archive -eq $archives[-1]) {
            $dimensions = @($zip.Entries | Where-Object FullName -match '^data/[^/]+/dimension(?:_type)?/.+\.json$' | ForEach-Object FullName)
            Check (($dimensions -join '|') -eq 'data/minecraft/dimension_type/overworld.json') 'RTF preset exports other dimension types'
            $settings = @($zip.Entries | Where-Object FullName -match '^data/[^/]+/worldgen/noise_settings/.+\.json$' | ForEach-Object FullName)
            Check (($settings -join '|') -eq 'data/minecraft/worldgen/noise_settings/overworld.json') 'RTF preset exports other noise settings'
        }
    } finally { $zip.Dispose() }
}
$src = Join-Path $packs 'season2_dimensions'
$prefix = (Resolve-Path $src).Path.Length + 1
foreach ($file in Get-ChildItem $src -Recurse -File) {
    $name = $file.FullName.Substring($prefix).Replace('\','/')
    if ($name -notmatch '^data/[^/]+/worldgen/(density_function|noise_settings|noise)/.+\.json(?:\.patch)?$') { continue }
    $obj = [IO.File]::ReadAllText($file.FullName) | ConvertFrom-Json -Depth 100 -AsHashtable
    if (!$name.EndsWith('.patch')) { $data[$name] = $obj; continue }
    $name = $name.Substring(0,$name.Length-6)
    # Wover's alternative amplified settings are not selected by the normal Nether stem.
    if ($name -eq 'data/wover/worldgen/noise_settings/amplified_nether.json' -and !$data.ContainsKey($name)) { continue }
    Check ($data.ContainsKey($name)) "Missing base $name"
    foreach ($op in $obj) {
        Check ($op.op -eq 'replace') "Unhandled patch operation $($op.op): $name"
        $parts = $op.path.TrimStart('/').Split('/')
        $node = $data[$name]
        for ($i=0; $i -lt $parts.Length-1; $i++) {
            $node = if ($node -is [array]) { $node[[int]$parts[$i]] } else { $node[$parts[$i]] }
            Check ($null -ne $node) "Missing patch path $name $($op.path)"
        }
        if ($node -is [array]) { $node[[int]$parts[-1]] = $op.value } else {
            Check ($node.Contains($parts[-1])) "Missing patch key $name $($op.path)"
            $node[$parts[-1]] = $op.value
        }
    }
}
function AllLeaves($obj) {
    if ($obj -is [System.Collections.IDictionary]) { foreach ($k in $obj.Keys) { AllLeaves $obj[$k] } }
    elseif ($obj -is [array]) { foreach ($value in $obj) { AllLeaves $value } }
    elseif ($obj -is [string]) { $obj }
}
function ItemKey([string]$kind,[string]$id) {
    $parts = if ($id.Contains(':')) { $id.Split(':',2) } else { @('minecraft',$id) }
    return "data/$($parts[0])/worldgen/$kind/$($parts[1]).json"
}
foreach ($id in @('minecraft:overworld','minecraft:nether','minecraft:end','northstar:moon','northstar:mercury','northstar:mars','northstar:venus','northstar:void')) {
    $queue = [Collections.Generic.Queue[string]]::new()
    $queue.Enqueue((ItemKey 'noise_settings' $id))
    $seen = [Collections.Generic.HashSet[string]]::new(); $overlap = @()
    while ($queue.Count) {
        $name = $queue.Dequeue()
        if (!$seen.Add($name)) { continue }
        Check ($data.ContainsKey($name)) "Missing $name"
        if ($rtf.ContainsKey($name)) { $overlap += $name }
        foreach ($leaf in AllLeaves $data[$name]) {
            foreach ($kind in @('density_function','noise')) {
                $key = ItemKey $kind $leaf
                if ($data.ContainsKey($key)) { $queue.Enqueue($key) }
            }
        }
    }
    if ($id -eq 'northstar:mars') {
        Check ($overlap.Count -gt 0) 'Mars intentionally shares active Overworld inputs; review an intentional isolation change'
    } elseif ($id -ne 'minecraft:overworld') {
        Check ($overlap.Count -eq 0) "$id unexpectedly depends on RTF preset data: $overlap"
    } else { Check ($overlap.Count -gt 0) 'Overworld lost RTF preset data' }
    "$id dependencies=$($seen.Count) RTF=$($overlap.Count)"
}
$overworld = $data['data/minecraft/worldgen/noise_settings/overworld.json']
$nether = $data['data/minecraft/worldgen/noise_settings/nether.json']
Check ($overworld.noise.min_y -eq -256 -and $overworld.noise.height -eq 1280 -and $overworld.sea_level -eq 144) 'Overworld preset shape changed'
Check ($nether.noise.height -eq 384 -and $nether.sea_level -eq 32) 'Nether noise settings no longer have height 384 and lava sea Y32'
$netherType = [IO.File]::ReadAllText((Join-Path $src 'data/minecraft/dimension_type/the_nether.json.patch')) | ConvertFrom-Json
Check (@($netherType | Where-Object { $_.path -eq '/height' -and $_.value -eq 384 }).Count -eq 1) 'Nether build height mismatch'
Check (@($netherType | Where-Object { $_.path -eq '/logical_height' -and $_.value -eq 384 }).Count -eq 1) 'Nether logical height mismatch'
'PASS: RTF isolation for normal Nether/End and Moon/Mercury/Venus/orbits; deliberate Mars dependency retained'
