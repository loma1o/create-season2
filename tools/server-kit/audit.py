"""Offline audit of the pinned pack; never starts Minecraft or installs a server."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import tomllib
import zipfile


def audit(repo, caches):
    metas = [(p, tomllib.loads(p.read_text('utf-8'))) for p in (repo / 'test/mods').glob('*.toml')]
    wanted = {m['filename'] for _, m in metas}
    candidates = {}
    for root in [repo / 'artifacts', *caches]:
        for path in root.rglob('*.jar'):
            if path.name in wanted:
                candidates.setdefault(path.name, []).append(path)
    report = {'runtime_tested': False, 'included': [], 'excluded_client': [], 'missing': [],
              'required_dependency_errors': [], 'warnings': []}
    all_ids = {'minecraft', 'neoforge', 'java'}
    dependencies = []

    def inspect(data, source):
        with zipfile.ZipFile(io.BytesIO(data)) as jar:
            if 'META-INF/neoforge.mods.toml' in jar.namelist():
                info = tomllib.loads(jar.read('META-INF/neoforge.mods.toml').decode('utf-8-sig'))
                owners = {mod['modId'] for mod in info.get('mods', [])}
                all_ids.update(owners)
                for mod, deps in info.get('dependencies', {}).items():
                    # The loader binds dependencies to declared mods in this file.
                    # Keep stray template sections visible without installing their dependencies.
                    if mod not in owners:
                        report['warnings'].append({'source': source, 'undeclared_dependency_owner': mod})
                        continue
                    for dep in deps:
                        required = dep['type'] == 'required' if 'type' in dep else dep.get('mandatory', True)
                        if required and dep.get('side', 'BOTH') != 'CLIENT':
                            dependencies.append((source, mod, dep['modId']))
            if 'META-INF/jarjar/metadata.json' in jar.namelist():
                for nested in json.loads(jar.read('META-INF/jarjar/metadata.json')).get('jars', []):
                    inspect(jar.read(nested['path']), source + '!' + nested['path'])

    # The Test index also carries local JARs directly, without a .pw.toml.
    # Only inspect indexed entries, never stray files from the build directory.
    index = tomllib.loads((repo / 'test/index.toml').read_text('utf-8'))
    for entry in index['files']:
        relative = Path(entry['file'])
        if relative.parent != Path('mods') or relative.suffix != '.jar' or entry.get('metafile'):
            continue
        path = repo / 'test' / relative
        if not path.is_file():
            report['missing'].append(relative.name)
            continue
        raw = path.read_bytes()
        algorithm = entry.get('hash-format', index['hash-format'])
        if hashlib.new(algorithm, raw).hexdigest() != entry['hash']:
            report['missing'].append(relative.name)
            continue
        inspect(raw, relative.name)
        report['included'].append({'file': relative.name, 'metafile': None,
                                   'sha256': hashlib.sha256(raw).hexdigest()})

    for metafile, meta in sorted(metas):
        if meta.get('side', 'both') == 'client':
            report['excluded_client'].append(meta['filename'])
            continue
        download = meta['download']
        chosen = None
        for candidate in candidates.get(meta['filename'], []):
            raw = candidate.read_bytes()
            if hashlib.new(download['hash-format'], raw).hexdigest() == download['hash']:
                chosen = candidate
                break
        if chosen is None:
            report['missing'].append(meta['filename'])
            continue
        inspect(raw, meta['filename'])
        report['included'].append({'file': meta['filename'], 'metafile': metafile.name,
                                   'sha256': hashlib.sha256(raw).hexdigest()})
    for source, mod, dependency in dependencies:
        if dependency not in all_ids:
            report['required_dependency_errors'].append({'source': source, 'mod': mod, 'requires': dependency})
    report['mod_ids'] = sorted(all_ids)
    # This proves declared presence only; version ranges, entrypoint linking and
    # dist-cleaning/mixins still need a separately authorized dedicated startup.
    report['limitations'] = ['No dedicated-server startup', 'No dependency version-range resolution',
                            'No claim of server entrypoint/mixin or gameplay compatibility']
    return report


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--cache', type=Path, action='append', required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    result = audit(Path(__file__).resolve().parents[2], args.cache)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8', newline='\n')
    print(json.dumps({key: len(result[key]) for key in ['included', 'excluded_client', 'missing', 'required_dependency_errors', 'warnings']}))
    print(json.dumps({'missing': result['missing'], 'dependencies': result['required_dependency_errors']}))
    raise SystemExit(bool(result['missing'] or result['required_dependency_errors']))
