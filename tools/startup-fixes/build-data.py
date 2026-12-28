"""Build precise startup resource repairs from the supplied error inventory and pinned JARs.
No Minecraft/FML/server/world is launched. The input inventory is stored outside Git.
"""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import re
import tomllib
import zipfile

REPO = Path(__file__).resolve().parents[2]
OUT = REPO / 'test/config/paxi/datapacks/friends_startup_fixes'


def build(fixture):
    jars = json.loads((fixture / 'jars.json').read_text('utf-8'))
    errors = json.loads((fixture / 'errors.json').read_text('utf-8'))
    raw = {}
    # Delightful Creators reads the raw Farmers Delight resources before
    # NeoForge evaluates mod_loaded. Only the absent Archwood integration
    # may be hidden. A new jar or any other condition deserves a new audit.
    optional_cooking = set()
    cooking_filter = (r'^recipe/cooking/(?:(?:dawnberry|lightchee)_(?:hornbeer|jelly|tea)|'
                      r'neutralized_(?:dawnberry|lightchee)_jam|skittle_stew)\.json$')
    assert not any('archwood_good' in name.lower() or 'archwood-good' in name.lower() for name in jars)
    wanted = {f'data/{kind_id.split(":")[0]}/{kind}/{kind_id.split(":")[1]}.json'
              for kind, values in [('recipe', errors['recipes']), ('loot_table', errors['loot_tables'])]
              for kind_id in values}
    extras = {'data/minecraft/advancement/wander_add_map.json', 'data/minecraft/advancement/give_quest_trader_trade.json',
              'data/blueprint/data_maps/dimension/modded_biome_slice_sizes.json'}
    # These tables ship even on 1.21.1 without Vanilla Backport. Keep the
    # complete upstream drops if the corresponding items ever become available.
    winter_tables = {
        'ecologics:blocks/pale_moss_layer': ('ecologics:pale_moss_layer', 'minecraft:pale_moss_block',
                                             'minecraft:pale_moss_carpet'),
        'caverns_and_chasms:blocks/resin_brick': ('minecraft:resin_brick',),
    }
    for rid in winter_tables:
        ns, key = rid.split(':')
        extras.add(f'data/{ns}/loot_table/{key}.json')
    smelters = 'data/thaumadds/data_maps/block/smelter_stats.json'
    extras.add(smelters)
    lanterns = {}
    for metafile in (REPO / 'test/mods').glob('*.toml'):
        meta = tomllib.loads(metafile.read_text('utf-8'))
        path = Path(jars[meta['filename']])
        data = path.read_bytes()
        assert hashlib.new(meta['download']['hash-format'], data).hexdigest() == meta['download']['hash'], path.name
        with zipfile.ZipFile(path) as jar:
            for name in set(jar.namelist()) & (wanted | extras):
                value = json.loads(jar.read(name).decode('utf-8-sig'))
                raw[name] = value
            if path.name.startswith('arsdelight-'):
                for name in jar.namelist():
                    if not name.startswith('data/arsdelight/recipe/cooking/') or not name.endswith('.json'):
                        continue
                    conditions = json.loads(jar.read(name)).get('neoforge:conditions')
                    needs_archwood = conditions == [{'type': 'neoforge:mod_loaded', 'modid': 'archwood_good'}]
                    assert bool(re.fullmatch(cooking_filter, name.removeprefix('data/arsdelight/'))) == needs_archwood, name
                    if needs_archwood:
                        optional_cooking.add(name)
            if path.name.startswith('aerocopycats-'):
                for block in ('copycat_step', 'copycat_catwalk'):
                    name = f'data/copycats/physics_block_properties/{block}.json'
                    raw[name] = json.loads(jar.read(name))
            if path.name.startswith('caverns_and_chasms-'):
                for kind in ('oxidizables', 'waxables'):
                    name = f'data/neoforge/data_maps/block/{kind}.json'
                    lanterns[kind] = json.loads(jar.read(name))['values']
    # The original failure inventory also contains development serializers
    # removed upstream. Never introduce an orphan patch for a removed recipe.
    retired = {n for n in wanted - raw.keys() if n.startswith('data/gearbox/recipe/')
               and Path(n).stem in {'test', 'test2', 'test01', 'test_assembly', 'obsidian'}}
    assert wanted - retired <= raw.keys(), wanted - raw.keys() - retired
    report = {'repaired_recipes': [], 'conditional_recipes': [], 'unimplemented_test_recipes': [],
              'conditional_loot_tables': [], 'other_repairs': [], 'runtime_verified': False}

    def diff(old, new, path=''):
        operations = []
        if isinstance(old, dict) and isinstance(new, dict):
            escape = lambda key: key.replace('~', '~0').replace('/', '~1')
            for key in old.keys() - new.keys():
                operations.append({'op': 'remove', 'path': path + '/' + escape(key)})
            for key, value in new.items():
                target = path + '/' + escape(key)
                if key not in old:
                    operations.append({'op': 'add', 'path': target, 'value': value})
                else:
                    operations.extend(diff(old[key], value, target))
        elif isinstance(old, list) and isinstance(new, list) and len(old) == len(new):
            for index, (before, after) in enumerate(zip(old, new)):
                operations.extend(diff(before, after, path + '/' + str(index)))
        elif old != new:
            operations.append({'op': 'replace', 'path': path, 'value': new})
        return operations

    def write(name, value):
        if name in raw and '/data_maps/' not in name:
            operations = diff(raw[name], value)
            assert operations, name
            previous = OUT / name
            if previous.is_file():
                # Only this task's earlier generated full-resource counterpart.
                assert previous.resolve().is_relative_to(OUT.resolve())
                previous.unlink()
            name += '.patch'
            value = operations
        path = OUT / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8', newline='\n')

    def condition(value, missing):
        existing = value.setdefault('neoforge:conditions', [])
        for item in sorted(set(missing)):
            existing.append({'type': 'neoforge:item_exists', 'item': item})

    for rid, message in errors['recipes'].items():
        ns, key = rid.split(':')
        path = f'data/{ns}/recipe/{key}.json'
        if path in retired:
            continue
        value = copy.deepcopy(raw[path])
        missing = re.findall(r'Unknown registry key in ResourceKey\[minecraft:root / minecraft:item\]: ([\w:./-]+)', message)
        if ns == 'gearbox':
            # Leftover development recipes for serializers this pinned gearbox
            # does not register; these are not functional transmission recipes.
            value['neoforge:conditions'] = [{'type': 'neoforge:false'}]
            report['unimplemented_test_recipes'].append(rid)
        elif rid == 'createdeco:placard':
            if value['ingredients'][1] == {'item': 'minecraft:white_dye'}:
                continue
            assert value['ingredients'][1] == {'id': 'minecraft:white_dye'}
            value['ingredients'][1] = {'item': 'minecraft:white_dye'}
            report['repaired_recipes'].append(rid)
        elif ns == 'createsprings':
            value['transitional_item'] = value.pop('transitionalItem')
            def stacks(node):
                if isinstance(node, dict):
                    for output in node.get('results', []):
                        if 'item' in output:
                            output['id'] = output.pop('item')
                    for child in node.values():
                        stacks(child)
                elif isinstance(node, list):
                    for child in node:
                        stacks(child)
            stacks(value)
            value['transitional_item']['id'] = value['transitional_item'].pop('item')
            report['repaired_recipes'].append(rid)
        elif rid == 'createcafe:mixing/blood_tea_mixing':
            for ingredient in value['ingredients']:
                if ingredient.get('item') == 'c:foods/blood_orange':
                    ingredient['tag'] = ingredient.pop('item')
            report['repaired_recipes'].append(rid)
        elif rid == 'brewinandchewin:pizza_from_dough':
            for ingredient in value['ingredients']:
                if ingredient.get('item') == 'farmersdelight:dough':
                    ingredient['item'] = 'farmersdelight:wheat_dough'
            report['repaired_recipes'].append(rid)
        elif rid == 'createfood:brewinandchewin/fermenting/vinegar_from_fermenting':
            # The actual keg has four ingredient slots; the fifth duplicate
            # fruit made this recipe impossible to load. Keep 2 sugar+2 fruit.
            assert value['ingredients'] == [{'tag': 'c:sugar'}] * 2 + [{'tag': 'c:fruits'}] * 3
            value['ingredients'].pop()
            report['repaired_recipes'].append(rid)
        else:
            if missing:
                condition(value, missing)
            serializer = re.search(r'Unknown registry key in ResourceKey\[minecraft:root / minecraft:recipe_serializer\]: ([\w:./-]+)', message)
            if serializer:
                value.setdefault('neoforge:conditions', []).append({'type': 'neoforge:mod_loaded', 'modid': serializer[1].split(':')[0]})
            assert missing or serializer, rid
            report['conditional_recipes'].append(rid)
        if rid == 'createcafe:compat/mana_infusion/mana_berries':
            assert value['output'] == {'item': 'createcafe:mana_berries'}
            value['output'] = {'id': 'createcafe:mana_berries', 'count': 1}
        write(path, value)

    for rid, message in (errors['loot_tables'] | dict.fromkeys(winter_tables, '')).items():
        ns, key = rid.split(':')
        path = f'data/{ns}/loot_table/{key}.json'
        value = copy.deepcopy(raw[path])
        if rid in winter_tables:
            missing = winter_tables[rid]
            assert all(f'"{item}"' in json.dumps(value['pools']) for item in missing), rid
        else:
            missing = re.findall(r'Unknown registry key in ResourceKey\[minecraft:root / minecraft:item\]: ([\w:./-]+)', message)
        assert missing, rid
        condition(value, missing)
        write(path, value)
        report['conditional_loot_tables'].append(rid)

    # This compatibility JAR is a direct packwiz file, not a .pw.toml.
    # Guard the array position at load time too, so another pack's reordered
    # food list can never turn an unrelated ingredient into cheese.
    food_path = 'data/relaxed_aoc/diet/foods/ingredients.json'
    with zipfile.ZipFile(REPO / 'test/mods/relaxed-aeronautics-compat-1.0.0.jar') as jar:
        foods = json.loads(jar.read(food_path))
    wrong, right = 'create_cheese:grana_panado', 'create_cheese:grana_padano'
    index, = [i for i, food in enumerate(foods) if food['source_item'] == wrong]
    assert all(food['source_item'] != right for food in foods)
    field = f'/{index}/source_item'
    write(food_path + '.patch', [{'op': 'test', 'path': field, 'value': wrong},
                                 {'op': 'replace', 'path': field, 'value': right}])
    report['other_repairs'].append(food_path)

    # Data map IDs belong to the registry owner. Only contribute additional
    # values; the loader merges these resources with the lower-priority maps.
    assert set(raw[smelters]) == {'values'}
    assert set(raw[smelters]['values']) == {
        f'thaumadds:{metal}_smelter' for metal in ('mithrillium', 'adaminite', 'mithminite')}
    target = smelters.replace('data/thaumadds/', 'data/thaumaturge/')
    write(target, raw[smelters])
    report['other_repairs'].append(target)

    # Amendments 2.3.7 publishes these dynamic pairs under its own namespace.
    # Use the registered wall variants of the pack's Caverns & Chasms lanterns.
    def wall(block):
        assert block.startswith('caverns_and_chasms:') and block.endswith('copper_lantern')
        return 'amendments:caverns_and_chasms/wall_' + block.split(':')[1]

    for kind, field, count in (('oxidizables', 'next_oxidation_stage', 3), ('waxables', 'waxed', 4)):
        values = {wall(block): {field: wall(data[field])}
                  for block, data in lanterns[kind].items() if block.endswith('copper_lantern')}
        assert len(values) == count
        target = f'data/neoforge/data_maps/block/{kind}.json'
        write(target, {'values': values})
        report['other_repairs'].append(target)

    for key in ('wander_add_map', 'give_quest_trader_trade'):
        path = f'data/minecraft/advancement/{key}.json'
        value = copy.deepcopy(raw[path])
        assert value['parent'] == 'minecraft:root'
        value['parent'] = 'minecraft:adventure/root'
        write(path, value)
        report['other_repairs'].append(path)
    path = 'data/blueprint/data_maps/dimension/modded_biome_slice_sizes.json'
    value = copy.deepcopy(raw[path])
    # Blueprint also ships the example with a test-mod condition. A blanket
    # replacement remains safe only while there are no real dimensions here.
    assert value['values'] in ({'modid:example': 8}, {'modid:example': {
        'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': 'blueprint_test'}],
        'neoforge:value': 8}})
    value['values'] = {}
    value['replace'] = True
    write(path, value)
    report['other_repairs'].append(path)
    for block, selector in [('copycat_step', 'create:copycat_step'), ('copycat_catwalk', '#friends:optional_copycat_catwalk')]:
        path = f'data/copycats/physics_block_properties/{block}.json'
        value = copy.deepcopy(raw[path])
        value['selector'] = selector
        write(path, value)
        report['other_repairs'].append(path)
    write('data/friends/tags/block/optional_copycat_catwalk.json',
          {'replace': False, 'values': [{'id': 'copycats:copycat_catwalk', 'required': False}]})
    # This optional structure already requires absent Ice and Fire. Its custom
    # spawner listener does not implement NeoForge conditions, so filter that
    # exact unused integration resource instead of inventing replacement mobs.
    assert not any('iceandfire' in name.lower() for name in jars)
    assert len(optional_cooking) == 9
    report['absent_archwood_recipes'] = sorted(optional_cooking)
    write('pack.mcmeta', {'pack': {'pack_format': 48, 'description': 'Create Friends: pinned startup data repairs'},
                         'patched': {'format_version': 1},
                         'filter': {'block': [
                             {'namespace': '^idas$', 'path': '^integrated_structure_spawners/dread_citadel\\.json$'},
                             {'namespace': '^blueprint$', 'path': '^data_maps/dimension/modded_biome_slice_sizes\\.json$'},
                             {'namespace': '^thaumadds$', 'path': '^data_maps/block/smelter_stats\\.json$'},
                             {'namespace': '^amendments$', 'path': '^data_maps/block/(?:oxidizables|waxables)\\.json$'},
                             {'namespace': '^arsdelight$', 'path': cooking_filter}]}})
    (Path(__file__).parent / 'data-review.json').write_text(json.dumps(report, indent=2) + '\n', encoding='utf-8', newline='\n')
    print(json.dumps({key: len(value) for key, value in report.items() if isinstance(value, list)}))


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('fixture', type=Path)
    build(parser.parse_args().fixture)
