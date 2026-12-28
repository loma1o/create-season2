"""Build an importable Prism profile from a verified local library cache."""
import argparse
import hashlib
import io
import json
import os
from pathlib import Path, PurePosixPath
import shutil
import subprocess
import tempfile
import tomllib
from urllib.parse import urlsplit, unquote
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
BASE = REPO / 'Create-Friends-S2-Test-Prism.zip'
PUBLIC = REPO / 'Create-Friends-S2-Test-Prism-Local.zip'
NOTICES = 'third-party/Notices-and-sources.zip'
NOTICES_SHA256 = '87e7f8cd0a19c467410f55e5cddb2dcf7eebf216e6cb301f9a3e3440644d0b2c'
FORM = PurePosixPath('net/neoforged/neoform/1.21.1-20240808.144430/neoform-1.21.1-20240808.144430.zip')
FORM_SHA256 = '3fcdf0f0d115774cfceaf206a05a6dc964e2189bfd00f5b5f863e37f4b7733c7'
PROFILE = 'patches/net.neoforged.json'
PROFILE_SUFFIX = b' (Local NeoForge 2)'
MAPPINGS = 'third-party/FriendsMappings-1.21.1.zip'
MAPPINGS_SHA256 = '03c94acc7843b287aa61cda5956e969dbf06fc2842b9b875aecc7b6aa7a2059b'
TABLE_SHA256 = '8081431dcb7c2428db07582db7135be739fa50b123103b3eaf14b2ae16ea37a6'
LICENSE_SHA256 = '32a22d22823a34d21582fbdc72c1b64cc55ebc6a06f364c6ea5ef96dd164cf18'
MC, NF = '1.21.1', '21.1.268'
META_SHA256 = 'eb3e4b9cee0f1c76e53f79dccae4cbade921dcc28065e7f30b3d410e0968395d'
BASE_SHA256 = 'bf48db79b05b68e03b6e87de0381442d1b3144cc1c81fa981ef2c38f0f61cacb'
INSTALLER = 'neoforge-' + NF + '-installer.jar'
INSTALLER_SHA256 = '6e9da1f350ab34b303ebdec2d446389bd176632d84b61f7ba52eb5a80086c8ff'
NEO = 'maven.neoforged.net'
MOJANG = 'libraries.minecraft.net'
SPI = 'io.github.zekerzhayard.forgewrapper.installer.detector.IFileDetector'
PROVIDER = 'friends.prism.FriendsLibraries'
ADAPTER = 'friends.prism:ForgeWrapper-Friends:1.1.0'


def check(ok, message):
    if not ok:
        raise ValueError(message)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def put(z, name, data):
    entry = ZipInfo(name, (2026, 1, 1, 0, 0, 0))
    entry.external_attr = 0o100644 << 16
    z.writestr(entry, data, compress_type=ZIP_DEFLATED, compresslevel=6)


def maven_path(coord):
    coords, _, ext = coord.partition('@')
    group, artifact, version, *classifier = coords.split(':')
    name = '-'.join([artifact, version, *classifier]) + '.' + (ext or 'jar')
    return PurePosixPath(group.replace('.', '/'), artifact, version, name)


def resolve(dirs, dep):
    a = dep['downloads']['artifact']
    rel = maven_path(dep['name'])
    check(unquote(urlsplit(a['url']).path).endswith('/' + str(rel)), dep['name'])
    check(a.get('path', str(rel)) == str(rel), 'Incorrect path for ' + dep['name'])
    for root in dirs:
        for path in (root / rel, root / rel.name):
            if path.is_file() and path.stat().st_size == a['size']:
                data = path.read_bytes()
                if hashlib.sha1(data).hexdigest() == a['sha1']:
                    return path, data
    raise ValueError('Missing or corrupt local dependency: ' + str(rel))


def adapter(wrapper, records):
    home = os.environ.get('JAVA_HOME')
    compiler = str(Path(home) / 'bin' / 'javac') if home else shutil.which('javac')
    check(compiler, 'Use JDK 21')
    with tempfile.TemporaryDirectory() as tmp:
        subprocess.run([compiler, '--release', '21', '-encoding', 'UTF-8', '-proc:none',
                        '-cp', str(wrapper), '-d', tmp, str(HERE / 'FriendsLibraries.java')], check=True)
        out = io.BytesIO()
        with ZipFile(out, 'w') as z:
            put(z, 'META-INF/services/' + SPI, (PROVIDER + '\n').encode())
            put(z, 'friends/prism/files.tsv', ('\n'.join(sorted(records)) + '\n').encode())
            for path in sorted(Path(tmp).rglob('*.class')):
                put(z, path.relative_to(tmp).as_posix(), path.read_bytes())
        return out.getvalue()


