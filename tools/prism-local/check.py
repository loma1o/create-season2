"""Exercise the real installer without starting Minecraft. Default to an offline NeoForge cache."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZipFile

from build import (ADAPTER, BASE, FORM, FORM_SHA256, HERE, INSTALLER, MC, MOJANG, NEO,
                   NF, NOTICES, PROFILE, check, maven_path, resolve, sha, urlsplit, verify_notices)

CLIENT = 'net/neoforged/neoforge/21.1.268/neoforge-21.1.268-client.jar'
MC_SHA256 = '499f6897d1837516680f3114072d8106e11c9adcd933fe5cf051b551089b0c99'
PATCHED_SHA256 = '374997701b28d3c9374d5dd5fa8bdd96e4143a6786ccba660246b4451a0be23d'


def digest(folder):
    return {f.relative_to(folder): sha(f.read_bytes()) for f in folder.rglob('*') if f.is_file()}


def exercise(bundle, prism, work, download=False):
    inst = work / 'Новый профиль' / 'Create Friends'
    shared = work / 'Prism' / 'libraries'
    local = inst / 'libraries'
    classes = work / 'classes'
    with ZipFile(bundle) as z, ZipFile(BASE) as base:
        check(z.testzip() is None and len(z.namelist()) == len(set(z.namelist())) == 60, 'ZIP entries')
        for name in base.namelist():
            data = z.read(name)
            if name == 'instance.cfg':
                data = data.replace(b' (Local NeoForge)', b'')
            check(data == base.read(name), name)
        meta = json.loads(z.read(PROFILE))
        check(meta['uid'] == 'net.neoforged' and meta['version'] == NF, 'NeoForge version')
        check(NEO.encode() not in z.read(PROFILE), 'Unexpected Maven network request')
        expected = set(base.namelist()) | {PROFILE}
        expected.update('libraries/' + maven_path(x['name']).name
                        for kind in ('libraries', 'mavenFiles') for x in meta[kind] if x.get('MMC-hint') == 'local')
        public = NOTICES in z.namelist()
        if public:
            expected.add(NOTICES)
            verify_notices(z.read(NOTICES), {n: z.read(n) for n in expected if n.startswith('libraries/')})
            check('libraries/' + FORM.name not in expected, 'NeoForm in public archive')
        else:
            check(not download and sha(z.read('libraries/' + FORM.name)) == FORM_SHA256,
                  'Use --download only for a public archive')
        check(expected == set(z.namelist()), 'Unexpected archive contents')
        z.extractall(inst)

    mc = json.loads((prism / 'meta/net.minecraft' / (MC + '.json')).read_bytes())
    cp = {}
    wrapper = None

    def stage(dep, on_cp):
        nonlocal wrapper
        rel = maven_path(dep['name'])
        if dep.get('MMC-hint') == 'local':
            dest = local / rel.name
            check(dest.is_file() and 'downloads' not in dep, f'Local dependency {rel}')
        else:
            host = urlsplit(dep['downloads']['artifact']['url']).hostname
            check(host in (MOJANG, 'piston-data.mojang.com', 'files.prismlauncher.org'), host)
            dest = shared / rel
            if 'ForgeWrapper:' in dep['name']:
                wrapper = dest
            if not dest.exists():
                dest.parent.mkdir(parents=True, exist_ok=True)
                if dep is mc['mainJar']:
                    data = (prism / 'libraries' / rel).read_bytes()
                    check(sha(data) == MC_SHA256, 'Minecraft client mismatch')
                else:
                    _, data = resolve([prism / 'libraries'], dep)
                dest.write_bytes(data)
        if on_cp:
            cp[dep['name']] = dest

    for dep in mc['libraries']:
        if not dep.get('rules'):
            stage(dep, True)
    for dep in meta['libraries']:
        stage(dep, True)
    for dep in meta['mavenFiles']:
        stage(dep, False)
    stage(mc['mainJar'], True)
    check(wrapper and ADAPTER in cp and not (shared / 'net/neoforged').exists(), 'Clean fixture')
    if public and not download:
        cache = (prism / 'libraries' / FORM).read_bytes()
        check(sha(cache) == FORM_SHA256, 'Expected valid NeoForm in Prism cache')
        (shared / FORM).parent.mkdir(parents=True)
        (shared / FORM).write_bytes(cache)
    check(len([v for v in cp.values() if v.parent == local]) == 24, 'Wrong local classpath')
    java_home = Path(os.environ['JAVA_HOME']) / 'bin'
    subprocess.run([java_home / 'javac', '--release', '21', '-encoding', 'UTF-8', '-proc:none', '-cp',
                    wrapper, '-d', classes, HERE / 'Probe.java'], check=True)
    hosts = work / 'hosts'
    hosts.write_text('127.0.0.1 localhost\n', encoding='ascii')
    launcher = prism / 'jars/NewLaunch.jar'
    check(launcher.is_file(), 'Need Prism NewLaunch.jar for the probe')
    classpath = os.pathsep.join(p.as_posix() for p in (launcher, classes, *cp.values()))
    base = [java_home / 'java', '-Xmx2048m', '-XX:ActiveProcessorCount=4', '-Djava.awt.headless=true',
            '-cp', classpath, 'org.prismlauncher.EntryPoint']

    def run(*extra, expect=None):
        args = base if 'fresh' in extra or 'download' in extra else [
            base[0], '-Djdk.net.hosts.file=' + str(hosts), *base[1:]]
        # NewLaunch reads its launcher parameters from stdin. Probe replaces the game entry point.
        commands = ['mainClass friends.check.Probe', 'param ' + (extra[0] if extra else 'warm'),
                    'windowParams 854x480', 'launcherBrand PrismLauncher', 'launcher standard', 'launch', '']
        p = subprocess.run(args, input='\n'.join(commands).encode('ascii'), cwd=inst / '.minecraft', stdout=subprocess.PIPE,
                           stderr=subprocess.STDOUT, timeout=220)
        out = p.stdout.decode('utf8', errors='replace')
        if (expect is None and p.returncode) or (expect is not None and (not p.returncode or expect not in out)):
            print(out[:340], *[line for line in out.splitlines() if 'Exception:' in line][:4],out[-1200:])
            raise RuntimeError(f'Probe failed, exit {p.returncode}, expected {expect!r}')
        print('\n'.join(line for line in out.splitlines() if '[Create Friends]' in line or 'OK:' in line or 'Vanilla metadata:' in line)
              if expect is None else 'OK: rejected ' + expect, flush=True)
        return out

    before = digest(shared)
    paths = run('download' if download else 'paths')
    check('prepared 70 files' in paths, 'Fresh profile without Mojang mapping')
    check(('Downloading missing NeoForm' in paths) == download, 'Unexpected NeoForm request')
    check(sha((local / FORM).read_bytes()) == FORM_SHA256, 'Incorrect NeoForm')
    check('OK: bootstrap resolved' in run('fresh'), 'First installation')
    generated = local / CLIENT
    check(generated.stat().st_size > 1_000_000, 'No patched client')
    with ZipFile(generated) as z:
        check(z.testzip() is None and 'net/minecraft/client/main/Main.class' in z.namelist(), 'Incomplete client')
    first = sha(generated.read_bytes())
    check(first == PATCHED_SHA256, 'Mismatch with independently patched NeoForge client')
    warm = run()
    check('prepared 0 files' in warm and 'OK: bootstrap resolved' in warm, 'Warm start failed')
    check(sha(generated.read_bytes()) == first, 'Client changed on another launch')
    test_library = local / 'net/neoforged/neoforge/21.1.268/neoforge-21.1.268-universal.jar'
    test_library.write_bytes(b'broken copy')
    check('prepared 1 files' in run('paths') and test_library.read_bytes() == (local / test_library.name).read_bytes(),
          'Copy recovery failed')
    check(before == digest(shared), 'Shared library folder changed')
    if public:
        # Only alter fixtures in the temporary directory, never the real Prism data.
        original = (local / FORM).read_bytes()
        (shared / FORM).parent.mkdir(parents=True, exist_ok=True)
        (shared / FORM).write_bytes(b'corrupt cache')
        check('prepared 0 files' in run('paths'), 'Warm profile needs shared NeoForm')
        (local / FORM).write_bytes(b'corrupt copy')
        (local / FORM.name).write_bytes(original)
        check('prepared 1 files' in run('paths') and (local / FORM).read_bytes() == original,
              'Manual offline NeoForm recovery')
        check((shared / FORM).read_bytes() == b'corrupt cache', 'Real cache must be read only')
        print('OK: offline recovery from instance libraries with bad shared NeoForm')
    (local / INSTALLER).write_bytes(b'corrupt')
    run('paths', expect='Missing or corrupt bundled library ' + INSTALLER)
    print('OK: no shared writes, original packwiz command and clean output. Client SHA-256', first)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('bundle', type=Path)
    parser.add_argument('--prism', type=Path, required=True)
    parser.add_argument('--download', action='store_true', help='Exercise first-run NeoForm retrieval without a cache')
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as tmp:
        exercise(args.bundle.resolve(), args.prism.resolve(), Path(tmp).resolve(), args.download)
