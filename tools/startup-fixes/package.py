"""Package the Docker instructions and refresh packwiz hashes without network/game execution."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
import tomllib
import zipfile

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
test = REPO / 'test'
order_path = test / 'config/paxi/datapack_load_order.json'
order = json.loads(order_path.read_text('utf-8'))
if 'friends_startup_fixes' not in order['loadOrder']:
    order['loadOrder'].append('friends_startup_fixes')
order_path.write_text(json.dumps(order, indent=2) + '\n', encoding='utf-8', newline='\n')

archive = REPO / 'Create-Friends-S2-Test-Docker.zip'
with zipfile.ZipFile(archive, 'w') as output:
    for path in sorted((HERE / 'docker').iterdir()):
        if not path.is_file(): continue
        info = zipfile.ZipInfo('Create-Friends-Docker/' + path.name, (2020, 1, 1, 0, 0, 0))
        info.compress_type = zipfile.ZIP_DEFLATED
        output.writestr(info, path.read_bytes())

index_path = test / 'index.toml'
old = tomllib.loads(index_path.read_text('utf-8'))
entries = {item['file']: item for item in old['files']}
actual = {path.relative_to(test).as_posix(): path for path in test.rglob('*')
          if path.is_file() and path.name not in ('index.toml', 'pack.toml')}
assert entries.keys() <= actual.keys(), entries.keys() - actual.keys()
for name in sorted(actual.keys() - entries.keys()):
    entries[name] = {'file': name}
for name, entry in entries.items():
    assert entry.keys() <= {'file', 'hash', 'metafile', 'preserve'}, entry
    entry['hash'] = hashlib.sha256(actual[name].read_bytes()).hexdigest()
    if name.endswith('.pw.toml'): entry['metafile'] = True
lines = ['hash-format = "sha256"', '']
for name, entry in entries.items():
    lines += ['[[files]]', 'file = ' + json.dumps(name, ensure_ascii=False), 'hash = ' + json.dumps(entry['hash'])]
    for flag in ('metafile', 'preserve'):
        if flag in entry: lines.append(flag + ' = ' + str(entry[flag]).lower())
    lines.append('')
index_path.write_text('\n'.join(lines), encoding='utf-8', newline='\n')
index_hash = hashlib.sha256(index_path.read_bytes()).hexdigest()
pack_path = test / 'pack.toml'
pack = pack_path.read_text('utf-8')
version = tomllib.loads(pack)['version']
pack, count = re.subn(r'(?m)^hash = "[a-f0-9]+"$', 'hash = "' + index_hash + '"', pack)
assert count == 1
pack_path.write_text(pack, encoding='utf-8', newline='\n')
# Check the JARs selected by the refreshed index before reporting a release.
subprocess.run([sys.executable, '-B', str(REPO / 'tools' / 'verify_friends_pins.py')],
               check=True, stdout=subprocess.DEVNULL)
report = {'packVersion': version, 'indexedFiles': len(entries), 'indexSha256': index_hash,
          'dockerZip': archive.name, 'dockerZipBytes': archive.stat().st_size,
          'dockerZipSha256': hashlib.sha256(archive.read_bytes()).hexdigest(),
          'minecraftOrDockerStarted': False}
(HERE / 'package-review.json').write_text(json.dumps(report, indent=2) + '\n', encoding='utf-8', newline='\n')
print(json.dumps(report))
