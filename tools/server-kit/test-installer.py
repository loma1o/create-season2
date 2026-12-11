"""Exercise the real pinned packwiz installer against a loopback fixture; no Minecraft."""
import argparse
import hashlib
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import io
import json
from pathlib import Path
import subprocess
import threading
import zipfile


def sha(data):
    return hashlib.sha256(data).hexdigest()


def exercise(java, bootstrap, installer, work):
    source = work / 'http'
    destination = work / 'installed'
    source.mkdir(parents=True)
    destination.mkdir()

    class Handler(SimpleHTTPRequestHandler):
        def __init__(self, *args, **kwargs):
            super().__init__(*args, directory=str(source), **kwargs)

        def log_message(self, *args):
            pass

    server = ThreadingHTTPServer(('127.0.0.1', 0), Handler)
    base = f'http://127.0.0.1:{server.server_port}'
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()

    def generate(revision):
        entries = []
        for side in ('client', 'both', 'server'):
            payload = io.BytesIO()
            with zipfile.ZipFile(payload, 'w') as archive:
                archive.writestr('fixture.txt', f'Not a Minecraft mod: {side} revision {revision}')
            raw = payload.getvalue()
            filename = f'{side}-{revision}.jar'
            (source / filename).write_bytes(raw)
            relative = f'mods/{side}.pw.toml'
            meta = (f'name = "Fixture {side}"\nfilename = "{filename}"\nside = "{side}"\n'
                    f'[download]\nurl = "{base}/{filename}"\nhash-format = "sha256"\nhash = "{sha(raw)}"\n').encode()
            path = source / relative
            path.parent.mkdir(exist_ok=True)
            path.write_bytes(meta)
            entries.append((relative, sha(meta), True))
        raw = f'fixture revision {revision}\n'.encode()
        (source / 'fixture-config.txt').write_bytes(raw)
        entries.append(('fixture-config.txt', sha(raw), False))
        index = 'hash-format = "sha256"\n'
        for name, digest, meta in entries:
            index += f'\n[[files]]\nfile = "{name}"\nhash = "{digest}"\n'
            if meta:
                index += 'metafile = true\n'
        (source / 'index.toml').write_bytes(index.encode('utf-8'))
        pack = (f'name = "Server side installation fixture"\nauthor = "Create Friends"\nversion = "{revision}"\n'
                'pack-format = "packwiz:1.1.0"\n[index]\nfile = "index.toml"\nhash-format = "sha256"\n'
                f'hash = "{sha(index.encode())}"\n[versions]\nminecraft = "1.21.1"\nneoforge = "21.1.256"\n')
        (source / 'pack.toml').write_bytes(pack.encode('utf-8'))

    try:
        for revision in (1, 2):
            generate(revision)
            result = subprocess.run([str(java), '-jar', str(bootstrap), '--bootstrap-no-update',
                                     '--bootstrap-main-jar', str(installer), '-g', '-s', 'server', base + f'/pack.toml?friends={revision}'],
                                    cwd=destination, text=True, capture_output=True, timeout=60,
                                    creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))
            (work / f'installer-{revision}.log').write_text(result.stdout + '\n' + result.stderr, encoding='utf-8')
            assert result.returncode == 0, f'Installer failed: see {work}/installer-{revision}.log'
            installed = sorted(path.name for path in (destination / 'mods').glob('*.jar'))
            assert installed == [f'both-{revision}.jar', f'server-{revision}.jar'], installed
            assert (destination / 'fixture-config.txt').read_text() == f'fixture revision {revision}\n'
    finally:
        server.shutdown()
        server.server_close()
    return {'passed': True, 'realPackwizInstaller': '0.5.14', 'revisions': 2,
            'serverAndBothInstalled': True, 'clientExcluded': True, 'obsoleteJarsRemoved': True,
            'network': 'loopback fixture only', 'minecraftStarted': False}


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    for arg in ('java', 'bootstrap', 'installer', 'work'):
        parser.add_argument('--' + arg, type=Path, required=True)
    args = parser.parse_args()
    result = exercise(args.java, args.bootstrap, args.installer, args.work)
    (args.work / 'result.json').write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8')
    print(json.dumps(result))
