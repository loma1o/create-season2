"""Offline pinned-input/resource/repair checks; no game/FML startup."""
import argparse
import copy
import hashlib
import io
import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import zipfile

REPO = Path(__file__).resolve().parents[2]


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def check_repair_upgrade(command, root, patches):
    """Replay the old shared-plan state and a later one-mod recipe change."""
    first, second = patches[:2]
    with tempfile.TemporaryDirectory(dir=root.parent) as temp:
        here = Path(temp)
        mods = here / 'mods'
        repair = here / '.friends-startup-repair'
        mods.mkdir()
        repair.mkdir()
        for item in (first, second):
            shutil.copyfile(root / 'mods' / item['file'], mods / item['file'])
            backup = item['sha256'] + '.jar'
            shutil.copyfile(root / repair.name / backup, repair / backup)
        state = repair / 'applied.properties'
        saved = (root / repair.name / state.name).read_bytes()
        legacy = re.sub(rb'\.plan=[0-9a-f]{64}', b'.plan=' + b'0' * 64, saved)
        assert saved != legacy
        state.write_bytes(legacy)
        path = mods / first['file']
        original = path.read_bytes()
        backup = repair / (first['sha256'] + '.jar')
        source = backup.read_bytes()

        def run(jar=command[-2], error=None):
            result = subprocess.run([*command[:-2], str(jar), str(here)], capture_output=True, text=True)
            if error is None:
                assert result.returncode == 0, result.stderr
            else:
                assert result.returncode != 0 and error in result.stderr, result.stderr
            return result.stdout

        # A previous plan never authorizes overwriting unknown local files.
        path.write_bytes(original + b'LOCAL-EDIT')
        run(error='Unexpected JAR version/local edits')
        assert path.read_bytes() == original + b'LOCAL-EDIT' and state.read_bytes() == legacy
        path.write_bytes(original)
        backup.write_bytes(source + b'CORRUPT')
        run(error='Backup hash mismatch')
        assert path.read_bytes() == original and state.read_bytes() == legacy
        backup.write_bytes(source)
        assert run().count('Revalidated existing repair:') == 2
        assert path.read_bytes() == original and run().count('Already verified:') == 2

        # A payload-only change must invalidate just its own patch, even
        # when the filenames and plan.properties are identical.
        updated = here / 'next.jar'
        with zipfile.ZipFile(command[-2]) as old, zipfile.ZipFile(updated, 'w') as new:
            for name in old.namelist():
                extra = b'\n' if name == 'replacement/0/0' else b''
                new.writestr(name, old.read(name) + extra)
        log = run(updated)
        assert 'Updated from verified backup: ' + first['file'] in log
        assert 'Already verified: ' + second['file'] in log
        assert path.read_bytes() != original and backup.read_bytes() == source
        assert run().count('Updated from verified backup:') == 1
        assert path.read_bytes() == original
        # Interruption between replacing a JAR and persisting its state.
        state.unlink()
        assert run().count('Revalidated existing repair:') == 2
        assert path.read_bytes() == original and run().count('Already verified:') == 2


def apply(value, operations):
    value = copy.deepcopy(value)
    for operation in operations:
        parts = [part.replace('~1', '/').replace('~0', '~') for part in operation['path'].split('/')[1:]]
        target = value
        for key in parts[:-1]:
            target = target[int(key)] if isinstance(target, list) else target[key]
        key = int(parts[-1]) if isinstance(target, list) else parts[-1]
        if operation['op'] == 'test':
            if target[key] != operation['value']:
                return value
        elif operation['op'] == 'remove':
            del target[key]
        elif operation['op'] in ('add', 'replace'):
            if operation['op'] == 'replace':
                assert key in target if isinstance(target, dict) else key < len(target)
            target[key] = operation['value']
        else:
            raise AssertionError(operation)
    return value


