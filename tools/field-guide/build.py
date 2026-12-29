"""python -B build.py <file containing the mapped classpath> <output.jar> [javac]
Use a 1.21.1 NeoForge compile classpath including Patchouli 93 and JEI 19.76.
Minecraft, dependencies and generated class files are not included in the repository.
"""
import sys
sys.dont_write_bytecode = True
from pathlib import Path
import hashlib
import json
import re
import subprocess
import tempfile
import zipfile

from pages import base, finish, stacks, entries, categories, recipes, targets
import home, water, machines, magic, travel, catalogue, obtaining


def resources():
    files = finish()
    files['friends_guide/sources.tsv'] = obtaining.sources()
    sources = base/'resources'
    for f in sources.rglob('*'):
        if f.is_file():
            assert f.suffix in ('.png','.json','.toml'), f
            # Keep the published digest stable across LF and CRLF checkouts.
            raw = f.read_bytes()
            files[f.relative_to(sources).as_posix()] = raw if f.suffix == '.png' else raw.replace(b'\r\n', b'\n')
    assert len({k.split(':')[0] for k in stacks}) > 30
    assert len([c for c in categories.values() if 'parent' not in c])==13
    assert 'parent' not in categories['05/routes']
    assert all(not s.startswith('create_sa:') or 'jetpack' not in s for s in stacks)
    assert len([k for k in entries if k.startswith('fish/')])==126
    assert len([k for k in entries if k.startswith('charms/')])==154
    assert len([k for k in recipes if k.startswith('reelrivals:lure_')])==24
    assert set(obtaining.notes) <= {s.partition('[')[0] for s in stacks}
    for path,b in files.items():
        if path.endswith('.json'):
            obj = json.loads(b)
            if '/entries/' in path:
                assert obj['read_by_default'] is False, path
                assert len(obj['pages'])%2==0, path
                for page in obj['pages']:
                    if 'drawing' in page:
                        assert 'assets/'+page['drawing'].replace(':','/') in files
                    t = page.get('text','')
                    assert t.count('$(cfitem:')+t.count('$(l:') == t.count('$(/l)'), t
                    assert not re.search(r'\[[^|\n]+\||\*\*|~\w+~', t), t
    print(len(categories),'categories,',len(entries),'entries,',
          sum(len(e['pages']) for e in entries.values()),'pages,',len(stacks),
          'stacks,',len(recipes),'live recipes,',len(targets),'internal destinations')
    return files


def build(classpath, target, compiler):
    target = target.resolve()
    files = resources()
    with tempfile.TemporaryDirectory() as temp:
        dest = Path(temp)
        args = dest/'javac.args'
        paths = sorted(f.as_posix() for f in (base/'src').rglob('*.java'))
        cp = classpath.read_text(encoding='utf-8-sig').strip().replace('\\','/')
        args.write_text('--release 21 -encoding UTF-8 -proc:none -d . -cp "'+cp+'"\n'
                        + '\n'.join('"'+path+'"' for path in paths), encoding='utf-8')
        subprocess.run([compiler,'@javac.args'],cwd=dest,check=True)
        for f in dest.rglob('*.class'):
            files[f.relative_to(dest).as_posix()] = f.read_bytes()
        files['META-INF/MANIFEST.MF'] = b'Manifest-Version: 1.0\r\n\r\n'
        target.parent.mkdir(parents=True,exist_ok=True)
        with zipfile.ZipFile(target,'w') as archive:
            for path, data in sorted(files.items()):
                archive.writestr(zipfile.ZipInfo(path),data,zipfile.ZIP_DEFLATED,9)
    print(target.name, len(files),'files, sha256',hashlib.sha256(target.read_bytes()).hexdigest())


if __name__ == '__main__':
    if len(sys.argv) not in (3,4):
        raise SystemExit(__doc__)
    build(Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3] if len(sys.argv)==4 else 'javac')
