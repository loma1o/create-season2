"""Build the Windows server starter ZIP without launching Minecraft.

Optional first import: --preset-export <native PresetExport ZIP>
                      --reterraforged-jar <pinned ReTerraForged JAR>
"""
import argparse
import hashlib
import json
from pathlib import Path
import tomllib
import zipfile

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
TEMPLATE = HERE / 'template'


def sha(data):
    return hashlib.sha256(data).hexdigest()


def zip_bytes(entries, destination):
    with zipfile.ZipFile(destination, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as output:
        for name, data in sorted(entries.items()):
            item = zipfile.ZipInfo(name, (2020, 1, 1, 0, 0, 0))
            item.compress_type = zipfile.ZIP_DEFLATED
            item.external_attr = 0o100644 << 16
            output.writestr(item, data)


def build(export=None, rtf=None):
    source = REPO / 'test/config/reterraforged/presets/Create Friends 1024.json'
    preset_zip = TEMPLATE / 'Create-Friends-1024.zip'
    if export:
        with zipfile.ZipFile(export) as jar:
            entries = {name: jar.read(name) for name in jar.namelist() if not name.endswith('/')}
    with zipfile.ZipFile(export or preset_zip) as jar:
        exported = json.loads(jar.read('data/reterraforged/reterraforged/worldgen/preset/preset.json'))
        if exported != json.loads(source.read_text('utf-8')):
            raise ValueError('Native exported preset differs from the current pack. Re-export it; do not silently reuse the default.')
        erosion_keys = {
            'dirt_min': 'dirtMin', 'dirt_steepness': 'dirtSteepness', 'dirt_var': 'dirtVariance',
            'rock_min': 'rockMin', 'rock_steepness': 'rockSteepness', 'rock_var': 'rockVariance',
            'scree_steepness': 'screeSteepness', 'rock_line_steepness': 'rockLineSteepness',
        }
        for feature in ('erode', 'decorate_snow'):
            data = json.loads(jar.read(f'data/reterraforged/worldgen/configured_feature/{feature}.json'))['config']
            config = data['erode_config'] if feature == 'decorate_snow' else data
            for field, source_field in erosion_keys.items():
                if config[field] != exported['surface']['erosion'][source_field]:
                    raise ValueError(f'Preset mismatch in {feature}.{field}')
        noise = json.loads(jar.read('data/minecraft/worldgen/noise_settings/overworld.json'))
        # A minimal RTF-only export has the same preset JSON but silently
        # drops the modded surface rules (e.g. White Mesa becomes grass).
        surface = json.dumps(noise['surface_rule'])
        if '"terralith:white_mesa"' not in surface or '"terralith:warped_mesa"' not in surface:
            raise ValueError('Export Create Friends 1024 with Terralith present in the full client.')
        dimension = json.loads(jar.read('data/minecraft/dimension_type/overworld.json'))
        assert noise['sea_level'] == 144 and dimension['min_y'] == -256 and dimension['height'] == 1280
    if export:
        # Validate before replacing the known-good archive. Keep the UI file
        # identical to the native export, including its byte-level fingerprint.
        source.write_bytes(entries['data/reterraforged/reterraforged/worldgen/preset/preset.json'])
        zip_bytes(entries, preset_zip)
    if rtf:
        with zipfile.ZipFile(rtf) as jar:
            for name in ('LICENSE_reterraforged', 'licenses/reterraforged/COPYING', 'licenses/reterraforged/LICENSE-MIT'):
                path = TEMPLATE / 'licenses' / Path(name).name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(jar.read(name).replace(b'\r\n', b'\n').rstrip(b'\n') + b'\n')
    pack = tomllib.loads((REPO / 'test/pack.toml').read_text('utf-8'))
    manifest = {
        'schema': 1, 'kitVersion': '1.2.1', 'baselinePackVersion': pack['version'],
        'minecraft': pack['versions']['minecraft'], 'neoforge': pack['versions']['neoforge'],
        'packUrl': 'https://loma1o.github.io/create-season2/test/pack.toml',
        'bootstrapUrl': 'https://github.com/packwiz/packwiz-installer-bootstrap/releases/download/v0.0.3/packwiz-installer-bootstrap.jar',
        'bootstrapSha256': 'a8fbb24dc604278e97f4688e82d3d91a318b98efc08d5dbfcbcbcab6443d116c',
        'packwizUrl': 'https://github.com/packwiz/packwiz-installer/releases/download/v0.5.14/packwiz-installer.jar',
        'packwizSha256': 'c9f646908d340d84773948a9a7d98bc1dae250d35e1016dc6e2b8459760b5598',
        'neoforgeUrl': 'https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-installer.jar',
        'neoforgeSha256': '6e9da1f350ab34b303ebdec2d446389bd176632d84b61f7ba52eb5a80086c8ff',
        'worldPresetSha256': sha(preset_zip.read_bytes()),
        'presetSourceSha256': sha(source.read_bytes()),
        'dedicatedRuntimeTested': False,
    }
    assert manifest['minecraft'] == '1.21.1' and manifest['neoforge'] == '21.1.268', 'Update installer pins and validate a new kit for this loader.'
    # One native export for the Windows kit and server-side packwiz (Docker).
    # The client selects a preset in the UI and must not globally force this datapack.
    artifact = REPO / 'artifacts' / ('Create-Friends-1024-' + manifest['worldPresetSha256'][:12] + '.zip')
    if not artifact.is_file() or artifact.read_bytes() != preset_zip.read_bytes():
        artifact.write_bytes(preset_zip.read_bytes())
    pin = REPO / 'test/config/paxi/datapacks/create-friends-1024.pw.toml'
    pin.write_text(
        'name = "Create Friends 1024"\nfilename = "Create-Friends-1024.zip"\nside = "server"\n\n'
        f'[download]\nurl = "https://loma1o.github.io/create-season2/artifacts/{artifact.name}"\n'
        f'hash-format = "sha256"\nhash = "{manifest["worldPresetSha256"]}"\n',
        encoding='utf-8', newline='\n')
    (TEMPLATE / 'kit.json').write_text(json.dumps(manifest, indent=2) + '\n', encoding='utf-8', newline='\n')
    (TEMPLATE / 'settings.json').write_text(json.dumps({'java': 'java', 'autoUpdate': True}, indent=2) + '\n', encoding='utf-8', newline='\n')
    for action in ('INSTALL', 'START', 'UPDATE', 'BACKUP', 'CHECK'):
        script = '@echo off\r\ncd /d "%~dp0"\r\npowershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0server.ps1" -Action ' + action.title() + '\r\nset "FRIENDS_EXIT=%ERRORLEVEL%"\r\npause\r\nexit /b %FRIENDS_EXIT%\r\n'
        (TEMPLATE / (action + '.cmd')).write_bytes(script.encode('ascii'))
    entries = {'Create-Friends-Server-Test/' + p.relative_to(TEMPLATE).as_posix(): p.read_bytes()
               for p in TEMPLATE.rglob('*') if p.is_file()}
    # Include the static, pinned-JAR inventory; it deliberately does not claim runtime acceptance.
    entries['Create-Friends-Server-Test/server-audit.json'] = (HERE / 'server-audit.json').read_bytes()
    destination = REPO / 'Create-Friends-S2-Test-Server.zip'
    zip_bytes(entries, destination)
    result = {'archive': destination.name, 'bytes': destination.stat().st_size,
              'sha256': sha(destination.read_bytes()), 'files': len(entries),
              'dedicatedRuntimeTested': False}
    (HERE / 'build-result.json').write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8', newline='\n')
    print(json.dumps(result))


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--preset-export', type=Path)
    parser.add_argument('--reterraforged-jar', type=Path)
    args = parser.parse_args()
    build(args.preset_export, args.reterraforged_jar)
