"""Verify the renderer-only textures against the installed client jars and an optional atlas export."""
from pathlib import Path
import argparse
import json
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1] / 'resources' / 'assets'
ORGAN = 'item/entity/organ/'
LAYERS = {ORGAN + source + '/steam' + str(i)
          for source in ('sustain', 'exhaust') for i in range(22)}
LAYERS.update(ORGAN + 'organ_' + key for key in ('emit', 'redstone1', 'redstone2'))
SHEETS = {f'sglow/{folder}sglow_{emit}sheet_{index}'
          for folder in ('', '64/') for emit in ('', 'e_') for index in range(1, 5)}
BLOCKS = {'createbionics:' + key for key in LAYERS}
PARTICLES = {'explosionoverhaul:' + key for key in SHEETS}
EXTRA = {
    'createbionics': {
        'item/entity/' + path + str(num)
        for path, numbers in [
            ('matchbox/matchbox_glow_', range(1)), ('organ/oxhauler_', range(3)),
            ('oxhauler/color/', set(range(16)) - {5}), ('oxhauler/gui/gui', range(1, 13)),
            ('oxhauler/oxhauler_', (0, 2)), ('oxhauler/oxhauler_glow', range(1, 4)),
            ('replete/replete_', range(2)), ('replete/replete_glow', range(1, 4))
        ] for num in numbers
    } | {'item/entity/matchbox/matchbox_alt', 'item/entity/replete/replete_alt'},
    'createcafe': {'item/showcase', 'item/strawberry_milk_tea-export'},
    'create_kart': {'block/kart_texture', 'block/motor_texture', 'item/roue_texture'},
    'carwinch': {'block/winch_hook'},
    'create_radar': {'item/binoculars_scope'},
    'ars_technica': {
        'armor/' + kind + '_armor_' + color
        for kind in ('technomancer_medium', 'artificer_light', 'machinaguard_heavy')
        for color in ('white orange magenta light_blue yellow lime pink gray light_gray cyan purple '
                      'blue brown green red black').split()
        if (kind, color) != ('artificer_light', 'white')
    } | {'armor/technomancer_medium_armor'}
}
EXTRA_BLOCKS = {mod + ':' + key for mod, names in EXTRA.items() for key in names}
EMPTY = {'createsprings:block/' + key for key in ('large_spring', 'large_spring_extention', 'test')}


def check_filter(atlas, expected, available):
    config = json.loads((ROOT / 'minecraft' / 'atlases' / (atlas + '.json')).read_text('utf8'))
    rules = [(re.compile(rule['pattern']['namespace']), re.compile(rule['pattern']['path']))
             for rule in config['sources'] if rule['type'] == 'minecraft:filter']

    def matches(key):
        domain, name = key.split(':', 1)
        return any(ns.search(domain) and path.search(name) for ns, path in rules)

    assert {key for key in available if matches(key)} == expected
    for key in expected:
        assert not matches('other' + key)
        assert not matches(key + '_base')
        assert not matches(key.replace(':', ':copy/'))


def check_resources(mods):
    # A model, alternate resource pack or new client renderer can invalidate exclusions on upgrade.
    config = json.loads((ROOT / 'minecraft/atlases/blocks.json').read_text('utf8'))
    aliases = {o['sprite']: o['resource'] for o in config['sources'] if o['type'] == 'minecraft:single'}
    assert aliases.keys() == EMPTY
    springs, = mods.glob('createsprings-*.jar')
    with zipfile.ZipFile(springs) as jar:
        def image(name):
            return jar.read('assets/createsprings/textures/' + name.split(':')[1] + '.png')

        for sprite, target in aliases.items():
            assert image(sprite) == b'' and image(target).startswith(b'\x89PNG'), sprite

    all_names = BLOCKS | EXTRA_BLOCKS | PARTICLES
    forbidden = re.compile(rb'(?:' + b'|'.join(re.escape(n.encode()) for n in sorted(all_names)) +
                           rb')(?![A-Za-z0-9._/-])')
    namespaces = tuple((n + ':').encode() for n in {key.split(':')[0] for key in all_names})
    checked = 0
    for file in mods.glob('*.jar'):
        with zipfile.ZipFile(file) as jar:
            for name in jar.namelist():
                if not name.startswith('assets/') or not name.endswith(('.json','.mtl','.obj','.atlas','.properties','.jem')):
                    continue
                if name == 'assets/explosionoverhaul/particles/custom_glow.json':
                    continue  # overridden and checked separately
                checked += 1
                raw = jar.read(name)
                if any(ns in raw for ns in namespaces):
                    hit = forbidden.search(raw)
                    assert not hit, (file.name, name, hit.group())
    print('Checked', checked, 'resource definitions for atlas references.')


