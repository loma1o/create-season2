param(
    [Parameter(Mandatory=$true)][string]$ModsDir,
    [Parameter(Mandatory=$true)][string]$MinecraftJar,
    [Parameter(Mandatory=$true)][string]$NeoForgeJar,
    [Parameter(Mandatory=$true)][string]$DatapacksDir,
    [string]$PresetZip = (Join-Path $PSScriptRoot '../server-kit/template/Create-Friends-1024.zip')
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$packs = Join-Path $repo 'test/config/paxi/datapacks'
$tags = @{}; $structures = @{}; $sets = @{}; $biomes = @{}; $sources = @{}; $cache = @{}
$kinds = '^data/[^/]+/(?:tags/worldgen/biome|worldgen/(?:structure|structure_set|biome))/.+\.json$'
function Check($condition, [string]$label) { if (!$condition) { throw $label } }
function Get-Pin($meta, [string]$dir) {
    $text = [IO.File]::ReadAllText($meta.FullName)
    $file = [regex]::Match($text, '(?m)^filename = "([^"]+)"').Groups[1].Value
    $format = [regex]::Match($text, '(?m)^hash-format = "([^"]+)"').Groups[1].Value
    $hash = [regex]::Match($text, '(?m)^hash = "([^"]+)"').Groups[1].Value
    $path = Join-Path $dir $file
    if (!(Test-Path -LiteralPath $path)) { $path = Join-Path $repo "artifacts/$file" }
    Check (Test-Path -LiteralPath $path) "Missing pinned file $file"
    return @{path=$path; format=$format; hash=$hash}
}
function Add-Data([string]$path, $obj, [string]$source) {
    if ($path -match '^data/([^/]+)/tags/worldgen/biome/(.+)\.json$') {
        $id = $Matches[1] + ':' + $Matches[2]
        if (!$tags.ContainsKey($id) -or $obj['replace']) { $tags[$id] = [Collections.Generic.List[string]]::new() }
        foreach ($v in $obj['values']) {
            if ($v -is [string]) { $tags[$id].Add($v) } elseif ($v.id) { $tags[$id].Add([string]$v.id) }
        }
        foreach ($v in $obj['remove']) {
            if ($v -is [string]) { $tags[$id].Add('!' + $v) } elseif ($v.id) { $tags[$id].Add('!' + [string]$v.id) }
        }
    } elseif ($path -match '^data/([^/]+)/worldgen/structure/(.+)\.json$') {
        $id = $Matches[1] + ':' + $Matches[2]; $structures[$id] = $obj; $sources[$id] = $source
    } elseif ($path -match '^data/([^/]+)/worldgen/structure_set/(.+)\.json$') {
        $sets[$Matches[1] + ':' + $Matches[2]] = $obj
    } elseif ($path -match '^data/([^/]+)/worldgen/biome/(.+)\.json$') {
        $biomes[$Matches[1] + ':' + $Matches[2]] = $true
    }
}
function Read-Entry($entry) {
    $reader = [IO.StreamReader]::new($entry.Open())
    try { return ($reader.ReadToEnd() | ConvertFrom-Json -AsHashtable -Depth 100) } finally { $reader.Dispose() }
}
function Apply-Filters($packMeta) {
    foreach ($filter in $packMeta.filter.block) {
        foreach ($map in @(@{data=$sets;path='worldgen/structure_set'},@{data=$structures;path='worldgen/structure'},@{data=$tags;path='tags/worldgen/biome'},@{data=$biomes;path='worldgen/biome'})) {
            foreach ($id in @($map.data.Keys)) {
                $parts = $id.Split(':',2); $path = $map.path + '/' + $parts[1] + '.json'
                if ((!$filter.namespace -or $parts[0] -cmatch ('^(?:' + $filter.namespace + ')$')) -and
                    (!$filter.path -or $path -cmatch ('^(?:' + $filter.path + ')$'))) { $map.data.Remove($id) }
            }
        }
    }
}
function Read-Zip([string]$path, $pin = $null) {
    $zip = [IO.Compression.ZipFile]::OpenRead($path)
    try {
        $entries = @($zip.Entries | Where-Object FullName -match $kinds)
        if ($pin -and $entries.Count) {
            Check ((Get-FileHash -LiteralPath $path -Algorithm $pin.format).Hash.ToLowerInvariant() -eq $pin.hash) "Worldgen archive pin mismatch: $([IO.Path]::GetFileName($path))"
        }
        $meta = $zip.GetEntry('pack.mcmeta'); if ($meta) { Apply-Filters (Read-Entry $meta) }
        foreach ($entry in $entries) { Add-Data $entry.FullName (Read-Entry $entry) ([IO.Path]::GetFileName($path)) }
        foreach ($entry in $zip.Entries | Where-Object FullName -match '^META-INF/jarjar/.+\.jar$') {
            $memory = [IO.MemoryStream]::new(); $stream = $entry.Open()
            try {
                $stream.CopyTo($memory); $memory.Position = 0
                $nested = [IO.Compression.ZipArchive]::new($memory,[IO.Compression.ZipArchiveMode]::Read,$true)
                try {
                    $extra = @($nested.Entries | Where-Object FullName -match $kinds)
                    foreach ($e in $extra) {
                        Check ($e.FullName -eq 'data/blueprint/worldgen/biome/original_source_marker.json') "New nested worldgen resource requires load-order review: $($e.FullName)"
                        Add-Data $e.FullName (Read-Entry $e) 'nested Blueprint'
                    }
                } finally { $nested.Dispose() }
            } finally { $stream.Dispose(); $memory.Dispose() }
        }
    } finally { $zip.Dispose() }
}
Read-Zip $MinecraftJar; Read-Zip $NeoForgeJar
$modPins = Get-ChildItem (Join-Path $repo 'test/mods') -Filter '*.pw.toml' | ForEach-Object { Get-Pin $_ $ModsDir }
foreach ($pin in $modPins | Sort-Object { [IO.Path]::GetFileName($_.path) }) { Read-Zip $pin.path $pin }
Read-Zip $PresetZip
$order = [IO.File]::ReadAllText((Join-Path $packs '../datapack_load_order.json')) | ConvertFrom-Json
$packPins = @{}
foreach ($f in Get-ChildItem $packs -Filter '*.pw.toml') {
    $name = [regex]::Match([IO.File]::ReadAllText($f.FullName), '(?m)^filename = "([^"]+)"').Groups[1].Value
    if ($order.loadOrder -contains $name) { $packPins[$name] = Get-Pin $f $DatapacksDir }
}
foreach ($name in $order.loadOrder) {
    if ($name.EndsWith('.zip')) { Check ($packPins.ContainsKey($name)) "Missing datapack pin $name"; Read-Zip $packPins[$name].path $packPins[$name]; continue }
    $dir = Join-Path $packs $name
    Apply-Filters ([IO.File]::ReadAllText((Join-Path $dir 'pack.mcmeta')) | ConvertFrom-Json)
    $len = (Resolve-Path $dir).Path.Length + 1
    foreach ($file in Get-ChildItem $dir -Recurse -File) {
        $path = $file.FullName.Substring($len).Replace('\','/')
        if ($path -match $kinds) { Add-Data $path ([IO.File]::ReadAllText($file.FullName) | ConvertFrom-Json -Depth 100 -AsHashtable) $name; continue }
        if ($path -notmatch '^data/([^/]+)/worldgen/(structure|structure_set)/(.+)\.json\.patch$') { continue }
        $id = $Matches[1] + ':' + $Matches[3]; $map = if ($Matches[2] -eq 'structure') { $structures } else { $sets }
        Check ($map.ContainsKey($id)) "Missing patch base $id"
        foreach ($op in ([IO.File]::ReadAllText($file.FullName) | ConvertFrom-Json -Depth 100 -AsHashtable)) {
            Check ($op.op -in @('replace','add','remove')) "Unsupported structure patch op: $($op.op)"
            $parts = $op.path.TrimStart('/').Split('/'); $node = $map[$id]
            for ($i=0; $i -lt $parts.Length-1; $i++) { $node = if ($node -is [array]) { $node[[int]$parts[$i]] } else { $node[$parts[$i]] } }
            if ($op.op -eq 'remove') { Check ($node -isnot [array]) 'Array remove requires review'; $node.Remove($parts[-1]); continue }
            if ($node -is [array]) { $node[[int]$parts[-1]] = $op.value } else { $node[$parts[-1]] = $op.value }
        }
    }
}
function Resolve-Tag([string]$id,[Collections.Generic.HashSet[string]]$seen) {
    if (!$id.StartsWith('#')) { if (!$id.Contains(':')) { return 'minecraft:' + $id }; return $id }
    $id = $id.Substring(1); if (!$id.Contains(':')) { $id = 'minecraft:' + $id }
    if ($cache.ContainsKey($id)) { return $cache[$id] }
    Check ($seen.Add($id)) "Cyclic biome tag: $id"
    $result = [Collections.Generic.HashSet[string]]::new()
    # NeoForge 21.1.268 TagLoader appends removal entries after each pack's values.
    # Removal of a tag subtracts its resolved holders, not the literal tag reference.
    foreach ($value in $tags[$id]) {
        $remove = $value.StartsWith('!')
        $target = if ($remove) { $value.Substring(1) } else { $value }
        foreach ($biome in Resolve-Tag $target $seen) {
            if ($remove) { $null = $result.Remove($biome) } else { $null = $result.Add($biome) }
        }
    }
    $null = $seen.Remove($id); $cache[$id] = @($result); return $cache[$id]
}
function Resolve-Holder($holder) {
    if ($holder -is [string]) { Resolve-Tag $holder ([Collections.Generic.HashSet[string]]::new()) }
    elseif ($holder -is [array]) { foreach ($v in $holder) { Resolve-Holder $v } }
    elseif ($holder -is [System.Collections.IDictionary]) {
        switch ($holder.type) {
            'neoforge:or' { Resolve-Holder $holder.values }
            'neoforge:and' {
                $items = @($holder.values)
                if ($items.Count) { $result = [Collections.Generic.HashSet[string]]::new([string[]]@(Resolve-Holder $items[0])); foreach ($v in $items | Select-Object -Skip 1) { $result.IntersectWith([string[]]@(Resolve-Holder $v)) }; @($result) }
            }
            'neoforge:not' { $result = [Collections.Generic.HashSet[string]]::new([string[]]@($biomes.Keys)); $result.ExceptWith([string[]]@(Resolve-Holder $holder.value)); @($result) }
            default { throw "Unhandled biome holder type $($holder.type)" }
        }
    }
}
$ocean = [Collections.Generic.HashSet[string]]::new()
foreach ($id in @('#minecraft:is_ocean','#minecraft:is_deep_ocean','#c:is_ocean','#c:ocean','#c:is_deep_ocean','#c:deep_ocean','#c:shallow_ocean','#forge:is_ocean','#forge:is_deep_ocean')) {
    foreach ($b in Resolve-Holder $id) { $null = $ocean.Add($b) }
}
$active = [Collections.Generic.HashSet[string]]::new()
foreach ($set in $sets.Values) { foreach ($e in $set.structures) { if ($e.structure) { $null = $active.Add([string]$e.structure) } } }
$reasons = [ordered]@{
    marine=@('betterarcheology:underwater_0','betterarcheology:underwater_1','betterarcheology:underwater_2','betterarcheology:underwater_3','cataclysm:acropolis','cataclysm:sunken_city','hybrid_aquatic:whale_fall','idas:iceandfire/sirens_cove','idas:sunken_ship/sunken_ship','idas:sunken_ship/sunken_ship_coral','idas:sunken_ship/sunken_ship_ruins','integrated_villages:pirate_village','irons_spellbooks:impaled_icebreaker','minecraft:monument','minecraft:ocean_ruin_cold','minecraft:ocean_ruin_warm','minecraft:ruined_portal_ocean','minecraft:shipwreck','nova_structures:conduit_ruin','nova_structures:trident_trial_monument','supplementaries:galleon')
    airborne=@('aeronauticsdiscovery:balloon_loot','integrated_villages:airship_village')
    underground=@('cataclysm:ancient_factory','caverns_and_chasms:tin_monolith','minecraft:mineshaft','minecraft:stronghold','mowziesmobs:wrought_chamber')
    nativeDryCheck=@('mowziesmobs:frostmaw_spawn','mowziesmobs:monastery','mowziesmobs:umvuthana_grove','supplementaries:road_sign')
}
$expected = @($reasons.Values | ForEach-Object { $_ } | Sort-Object)
$matches = @(); $inactive = @()
foreach ($id in $structures.Keys | Sort-Object) {
    $oceanBiomes = @(Resolve-Holder $structures[$id].biomes | Where-Object { $ocean.Contains($_) })
    if ($oceanBiomes.Count) { if ($active.Contains($id)) { $matches += $id } else { $inactive += $id } }
}
"Definitions=$($structures.Count) tags=$($tags.Count) biomes=$($biomes.Count) effectiveSets=$($sets.Count) reachable=$($active.Count) oceanBiomes=$($ocean.Count)"
foreach ($category in $reasons.Keys) { "$category=$($reasons[$category].Count)" }
"Ocean candidates active=$($matches.Count), inactive=$($inactive -join ',')"
Check (!(Compare-Object @($matches | Sort-Object) $expected)) "Ocean structure eligibility changed; review added or removed IDs: $(Compare-Object @($matches | Sort-Object) $expected | Out-String)"
foreach ($id in @('ars_additions:nexus_tower','ars_additions:ruined_portal')) { Check ($active.Contains($id) -and $matches -notcontains $id) "Ars land structure eligibility regression: $id" }
foreach ($id in @('arphex:crawling_castle','arphex:spider_cave')) { Check (!$active.Contains($id)) "ArPhEx structure set no longer filtered: $id" }
foreach ($id in @('caverns_and_chasms:forge','caverns_and_chasms:vault','minecraft:trial_chambers')) { Check ($active.Contains($id) -and $matches -notcontains $id) "Existing friends_caves ocean exclusion regressed: $id" }
# Runtime guards were reviewed in these particular mod versions; review again after updating.
Check ($sources['mowziesmobs:frostmaw_spawn'] -eq 'mowziesmobs-1.21.1-1.8.2.jar') 'Review the Mowzie biome, water and height checks after updating'
Check ($sources['supplementaries:road_sign'] -eq 'supplementaries-1.21.1-4.1.9-neoforge.jar') 'Review the road sign height and fluid checks after updating'
Check ($sources['caverns_and_chasms:tin_monolith'] -eq 'caverns_and_chasms-1.21.1-3.1.2.jar') 'Review Tin Monolith underground bounds after updating'
'PASS: no unreviewed ocean-eligible structure starts from effective structure sets'