def embedded(profile, dirs, personal):
    """Keep the original main class, upstream arguments, non-NeoForged URLs and packwiz."""
    files, records, seen = {}, [], {}
    wrapper = None
    for part in ('libraries', 'mavenFiles'):
        for index, dep in enumerate(profile[part]):
            a = dep['downloads']['artifact']
            host = urlsplit(a['url']).hostname
            if host == 'files.prismlauncher.org':
                check(dep['name'].startswith('io.github.zekerzhayard:ForgeWrapper:'), dep['name'])
                wrapper, _ = resolve(dirs, dep)
            elif host == NEO:
                rel = maven_path(dep['name'])
                if rel == FORM and not personal:
                    # Use the separately licensed source table. No NeoForm release or Maven request.
                    check(part == 'mavenFiles' and rel.name not in seen, 'Unexpected NeoForm entry')
                    seen[rel.name] = (rel, a['sha1'])
                    records.append('mappings\t' + MAPPINGS_SHA256 + '\t' + str(rel))
                    continue
                if rel.name not in seen:
                    _, data = resolve(dirs, dep)
                    files['libraries/' + rel.name] = data
                    records.append('local\t' + sha(data) + '\t' + str(rel))
                    seen[rel.name] = (rel, a['sha1'])
                check(seen[rel.name] == (rel, a['sha1']), 'Local filename collision ' + rel.name)
                profile[part][index] = {'name': dep['name'], 'MMC-hint': 'local'}
            else:
                check(host == MOJANG, 'Unexpected host ' + host)

    if not personal:
        profile['mavenFiles'] = [x for x in profile['mavenFiles'] if maven_path(x['name']) != FORM]
    installer = files['libraries/' + INSTALLER]
    check(sha(installer) == INSTALLER_SHA256 and len(files) == (52 if personal else 51)
          and FORM.name in seen and wrapper, 'Unexpected release')
    with ZipFile(io.BytesIO(installer)) as jar:
        deps = {}
        jvm = json.loads(jar.read('version.json'))['arguments']['jvm']
        modules = {PurePosixPath(p.removeprefix('${library_directory}/'))
                   for p in jvm[jvm.index('-p') + 1].split('${classpath_separator}')}
        for resource in ('version.json', 'install_profile.json'):
            for dep in json.loads(jar.read(resource))['libraries']:
                a = dep['downloads']['artifact']
                check(deps.setdefault(dep['name'], dep)['downloads']['artifact']['sha1'] == a['sha1'],
                      'Conflicting installer libraries')
    counts = {NEO: 0, MOJANG: 0}
    for dep in deps.values():
        a = dep['downloads']['artifact']
        host = urlsplit(a['url']).hostname
        counts[host] += 1
        rel = maven_path(dep['name'])
        if host == NEO:
            check(seen.get(rel.name) == (rel, a['sha1']), 'Uncovered installer file ' + rel.name)
        else:
            _, data = resolve(dirs, dep)
            records.append('prism\t' + sha(data) + '\t' + str(rel))
    check(counts == {NEO: 51, MOJANG: 19}, 'Unexpected NeoForge dependency graph')
    # ForgeWrapper loads these from the nested Maven tree as boot modules. Giving the
    # same modules a second, flat path on the legacy classpath breaks BootstrapLauncher.
    for section in ('libraries', 'mavenFiles'):
        local = {maven_path(x['name']) for x in profile[section] if x.get('MMC-hint') == 'local'}
        check(len(modules) == 8 and modules <= local, 'Unexpected boot module list')
    profile['libraries'] = [x for x in profile['libraries'] if maven_path(x['name']) not in modules]
    profile['libraries'].append({'name': ADAPTER, 'MMC-hint': 'local'})
    files['libraries/' + maven_path(ADAPTER).name] = adapter(wrapper, records)
    files[PROFILE] = (json.dumps(profile, indent=2, ensure_ascii=False) + '\n').encode()
    check(NEO.encode() not in files[PROFILE], 'NeoForge download left in Prism profile')
    return files


def verify_notices(data, files):
    check(sha(data) == NOTICES_SHA256, 'Unexpected source and license bundle')
    with ZipFile(io.BytesIO(data)) as z:
        rows = z.read('libraries.tsv').decode('utf8').splitlines()[1:]
        checksums = {row.split('\t')[0]: row.split('\t')[1] for row in rows}
        bundled = {name.split('/')[1]: sha(raw) for name, raw in files.items()
                   if name.startswith('libraries/') and name != 'libraries/' + maven_path(ADAPTER).name}
        check(len(checksums) == 51 and checksums == bundled, 'Unexpected public libraries')