def verify(mods):
    bio, = mods.glob('createbionics-*.jar')
    ex, = mods.glob('explosionoverhaul-*.jar')
    tt, = mods.glob('thaumaturge-*.jar')
    with zipfile.ZipFile(tt) as jar:
        sheets = jar.read('com/leclowndu93150/thaumaturge/client/particle/TTParticleSheets.class')
        assert b'lambda$onRegisterReloadListeners$1' in sheets
        assert b'textures/particle' in sheets and b'getTexture' in sheets
    with zipfile.ZipFile(bio) as jar:
        prefix = 'assets/createbionics/textures/'
        available = {'createbionics:' + file[len(prefix):-4] for file in jar.namelist()
                     if file.startswith(prefix) and file.endswith('.png')}
        check_filter('blocks', BLOCKS | {key for key in EXTRA_BLOCKS if key.startswith('createbionics:')}, available)
        models = [jar.read(file).decode('utf8') for file in jar.namelist()
                  if '/models/' in file and file.endswith('.json')]
        names = set(re.findall(r'createbionics:item/entity/organ/[a-z_0-9/]+', '\n'.join(models)))
        assert names and not (names & BLOCKS), names & BLOCKS
        for layer in ('OrganGlowLayer', 'OrganWhistleLayer'):
            renderer = jar.read('net/dshbwlto/createbionics/entity/client/organ/layers/' + layer + '.class')
            assert b'textures/item/entity/organ/' in renderer
            assert b'entityTranslucent' in renderer and b'TextureAtlasSprite' not in renderer
    with zipfile.ZipFile(ex) as jar:
        prefix = 'assets/explosionoverhaul/textures/particle/'
        available = {'explosionoverhaul:' + file[len(prefix):-4] for file in jar.namelist()
                     if file.startswith(prefix) and file.endswith('.png')}
        check_filter('particles', PARTICLES, available)
        for key in SHEETS:
            assert 'assets/explosionoverhaul/explosions/' + key + '.png' in jar.namelist()
        for file in jar.namelist():
            if '/particles/' in file and file.endswith('.json') and not file.endswith('/custom_glow.json'):
                assert not (set(json.loads(jar.read(file))['textures']) & PARTICLES), file
        fallback = set(json.loads((ROOT / 'explosionoverhaul/particles/custom_glow.json').read_text('utf8'))['textures'])
        assert fallback and fallback <= available - PARTICLES
        client = 'com/vinlanx/explosionoverhaul/client/'
        renderer = jar.read(client + 'CustomGlowParticle.class')
        assert b'ExplosionTextureManager' in renderer and b'TextureAtlasSprite' not in renderer
        assert b'getTexture' in renderer and b'SpriteSet' not in renderer
        loader = jar.read(client + 'ExplosionTextureManager.class')
        assert b'explosions/' in loader and b'sglow/sglow_' in loader
        assert b'resourceLocations' in loader and b'loadTexture' in loader
        assert b'getPixels' not in renderer and b'DynamicTexture' not in renderer
        preloader = jar.read('com/vinlanx/explosionoverhaul/ExplosionOverhaul$ClientSetup$TexturePreloader.class')
        assert b'lambda$reload$0' in preloader and b'getTexture' in preloader
        for group in ('glow', 'glow_2', 'sglow'):
            for file in SHEETS:
                sheet = file.replace('sglow', group) + '.png'
                original = 'assets/explosionoverhaul/explosions/' + sheet
                assert original in jar.namelist() and original + '.mcmeta' not in jar.namelist()
                if group == 'sglow':
                    assert jar.read(original) == jar.read(prefix + sheet), sheet
    for domain, keys in EXTRA.items():
        if domain == 'createbionics':
            continue
        path, = mods.glob(domain + '-*.jar')
        with zipfile.ZipFile(path) as jar:
            if domain == 'ars_technica':
                renderers = [f for f in jar.namelist() if f.endswith('TechnomancerArmorRenderer.class')]
                assert len(renderers) == 3
                assert all(b'textures/armor/' in jar.read(f) for f in renderers)
            prefix = 'assets/' + domain + '/textures/'
            available = {domain + ':' + file[len(prefix):-4] for file in jar.namelist()
                         if file.startswith(prefix) and file.endswith('.png')}
            check_filter('blocks', {domain + ':' + key for key in keys}, available)
    check_resources(mods)
    print(f'Checked {len(BLOCKS | EXTRA_BLOCKS)} block sprites, {len(PARTICLES)} independent explosion sheets and {len(EMPTY)} empty source images.')


def compare(original, updated):
    def read(file):
        return {tuple(fields[:2]): tuple(fields[2:]) for fields in
                (row.split('\t') for row in file.read_text('utf8').splitlines())}

    before, after = read(original), read(updated)
    expected = {('minecraft:textures/atlas/blocks.png', key) for key in BLOCKS | EXTRA_BLOCKS}
    expected.update(('minecraft:textures/atlas/particles.png', key) for key in PARTICLES)
    assert before.keys() - after.keys() == expected, (before.keys() - after.keys()) ^ expected
    assert not (after.keys() - before.keys()), after.keys() - before.keys()
    for key in after:
        size = ('16', '16') if key[1] in EMPTY else before[key][:2]
        assert after[key][:2] == size, (key, size, after[key][:2])
    print(f'Atlas diff: only the {len(expected)} expected entries removed. Only empty images may change dimensions.')


if __name__ == '__main__':
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument('mods', type=Path)
    args.add_argument('--compare', type=Path, nargs=2, metavar=('BEFORE', 'AFTER'))
    options = args.parse_args()
    verify(options.mods)
    if options.compare:
        compare(*options.compare)
