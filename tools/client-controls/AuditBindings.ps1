param(
    [Parameter(Mandatory=$true)][string]$Manifest,
    [string]$Output
)
$ErrorActionPreference = 'Stop'
$rows = @(Import-Csv -LiteralPath $Manifest -Delimiter "`t")
if (!$rows.Count) { throw 'Empty key manifest' }
$columns = $rows[0].PSObject.Properties.Name
if ($columns -notcontains 'id') { throw 'Expected an id column' }
$keyColumn = if ($columns -contains 'serialized') { 'serialized' } elseif ($columns -contains 'native') { 'native' } elseif ($columns -contains 'default') { 'default' } else { throw 'Expected native or default bindings' }
if (@($rows | Where-Object { !$_.id -or !($_.$keyColumn) }).Count) { throw 'Missing id or key value' }
$bound = @($rows | Where-Object { $_.$keyColumn -ne 'key.keyboard.unknown' })
$groups = @($bound | Group-Object -Property $keyColumn | Where-Object Count -gt 1 | Sort-Object Name)
$physical = @($bound | Group-Object -Property { $_.$keyColumn.Split(':')[0] } | Where-Object { @($_.Group.$keyColumn | Sort-Object -Unique).Count -gt 1 } | Sort-Object Name)
$lines = [Collections.Generic.List[string]]::new()
$lines.Add("Registered mappings: $($rows.Count); bound: $($bound.Count); native unbound: $($rows.Count-$bound.Count).")
$lines.Add("Shared exact bindings: $($groups.Count) groups, $(($groups|Measure-Object Count -Sum).Sum) actions.")
$lines.Add('These are candidates, not proven double actions. A modifier, GUI, item, vehicle or explicit state may make them mutually exclusive; raw callbacks may ignore these distinctions.')
$lines.Add('')
foreach ($group in $groups) {
    $lines.Add("$($group.Name) ($($group.Count))")
    foreach ($row in $group.Group | Sort-Object id) {
        $parts=@($row.id)
        foreach($col in @('category','scope','context')) {if($columns -contains $col -and $row.$col){$parts += $row.$col}}
        $lines.Add('  '+($parts -join ' | '))
    }
}
$lines.Add('')
$lines.Add('Shared physical keys with distinct modifier combinations (check raw callbacks separately):')
foreach ($g in $physical) {
    $lines.Add("$($g.Name): "+(($g.Group.$keyColumn|Sort-Object -Unique)-join ', '))
}
if ($Output) { [IO.File]::WriteAllLines([IO.Path]::GetFullPath($Output), $lines, [Text.UTF8Encoding]::new($false)) }
$lines
