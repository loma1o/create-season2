"""Rebuild or verify the small Patched deltas against the actual Test mod jars.
Usage: python magic.py path/to/mods [--check]
"""
from pathlib import Path
import copy
import json
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / 'test/config/paxi/datapacks/friends_magic_compat/data'

# Same material costs, patterns, item IDs, loot and special abilities as upstream.
# Movement and damage stack against the base value, not other buffs.
AMOUNTS = {
    'amethyst': .65, 'brass': .08, 'copper': .065, 'diamond': .75, 'emerald': .018,
    'garnet': .015, 'iron': 1.25, 'moonstone': .035, 'netherite': .045,
    'onyx': .045, 'platinum': .85, 'ruby': .75, 'sapphire': .011, 'silver': .04, 'topaz': .65,
}
BASE = {'copper', 'emerald', 'garnet', 'moonstone', 'netherite', 'silver'}
# Only scale passive attributes. Do not change the pattern quality itself:
# special triggers, cooldowns, blueprint price and loot rarity depend on it.
PASSIVES = {
    'gemset_ring': [.80], 'simple_amulet': [.80], 'improved_gemset_ring': [.70],
    'superior_gemset_ring': [.20, .60], 'rhinestone_amulet': [.30, .30, .30],
    'barbed_band': [.38],
}
# Gate the research itself so the book, research desk and recipes agree.
# Do not hide stages or make players find a particular random dungeon drop.
PARENTS = {
    'enchanted_golden_apple': 'thaumadds:vis_salt',
    'crystal_bore': 'thaumaturge:arcane_bore',
    'entity_summoner': 'thaumadds:essentia_combiner',
    'shadow_enchanter': 'thaumadds:adaminite',
    'void_crop': 'thaumadds:growth_chamber',
    'wormhole_mirror': 'thaumadds:mithrillium',
}

def main(mods, check):
    original = {}
    prefixes = ('data/irons_jewelry/irons_jewelry/', 'data/thaumadds/thaumaturge/research_entry/',
                'data/irons_jewelry/loot_table/generate_jewelry_test_materials.json',
                'data/thaumaturge/thaumaturge/research_entry/')
    for jar in sorted(mods.glob('*.jar')):
        with zipfile.ZipFile(jar) as z:
            for name in z.namelist():
                if name.startswith(prefixes) and name.endswith('.json'):
                    path = name[5:-5]
                    assert path not in original, path
                    original[path] = json.loads(z.read(name).decode('utf-8-sig'))
    assert original
    values = copy.deepcopy(original)
    changes = {}

    def put(path, pointer, value):
        target = values[path]
        keys = pointer.split('/')
        for key in keys[:-1]:
            target = target[int(key)] if isinstance(target, list) else target[key]
        key = keys[-1]
        assert isinstance(target, dict)
        op = 'replace' if key in target else 'add'
        if target.get(key) == value:
            return
        target[key] = value
        changes.setdefault(path, []).append({'op': op, 'path': '/' + pointer, 'value': value})

    for name, amount in AMOUNTS.items():
        path = 'irons_jewelry/irons_jewelry/material/' + name
        key = 'bonusParameters/irons_jewelry:attribute/'
        attribute = original[path]['bonusParameters']['irons_jewelry:attribute']
        assert 0 < amount <= attribute['amount'], name
        put(path, key + 'amount', amount)
        if name in BASE:
            assert attribute['operation'] == 'add_multiplied_total'
            put(path, key + 'operation', 'add_multiplied_base')
    for name, scales in PASSIVES.items():
        path = 'irons_jewelry/irons_jewelry/pattern/' + name
        slots = [(i,j) for i,part in enumerate(original[path]['parts'])
                 for j,b in enumerate(part.get('bonuses', [])) if b['bonusType']=='irons_jewelry:attribute_bonus']
        assert len(slots) == len(scales), name
        for (i,j),scale in zip(slots,scales):
            put(path, f'parts/{i}/bonuses/{j}/qualityMultiplier', scale)

    # GenerateJewelryLootFunction uses TagKey.codec for map keys. Only the
    # diagnostic loot table incorrectly prefixes those keys with '#'.
    sample = 'irons_jewelry/loot_table/generate_jewelry_test_materials'
    materials = original[sample]['pools'][0]['entries'][0]['functions'][0]['materials']
    if any(key.startswith('#') for key in materials):
        fixed = {key.removeprefix('#'): val for key,val in materials.items()}
        assert len(fixed) == len(materials)
        put(sample, 'pools/0/entries/0/functions/0/materials', fixed)

    research = {path.split('/')[0]+':'+path.split('/research_entry/')[1]:value
                for path,value in values.items() if '/research_entry/' in path}
    for name,parent in PARENTS.items():
        path = 'thaumadds/thaumaturge/research_entry/'+name
        old = original[path]['parents']
        assert parent in research and parent not in old
        put(path, 'parents', old+[parent])
    seen = set()
    def visit(name, chain=()):
        if name in seen or name not in research:
            return  # Includes scan-only flags.
        assert name not in chain, chain+(name,)
        for parent in research[name].get('parents', []):
            visit(parent.split('@')[0].lstrip('~!'), chain+(name,))
        seen.add(name)
    for name in PARENTS:
        visit('thaumadds:'+name)

    # Worst case for a centered gem plus matching accents and three socketed
    # ring slots (Botania adds one). No reliance on repeated IDs being merged.
    def scale(name):
        pattern = values['irons_jewelry/irons_jewelry/pattern/'+name]
        return pattern.get('qualityMultiplier',1)*sum(b.get('qualityMultiplier',1)
                for part in pattern['parts'] for b in part.get('bonuses',[])
                if b['bonusType']=='irons_jewelry:attribute_bonus')
    assert scale('gemset_ring') < scale('improved_gemset_ring') < scale('superior_gemset_ring')
    q = values['irons_jewelry/irons_jewelry/material/netherite']['quality']
    slots = q * (3*scale('superior_gemset_ring')+scale('rhinestone_amulet'))
    assert slots * AMOUNTS['ruby'] < 9 and slots * AMOUNTS['garnet'] < .18
    assert slots * AMOUNTS['emerald'] < .22 and slots * AMOUNTS['sapphire'] < .13
    for key,patch in changes.items():
        dest = DATA / (key+'.json.patch')
        if check:
            assert json.loads(dest.read_text('utf-8')) == patch, dest
        else:
            dest.parent.mkdir(parents=True,exist_ok=True)
            dest.write_text(json.dumps(patch,ensure_ascii=False,indent=2)+'\n','utf-8',newline='\n')
    print(len(changes), 'patches;',len(seen),'reachable prerequisite nodes. Static bounds for three rings + one amulet:',
          {gem:round(slots*AMOUNTS[gem],4) for gem in ('ruby','garnet','emerald','sapphire')})

if __name__ == '__main__':
    main(Path(sys.argv[1]), '--check' in sys.argv)
