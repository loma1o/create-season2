"""Verify official JAR pins and authored data; does not launch Minecraft.

Usage: python tools/dragons-integration/verify.py --jars DIRECTORY
The directory must contain the two unchanged official files in locked.json.
"""
from pathlib import Path
import argparse
import hashlib
import json
import re
import tomllib
import zipfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--jars', required=True, type=Path)
args = parser.parse_args()
root = Path(__file__).resolve().parents[2]
test = root / 'test'
data = test / 'config/paxi/datapacks/friends_dragons_balance'
locked = json.loads((Path(__file__).parent / 'locked.json').read_text('utf-8'))
sha = lambda p: hashlib.sha256(p.read_bytes()).hexdigest()
classes = 0
species = 0
for row in locked:
    jar = args.jars / row['filename']
    assert sha(jar) == row['sha256'], jar
    assert hashlib.sha512(jar.read_bytes()).hexdigest() == row['sha512'], jar
    meta = tomllib.loads((test / 'mods' / (row['slug'] + '.pw.toml')).read_text('utf-8'))
    assert meta['filename'] == row['filename'] and meta['side'] == 'both'
    assert meta['download'] == {'url': row['url'], 'hash-format': 'sha256', 'hash': row['sha256']}
    assert meta['update']['modrinth'] == {'mod-id': row['project'], 'version': row['versionId']}
    with zipfile.ZipFile(jar) as archive:
        assert archive.testzip() is None
        for name in archive.namelist():
            if name.endswith('.class'):
                assert int.from_bytes(archive.read(name)[6:8], 'big') <= 65, name
                classes += 1
        if row['slug'] == 'book-of-dragons':
            native = json.loads(archive.read('data/bookofdragons/spawn_settings.json'))
            configured = json.loads((data / 'data/bookofdragons/spawn_settings.json').read_text('utf-8'))
            assert {k for k in native if native[k] != configured[k]} == {'roostless_cap', 'per_extra_player', 'density_cap'}
            assert configured.keys() == native.keys()
            assert (configured['roostless_cap'], configured['per_extra_player'], configured['density_cap']) == (10, 2, 6)
            species = len([n for n in archive.namelist() if n.startswith('data/bookofdragons/spawn/') and n.endswith('.json')])
            for name, days in [('nightfury', 20), ('skrill', 15)]:
                profile = json.loads(archive.read('data/bookofdragons/spawn/' + name + '.json'))
                assert {'world_age': {'min_days': days}} in profile['when']
            fury = json.loads(archive.read('data/bookofdragons/spawn/nightfury.json'))
            assert {'world_age': {'min_days': 40}} in fury['deviants']['albino']['when']
            assert species == 10
config = tomllib.loads((test / 'config/bookofdragons-common.toml').read_text('utf-8'))
assert config == {'griefing': {'dragonsSetFire': True, 'dragonsBreakBlocks': True}, 'grabbing': {'grabPlayers': True}}
assert sorted(p.relative_to(data).as_posix() for p in data.rglob('*') if p.is_file()) == ['data/bookofdragons/spawn_settings.json', 'pack.mcmeta']
assert json.loads((data / 'pack.mcmeta').read_text('utf-8'))['pack']['pack_format'] == 48
order = json.loads((test / 'config/paxi/datapack_load_order.json').read_text('utf-8'))['loadOrder']
assert order.count(data.name) == 1 and order[-1] == data.name
manifest = tomllib.loads((test / 'pack.toml').read_text('utf-8'))
assert manifest['name'].endswith(' Test') and re.fullmatch(r'\d+\.\d+\.\d+',manifest['version'])
assert manifest['index']['hash'] == sha(test / manifest['index']['file'])
index = tomllib.loads((test / 'index.toml').read_text('utf-8'))['files']
assert len({r['file'] for r in index}) == len(index)
for row in index:
    assert sha(test / row['file']) == row['hash'], row['file']
paths = {r['file'] for r in index}
for path in list(data.rglob('*')) + [test / 'config/bookofdragons-common.toml', test / 'mods/book-of-dragons.pw.toml', test / 'mods/fauna-engine.pw.toml']:
    if path.is_file(): assert path.relative_to(test).as_posix() in paths
assert 'mods/friends-dragon-control.pw.toml' in paths
control = tomllib.loads((test / 'mods/friends-dragon-control.pw.toml').read_text('utf-8'))
assert control['side'] == 'both'
assert control['filename'] == 'friends-dragon-control-1.0.0.jar'
assert control['download']['hash'] == sha(root / 'artifacts' / control['filename'])
print(json.dumps({'officialJars': len(locked), 'java21Classes': classes, 'speciesProfilesRetained': species,
                  'packEntries': len(index), 'indexSha256': sha(test / 'index.toml'), 'gameStarted': False}))

# Inspect the actual release pair. A valid packwiz digest does not imply loader compatibility.
def release_metadata(slug):
    pin = tomllib.loads((test / 'mods' / (slug + '.pw.toml')).read_text('utf-8'))
    jar = root / 'artifacts' / pin['filename']
    assert sha(jar) == pin['download']['hash'], jar
    with zipfile.ZipFile(jar) as archive:
        return tomllib.loads(archive.read('META-INF/neoforge.mods.toml').decode('utf-8'))

maritime = release_metadata('friends-maritime-weather')
nature = release_metadata('friends-nature-compat')
version, = [mod['version'] for mod in maritime['mods'] if mod['modId'] == 'friends_maritime_weather']
bounds, = [dep['versionRange'] for dep in nature['dependencies']['friends_nature_compat']
           if dep['modId'] == 'friends_maritime_weather']
assert bounds.startswith('[') and bounds.endswith(')'), bounds
lo, hi = bounds[1:-1].split(',')
def parts(value):
    return tuple(map(int, value.split('.')))
assert parts(lo) <= parts(version) < parts(hi), (version, bounds)
print('Maritime Weather', version, 'accepted by Nature Compat', bounds)
