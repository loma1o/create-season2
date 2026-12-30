param(
    [Parameter(Mandatory=$true)][string]$ModsDir,
    [Parameter(Mandatory=$true)][string]$MinecraftJar
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$pack = Join-Path $repo 'test/config/paxi/datapacks'
function Check($condition, [string]$label) { if (!$condition) { throw $label } }
function Pinned([string]$name) {
    $pin = [IO.File]::ReadAllText((Join-Path $repo "test/mods/$name.pw.toml"))
    $file = [regex]::Match($pin, '(?m)^filename = "([^"]+)"').Groups[1].Value
    $format = [regex]::Match($pin, '(?m)^hash-format = "([^"]+)"').Groups[1].Value
    $hash = [regex]::Match($pin, '(?m)^hash = "([^"]+)"').Groups[1].Value
    $path = Join-Path $ModsDir $file
    Check ((Get-FileHash -LiteralPath $path -Algorithm $format).Hash.ToLowerInvariant() -eq $hash) "$name pin mismatch"
    return $path
}
function ReadJson($archive, [string]$entry) {
    $record = $archive.GetEntry($entry)
    if (!$record) { throw "Missing $entry" }
    $reader = [IO.StreamReader]::new($record.Open())
    try { return ($reader.ReadToEnd() | ConvertFrom-Json -AsHashtable -Depth 100) } finally { $reader.Dispose() }
}
$ars = [IO.Compression.ZipFile]::OpenRead((Pinned 'ars-additions'))
$elemental = [IO.Compression.ZipFile]::OpenRead((Pinned 'ars-elemental'))
$vanilla = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $MinecraftJar).Path)
$terralith = [IO.Compression.ZipFile]::OpenRead((Pinned 'terralith'))
try {
    $tag = 'data/ars_additions/tags/worldgen/biome/has_structure/ruined_portal.json'
    $ocean = '#minecraft:has_structure/ruined_portal_ocean'
    $source = ReadJson $ars $tag
    $target = [IO.File]::ReadAllText((Join-Path $pack "friends_magic_compat/$tag")) | ConvertFrom-Json -AsHashtable
    Check ($target.replace -eq $true) 'Paxi must replace the Ars portal tag (not append)'
    Check ($source.values -contains $ocean) 'Upstream ocean reference changed; review'
    Check ((@($source.values | Where-Object { $_ -ne $ocean }) -join '|') -ceq ($target.values -join '|')) 'Unexpected removal or addition of Ars land-biome references'
    Check ($target.values -notcontains $ocean) 'Ocean reference remains'
    $towerTag = 'data/ars_additions/tags/worldgen/biome/has_structure/nexus_tower.json'
    $tower = ReadJson $ars $towerTag
    Check ($tower.values -contains '#ars_additions:has_structure/ruined_portal' -and $tower.values -contains '#minecraft:has_structure/end_city') 'Nexus inheritance or End route changed'
    $elementalTower = ReadJson $elemental $towerTag
    Check ($elementalTower.values.Count -eq 5) 'Ars Elemental contribution changed; review'
    Check (!(Test-Path (Join-Path $pack "friends_magic_compat/$towerTag"))) 'Do not replace Nexus directly: preserve End and Elemental contributions'
    foreach ($structure in @('ruined_portal','nexus_tower')) {
        $definition = ReadJson $ars "data/ars_additions/worldgen/structure/$structure.json"
        Check ($definition.step -eq 'surface_structures' -and $definition.terrain_adaptation -eq 'beard_thin' -and $definition.project_start_to_heightmap -eq 'WORLD_SURFACE_WG') "$structure upstream generation semantics changed"
    }
    $nativeOcean = ReadJson $vanilla 'data/minecraft/tags/worldgen/biome/has_structure/ruined_portal_ocean.json'
    Check ($nativeOcean.values -contains '#minecraft:is_ocean') 'Expected native ocean portal remains eligible'
    $nativeStructure = ReadJson $vanilla 'data/minecraft/worldgen/structure/ruined_portal_ocean.json'
    Check ($nativeStructure.biomes -eq $ocean) 'Vanilla ocean portal tag changed'
    Check (!(Test-Path (Join-Path $pack 'friends_magic_compat/data/minecraft/tags/worldgen/biome/has_structure/ruined_portal_ocean.json'))) 'Vanilla marine portals must remain untouched'
    foreach ($ref in $target.values) {
        $name = $ref.Replace('#minecraft:', '')
        $file = "data/minecraft/tags/worldgen/biome/$name.json"
        $values = (ReadJson $vanilla $file).values
        if ($terralith.GetEntry($file)) { $values += (ReadJson $terralith $file).values }
        Check (!($values | Where-Object { $_ -match '(?:ocean|trench|coral_reef)' })) "Retained biome tag $ref contains an ocean reference"
    }
    $order = [IO.File]::ReadAllText((Join-Path $pack '../datapack_load_order.json')) | ConvertFrom-Json
    Check ($order.loadOrder -contains 'friends_magic_compat') 'Existing loaded datapack contains the fix'
    'PASS: pinned Ars land-only portal tag; inherited Nexus; End/Elemental and vanilla ocean eligibility retained'
} finally { $ars.Dispose(); $elemental.Dispose(); $vanilla.Dispose(); $terralith.Dispose() }
