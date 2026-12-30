param(
    [Parameter(Mandatory=$true)][string]$ModsDir,
    [Parameter(Mandatory=$true)][string]$Javap,
    [string]$PresetZip = (Join-Path $PSScriptRoot '../../tools/server-kit/template/Create-Friends-1024.zip')
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
function Check($condition, [string]$label) { if (!$condition) { throw $label } }
function Pinned([string]$name) {
    $meta = [IO.File]::ReadAllText((Join-Path $repo "test/mods/$name.pw.toml"))
    $filename = [regex]::Match($meta, '(?m)^filename = "([^"]+)"').Groups[1].Value
    $format = [regex]::Match($meta, '(?m)^hash-format = "([^"]+)"').Groups[1].Value
    $hash = [regex]::Match($meta, '(?m)^hash = "([^"]+)"').Groups[1].Value
    $path = Join-Path $ModsDir $filename
    Check ((Get-FileHash -LiteralPath $path -Algorithm $format).Hash.ToLowerInvariant() -eq $hash) "$name pin mismatch"
    return $path
}
function ReadData([string]$jar, [string]$path) {
    $zip = [IO.Compression.ZipFile]::OpenRead($jar)
    try {
        $entry = $zip.GetEntry($path)
        Check ($null -ne $entry) "Missing $path"
        $reader = [IO.StreamReader]::new($entry.Open())
        try { return $reader.ReadToEnd() | ConvertFrom-Json -Depth 100 -AsHashtable } finally { $reader.Dispose() }
    } finally { $zip.Dispose() }
}
function Bytecode([string]$jar, [string]$className) {
    $lines = & $Javap -p -c -classpath $jar $className
    Check ($LASTEXITCODE -eq 0) "javap failed: $className"
    return $lines -join "`n"
}
$outer = Pinned 'thaumaturge'
$mirror = Pinned 'create-thaumaturgy'
$iron = Pinned 'irons-spells-n-spellbooks'
$ars = Pinned 'ars-nouveau'
$arphex = Pinned 'arphex'
$abyss = Pinned 'create-deep-seas'
$botania = Pinned 'botania-revived'
$weather = Pinned 'advanced-weather'
$rtf = Pinned 'reterraforged'

foreach ($spec in @(
    @($outer,'thaumaturge','outer_lands','outer_lands','thaumaturge:outer_lands'),
    @($mirror,'create_thaumaturgy','mirror_depth','mirror_depth','minecraft:flat'),
    @($iron,'irons_spellbooks','pocket_dimension','pocket_dimension_type','minecraft:flat')
)) {
    $stem = ReadData $spec[0] "data/$($spec[1])/dimension/$($spec[2]).json"
    $type = ReadData $spec[0] "data/$($spec[1])/dimension_type/$($spec[3]).json"
    Check ($stem.type -eq "$($spec[1]):$($spec[3])" -and $stem.generator.type -eq $spec[4]) "Changed generator: $($spec[2])"
    Check (!$type.has_skylight) "Weatherless contract changed: $($spec[2])"
    if ($spec[4] -eq 'minecraft:flat') {
        Check ($stem.generator.settings.biome -eq 'minecraft:the_void') "Pocket biome changed: $($spec[2])"
        Check (@($stem.generator.settings.layers | Where-Object height -gt 0).Count -eq 0) "Pocket terrain changed: $($spec[2])"
    }
}
$generator = Bytecode $outer 'com.leclowndu93150.thaumaturge.content.eldritch.labyrinth.world.OuterLandsChunkGenerator'
foreach ($method in @('applyCarvers','buildSurface','createStructures')) {
    Check ($generator -match "(?m)^  public void $method\([^\r\n]+;\n\s+Code:\n\s+0: return$") "Outer Lands $method is no longer a no-op"
}
$jarType = ReadData $ars 'data/ars_nouveau/dimension_type/jar.json'
Check (!$jarType.has_skylight) 'Planarium should remain weatherless'
$manager = Bytecode $ars 'com.hollingsworth.arsnouveau.common.block.tile.PlanariumTile$DimManager'
Check ($manager -match 'PlanariumChunkGenerator' -and $manager -match 'DimensionManager.getOrCreateLevel') 'Planarium dynamic registration changed'
$generator = Bytecode $ars 'com.hollingsworth.arsnouveau.common.world.dimension.PlanariumChunkGenerator'
Check ($generator -match 'java/util/concurrent/CompletableFuture.completedFuture' -and $generator -match '(?m)^  public void applyCarvers\([^\r\n]+;\n\s+Code:\n\s+0: return$') 'Planarium should not use ordinary terrain'

$filter = [IO.File]::ReadAllText((Join-Path $repo 'test/config/paxi/datapacks/friends_nature/pack.mcmeta')) | ConvertFrom-Json -AsHashtable
foreach ($name in @('the_crawling','the_webrooms')) {
    $null = ReadData $arphex "data/arphex/dimension/$name.json"
    foreach ($kind in @('dimension','dimension_type')) {
        $blocked = @($filter.filter.block | Where-Object { 'arphex' -match $_.namespace -and "$kind/$name.json" -match $_.path })
        Check ($blocked.Count -gt 0) "Unexpectedly enabled ArPhEx $kind/$name"
    }
}
$stem = ReadData $abyss 'data/create_abyss/dimension/abyss.json'
Check (@($stem.'neoforge:conditions' | Where-Object config_key -eq 'enableAbyssDimension').Count -eq 1) 'Abyss development guard changed'
$code = Bytecode $abyss 'com.maxenonyme.createsubmarine.submarine.system.ConfigCondition'
Check ($code -match 'enableAbyssDimension' -and $code -match 'CreateAbyss.enabled') 'Abyss condition changed'
$code = Bytecode $abyss 'com.maxenonyme.theabyss.CreateAbyss'
Check ($code -match '(?s)public static boolean enabled\(\);\s+Code:\s+0: getstatic[^\n]+FMLEnvironment.production[^\n]+\n\s+3: ifne\s+10\s+6: iconst_1\s+7: goto\s+11\s+10: iconst_0\s+11: ireturn') 'Abyss production guard changed'
$stem = ReadData $botania 'data/botania/dimension/skybox.json'
Check (@($stem.'neoforge:conditions' | Where-Object module -eq 'skybox').Count -eq 1) 'Skybox module guard changed'
Check ([IO.File]::ReadAllText((Join-Path $repo 'test/config/botania-common.toml')) -match '(?m)^\s*skybox\s*=\s*false\s*$') 'Skybox activated; review weatherless policy'
$weatherless = Bytecode $weather 'net.antopfr.advancedweather.weather.Weatherless'
Check ($weatherless -match 'DimensionType.hasSkyLight' -and $weatherless -match 'DimensionType.hasCeiling') 'Custom dimension weather gate changed'

$preset = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $PresetZip).Path)
try {
    $dimensions = @($preset.Entries | Where-Object FullName -match '^data/[^/]+/dimension(?:_type)?/.+\.json$' | ForEach-Object FullName)
    Check (($dimensions -join '|') -eq 'data/minecraft/dimension_type/overworld.json') 'RTF exports unexpected dimension type'
    $settings = @($preset.Entries | Where-Object FullName -match '^data/[^/]+/worldgen/noise_settings/.+\.json$' | ForEach-Object FullName)
    Check (($settings -join '|') -eq 'data/minecraft/worldgen/noise_settings/overworld.json') 'RTF exports unexpected noise settings'
} finally { $preset.Dispose() }
$repair = Bytecode $rtf 'raccoonman.reterraforged.world.worldgen.CopiedNoiseSettings'
Check ($repair -match 'LevelStem.OVERWORLD' -and $repair -notmatch 'LevelStem\.(NETHER|END)') 'RTF repair scope changed'
'PASS: active magic dimensions use native custom/flat terrain; Planarium dynamic and weatherless; ArPhEx, Abyss and Skybox inactive by design; RTF repair stays Overworld-only.'