def validate(fixture, java):
    jars = json.loads((fixture / 'jars.json').read_text('utf-8'))
    output = REPO / 'test/config/paxi/datapacks/friends_startup_fixes'
    inputs = {}
    for path in jars.values():
        with zipfile.ZipFile(path) as jar:
            for name in jar.namelist():
                if (output / (name + '.patch')).is_file():
                    inputs.setdefault(name, []).append(json.loads(jar.read(name).decode('utf-8-sig')))
    count = 0
    decoded = {}
    for patch in output.rglob('*.json.patch'):
        name = patch.relative_to(output).as_posix().removesuffix('.patch')
        operations = json.loads(patch.read_text('utf-8'))
        assert name in inputs, name
        for value in inputs[name]:
            result = apply(value, operations)
            assert result != value, name
            decoded[name] = result
            count += 1
    patch_count = len(list(output.rglob('*.json.patch')))
    assert patch_count == 321, patch_count
    for name, items in {
        'data/ecologics/loot_table/blocks/pale_moss_layer.json': [
            'ecologics:pale_moss_layer', 'minecraft:pale_moss_block', 'minecraft:pale_moss_carpet'],
        'data/caverns_and_chasms/loot_table/blocks/resin_brick.json': ['minecraft:resin_brick'],
    }.items():
        upstream, = inputs[name]
        expected = copy.deepcopy(upstream)
        expected.setdefault('neoforge:conditions', []).extend(
            {'type': 'neoforge:item_exists', 'item': item} for item in items)
        assert decoded[name] == expected, name
    food = 'data/relaxed_aoc/diet/foods/ingredients.json'
    original, = inputs[food]
    expected = copy.deepcopy(original)
    index, = [i for i, row in enumerate(original) if row['source_item'] == 'create_cheese:grana_panado']
    with zipfile.ZipFile(next(p for p in jars.values() if Path(p).name.startswith('create_cheese_factory-'))) as jar:
        cheese = json.loads(jar.read('data/create_cheese/recipe/grana_padano_recipe.json'))['output']['id']
    assert cheese == 'create_cheese:grana_padano'
    expected[index]['source_item'] = cheese
    assert decoded[food] == expected and sum(x['source_item'] == cheese for x in expected) == 1
    reordered = list(reversed(original))
    assert apply(reordered, json.loads((output / (food + '.patch')).read_text('utf-8'))) == reordered
    def data_map(owner, kind):
        path = output / f'data/{owner}/data_maps/block/{kind}.json'
        data = json.loads(path.read_text('utf-8'))
        assert set(data) == {'values'}, path
        return data['values']

    smelters = data_map('thaumaturge', 'smelter_stats')
    with zipfile.ZipFile(next(p for p in jars.values() if Path(p).name.startswith('ThaumicAdditions-'))) as jar:
        assert smelters == json.loads(jar.read('data/thaumadds/data_maps/block/smelter_stats.json'))['values']
    assert {k: v['smelt_interval'] for k, v in smelters.items()} == {
        'thaumadds:mithrillium_smelter': 20, 'thaumadds:adaminite_smelter': 10, 'thaumadds:mithminite_smelter': 5}
    wall = 'amendments:caverns_and_chasms/wall_'
    lanterns = [wall + stage + 'copper_lantern' for stage in ('', 'exposed_', 'weathered_', 'oxidized_')]
    assert data_map('neoforge', 'oxidizables') == {
        a: {'next_oxidation_stage': b} for a, b in zip(lanterns, lanterns[1:])}
    assert data_map('neoforge', 'waxables') == {
        key: {'waxed': key.replace(wall, wall + 'waxed_')} for key in lanterns}
    filters = json.loads((output / 'pack.mcmeta').read_text('utf-8'))['filter']['block']
    for source, target, kind in [('thaumadds', 'thaumaturge', 'smelter_stats'),
                                 ('amendments', 'neoforge', 'oxidizables'), ('amendments', 'neoforge', 'waxables')]:
        for owner in (source, target):
            filtered = any(re.fullmatch(row['namespace'], owner) and
                           re.fullmatch(row['path'], f'data_maps/block/{kind}.json') for row in filters)
            assert filtered == (owner == source)
    # Create Metalwork shadows these Create recipes with disabled conditions.
    # Validate our complete definitions independently of mod ordering.
    silver = list((output / 'data/create/recipe').rglob('*silver*.json'))
    assert len(silver) == 3, silver
    for path in silver:
        value = json.loads(path.read_text('utf-8'))
        assert value['neoforge:conditions'] == [{'type': 'neoforge:mod_loaded', 'modid': 'galosphere'}]
        assert value.get('ingredients', [value.get('ingredient')]) == [{'item': 'create:crushed_raw_silver'}]
        decoded[path.relative_to(output).as_posix()] = value
    assert decoded['data/createcafe/recipe/compat/mana_infusion/mana_berries.json']['output'] == {'id':'createcafe:mana_berries', 'count':1}
    for heat in ('smelting','blasting'):
        assert decoded[f'data/create/recipe/{heat}/silver_ingot_compat_galosphere.json']['result']['id'] == 'occultism:silver_ingot'
    assert decoded['data/create/recipe/splashing/galosphere/crushed_raw_silver.json']['results'][0] == {'id':'occultism:silver_nugget','count':9}
    for boss in ('ancient_remnant','ender_guardian','leviathan','netherite_monstrosity'):
        assert decoded[f'data/cataclysm_spellbooks/loot_table/entities/additional_{boss}_loot.json']['type'] == 'minecraft:entity'
    assert decoded['data/aquamirae/loot_table/stashes/treasure_pouch.json']['pools'][0]['entries'][0]['value'] == 'friends:stashes/pouch_gold'
    outfits = json.loads((output/'data/mcamobcompat/skins/clothing/neutral.json').read_text())
    assert len(outfits) == len({row['id'] for row in outfits}) == 220
    assert all(row['exclude'] and row['profession'] for row in outfits)
    drinks = json.loads((output/'data/smarterfarmers/tags/item/villagers_cant_eat.json').read_text())
    assert not drinks['replace'] and len(set(drinks['values'])) == 57
    assert all(item.startswith('createcafe:') for item in drinks['values'])
    prefix = 'data/createsprings/recipe/sequenced_assembly/'
    for key in ('pse', 'punchcard'):
        value = decoded[prefix + key + '.json']
        assert 'transitionalItem' not in value and 'id' in value['transitional_item']
        for node in [value, *value['sequence']]:
            assert all('id' in result and 'item' not in result for result in node['results'])
    value = decoded['data/createfood/recipe/brewinandchewin/fermenting/vinegar_from_fermenting.json']
    assert value['ingredients'] == [{'tag': 'c:sugar'}] * 2 + [{'tag': 'c:fruits'}] * 2
    # Keep the upstream hashed tag encoding used by Brewin's fluid codec.
    assert value['base_fluid']['ingredient']['tag'] == '#c:water'
    with zipfile.ZipFile(next(p for p in jars.values() if 'createdeco-' in Path(p).name.lower())) as jar:
        assert json.loads(jar.read('data/createdeco/recipe/placard.json'))['ingredients'][1] == {'item': 'minecraft:white_dye'}
    assert decoded['data/brewinandchewin/recipe/pizza_from_dough.json']['ingredients'][0]['item'] == 'farmersdelight:wheat_dough'
    assert json.loads((output / 'data/friends/tags/block/optional_copycat_catwalk.json').read_text())['values'][0]['required'] is False

    review = json.loads((REPO / 'tools/startup-fixes/bootstrap-review.json').read_text())
    root = fixture / 'repair-fixture-final'
    assert (root / 'mods').is_dir()
    names = [entry['file'] for entry in review['patches']]
    before = {name: sha(root / 'mods' / name) for name in names}
    command = [str(java), '--add-exports', 'java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED',
               '-jar', str(REPO / 'test/config/friends/server-startup-fixes.jar'), str(root)]
    run = subprocess.run(command, capture_output=True, text=True, check=True)
    assert run.stdout.count('Already verified:') == len(names)
    assert before == {name: sha(root / 'mods' / name) for name in names}
    allowed_counts = {}
    for entry in review['patches']:
        name = entry['file']
        with zipfile.ZipFile(jars[name]) as old, zipfile.ZipFile(root / 'mods' / name) as new:
            allowed = {key.split('!')[0] for key in entry['replacementEntries']}
            if entry['mode'] == 'bclib': allowed.add('org/betterx/bclib/api/v2/datafixer/DataFixerAPI.class')
            if entry['mode'] == 'cloud': allowed.add('cloudworks/recipe_parser/templates/avaritia_no_consume_catalyst_shaped.rpml')
            differences = []
            for key in old.namelist():
                if key.endswith('/'): continue
                assert key in new.namelist(), (name, key)
                if old.read(key) != new.read(key):
                    assert key in allowed, (name, key)
                    differences.append(key)
            assert set(new.namelist()) <= set(old.namelist()), name
            allowed_counts[name] = len(differences)
        backup = root / '.friends-startup-repair' / (entry['sha256'] + '.jar')
        assert sha(backup) == entry['sha256']
    # A new packwiz run may restore source bytes: the hook must safely reapply.
    first = names[0]
    shutil.copyfile(jars[first], root / 'mods' / first)
    run = subprocess.run(command, capture_output=True, text=True, check=True)
    assert run.stdout.count('Repaired and backed up:') == 1 and run.stdout.count('Already verified:') == len(names) - 1
    assert before == {name: sha(root / 'mods' / name) for name in names}
    # Unknown edits stop the hook; the edited file is preserved for diagnosis.
    path = root / 'mods' / first
    saved = path.read_bytes()
    path.write_bytes(saved + b'UNEXPECTED-LOCAL-EDIT')
    run = subprocess.run(command, capture_output=True, text=True)
    assert run.returncode != 0 and 'Unexpected JAR version/local edits' in run.stderr
    assert path.read_bytes() == saved + b'UNEXPECTED-LOCAL-EDIT'
    path.write_bytes(saved)
    check_repair_upgrade(command, root, review['patches'])
    result = {'jsonPatchFiles': patch_count, 'silverOverrides': len(silver), 'pinnedResourcesPatched': count, 'pinnedJarsPatched': len(names),
              'onlyDeclaredJarEntriesChanged': allowed_counts, 'originalJarBackupsVerified': True,
              'repeatRunIdempotent': True, 'packwizRestorationRepaired': True, 'unknownEditsPreservedAndRejected': True,
              'legacyRepairStateMigrated': True, 'payloadChangeIsolated': True, 'damagedBackupRejected': True,
              'interruptedStateWriteRecovered': True,
              'nativeBclibAsmAndExecutableGuardCheck': 'passed separately by GuardCheck.java',
              'nativeCloudworksParserCheck': 'passed separately by ParserCheck.java',
              'minecraftStarted': False, 'dockerBuildOrServerAcceptance': 'not performed'}
    (REPO / 'tools/startup-fixes/validation.json').write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8', newline='\n')
    print(json.dumps(result))


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('fixture', type=Path)
    parser.add_argument('--java', type=Path, required=True)
    args = parser.parse_args()
    validate(args.fixture, args.java)