def source_mappings(root):
    """Package only the upstream GitHub data and license required for the client's MCP_DATA step."""
    table = (root / 'versions/release/1.21.1/joined.tsrg').read_bytes()
    license_text = (root / 'LICENSE').read_bytes()
    check(sha(table) == TABLE_SHA256 and sha(license_text) == LICENSE_SHA256,
          'Use unmodified data and LICENSE from the pinned GitHub revision with LF line endings')
    upstream = 'https://github.com/neoforged/NeoForm/blob/0f44c2ccf09c86a04dd5382df47fe7bd158b4ebb/'
    notice = (
        'Create Friends / Minecraft 1.21.1 / mapping input for the client installer\n'
        '\nThis is a custom mapping-only package assembled by Create Friends.\n'
        'It is not the NeoForm release or a general-purpose replacement.\n'
        'The data file is unmodified. The minimal config.json is ours.\n'
        'Only the instance-local installer input path follows the original coordinate.\n'
        'Original data copyright (c) 2018 Forge Development LLC.\n'
        f'Source: {upstream}versions/release/1.21.1/joined.tsrg\n'
        f'License: {upstream}LICENSE (included verbatim)\n'
        'No official Mojang mappings, client JAR or original Maven package included.\n')
    data = io.BytesIO()
    with ZipFile(data, 'w') as z:
        put(z, 'config.json', b'{"data":{"mappings":"config/joined.tsrg"}}\n')
        put(z, 'config/joined.tsrg', table)
        put(z, 'LICENSE', license_text)
        put(z, 'NOTICE.txt', notice.encode())
    return data.getvalue()


def verify_mappings(data):
    check(sha(data) == MAPPINGS_SHA256, 'Unexpected mapping package')
    with ZipFile(io.BytesIO(data)) as z:
        check(z.namelist() == ['config.json', 'config/joined.tsrg', 'LICENSE', 'NOTICE.txt'],
              'Unexpected mapping package entries')
        check(json.loads(z.read('config.json')) == {'data': {'mappings': 'config/joined.tsrg'}},
              'Unexpected mapping config')
        check(sha(z.read('config/joined.tsrg')) == TABLE_SHA256 and sha(z.read('LICENSE')) == LICENSE_SHA256,
              'Invalid source table or license')


def build(metadata, libraries, output, personal=False, notices=None, neoform_source=None):
    check(output.suffix == '.zip' and output.resolve() != BASE.resolve(), 'Use a separate ZIP')
    if personal:
        check(not output.resolve().is_relative_to(REPO), 'Personal builds must stay outside the repository')
    raw = metadata.read_bytes()
    check(sha(raw) == META_SHA256, 'Use verified Prism net.neoforged 21.1.268 metadata')
    profile = json.loads(raw)
    check(profile['version'] == NF and profile['requires'] == [{'uid': 'net.minecraft', 'equals': MC}],
          'Incompatible metadata')
    check(tomllib.loads((REPO / 'test/pack.toml').read_text('utf8'))['versions']
          == {'minecraft': MC, 'neoforge': NF}, 'Refresh the local profile for the current release')
    base = BASE.read_bytes()
    check(sha(base) == BASE_SHA256, 'Inspect changes to the standard Prism profile first')
    with ZipFile(io.BytesIO(base)) as z:
        files = {f: z.read(f) for f in z.namelist()}
    cfg = files['instance.cfg']
    name = b'name=Create Friends - Season 2 Test'
    check(cfg.count(name) == 1, 'Expected one instance name')
    files['instance.cfg'] = cfg.replace(name, name + PROFILE_SUFFIX)
    files.update(embedded(profile, libraries, personal))
    if not personal:
        if notices:
            data = notices.read_bytes()
        else:
            with ZipFile(PUBLIC) as released:
                data = released.read(NOTICES)
        verify_notices(data, files)
        files[NOTICES] = data
        if neoform_source:
            table = source_mappings(neoform_source)
        else:
            with ZipFile(PUBLIC) as released:
                table = released.read(MAPPINGS)
        verify_mappings(table)
        files[MAPPINGS] = table
    output.parent.mkdir(exist_ok=True, parents=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as tmp:
        work = Path(tmp) / 'profile.zip'
        with ZipFile(work, 'w') as z:
            for name, data in files.items():
                put(z, name, data)
        with ZipFile(work) as z:
            check(z.testzip() is None and len(z.namelist()) == (60 if personal else 61), 'Incomplete archive')
        digest = sha(work.read_bytes())
        if output.exists():
            check(sha(output.read_bytes()) == digest, 'Use a fresh destination for a new build')
        else:
            work.rename(output)
    print(output.name, output.stat().st_size, 'bytes SHA-256', digest)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--metadata', type=Path, required=True)
    parser.add_argument('--libraries', type=Path, action='append', required=True)
    parser.add_argument('--out', type=Path, required=True)
    options = parser.add_mutually_exclusive_group()
    options.add_argument('--personal', action='store_true', help='Include NeoForm locally. Do not redistribute.')
    options.add_argument('--notices', type=Path, help='Use a separate copy of the pinned notices ZIP')
    parser.add_argument('--neoform-source', type=Path, help='Root of the pinned NeoForm source checkout')
    args = parser.parse_args()
    if args.personal and args.neoform_source:
        parser.error('Choose either --personal or --neoform-source')
    build(args.metadata, args.libraries, args.out, args.personal, args.notices, args.neoform_source)
