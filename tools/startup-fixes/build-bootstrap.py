"""Compile a JRE-21-compatible, offline pre-start repair tool. No Minecraft launch."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]


def build(fixture, javac):
    jars = json.loads((fixture / 'jars.json').read_text('utf-8'))
    plans = []
    replacements = {}
    def add(prefix, config=None, clients=(), mode=''):
        names = [name for name in jars if name.startswith(prefix)]
        assert len(names) == 1, names
        name, = names
        data = Path(jars[name]).read_bytes()
        operations = []
        with zipfile.ZipFile(io.BytesIO(data)) as jar:
            if config:
                value = json.loads(jar.read(config))
                for mixin in clients:
                    assert value['mixins'].count(mixin) == 1, (name, mixin)
                    value['mixins'].remove(mixin)
                    value.setdefault('client', []).append(mixin)
                operations.append((config, (json.dumps(value, indent=2) + '\n').encode()))
            if mode == 'book':
                key = 'data/betterend/patchouli_books/guidebook/book.json'
                value = json.loads(jar.read(key))
                assert not value.get('use_resource_pack', False)
                value['use_resource_pack'] = True
                operations.append((key, (json.dumps(value, indent=2) + '\n').encode()))
            if mode == 'wdutils':
                outer = 'META-INF/jarjar/fancytabsections-6.0-NEOFORGE-1.21.1.jar'
                inner = 'META-INF/jarjar/wdUtils-1.2-NEOFORGE-1.21.1.jar'
                key = 'META-INF/neoforge.mods.toml'
                with zipfile.ZipFile(io.BytesIO(jar.read(outer))) as nested:
                    with zipfile.ZipFile(io.BytesIO(nested.read(inner))) as library:
                        value = library.read(key).decode()
                        value, count = re.subn(r'(?ms)^\[\[accessTransformers\]\]\s*\n\s*file\s*=\s*"META-INF/accesstransformer.cfg"\s*(?=^\[|\Z)', '', value)
                        assert count == 1, count
                        assert 'META-INF/accesstransformer.cfg' not in library.namelist()
                        operations.append((outer + '!' + inner + '!' + key, value.encode()))
            if mode == 'catglm':
                key = 'data/neoforge/loot_modifiers/global_loot_modifiers.json'
                value = json.loads(jar.read(key))
                missing = []
                for entry in value['entries']:
                    ns, path = entry.split(':')
                    if f'data/{ns}/loot_modifiers/{path}.json' not in jar.namelist():
                        missing.append(entry)
                assert missing == ['cataclysm_spellbooks:archaeology/cursed_pyramid_prison_modifier'], missing
                value['entries'] = [entry for entry in value['entries'] if entry not in missing]
                operations.append((key, (json.dumps(value, indent=2) + '\n').encode()))
        plans.append({'file': name, 'sha256': hashlib.sha256(data).hexdigest(), 'mode': mode, 'operations': operations})

    add('open-parties-and-claims-', 'openpartiesandclaims.mixins.json', ['MixinAbstractWidget'])
    add('create_simulated_additions-', 'create_simulated_additions.mixins.json', ['CreativeModeInventoryScreenBannerMixin', 'AbstractContainerScreenAccessorMixin'])
    add('createornithopterglider-', 'createornithopterglider.mixins.json', ['LocalPlayerMixin'])
    add('struts-', 'struts.mixins.json', ['StrutRenderSystemAccessor'])
    add('create-stuff-additions', 'mixins.create_sa.json', ['AbstractClientPlayerMixin'])
    add('BetterEnd-', mode='book')
    add('CloudWorksAPI-', mode='cloud')
    add('bclib-', mode='bclib')
    add('dashpanels-', mode='wdutils')
    add('cataclysm_spellbooks-', mode='catglm')
    lines = ['count=' + str(len(plans))]
    report = []
    for i, patch in enumerate(plans):
        prefix = f'patch.{i}.'
        for key in ('file', 'sha256', 'mode'):
            lines.append(prefix + key + '=' + patch[key])
        lines.append(prefix + 'count=' + str(len(patch['operations'])))
        for index, (entry, data) in enumerate(patch['operations']):
            lines.append(prefix + f'replace.{index}=' + entry)
            replacements[f'replacement/{i}/{index}'] = data
        report.append({key: value for key, value in patch.items() if key != 'operations'} | {'replacementEntries': [key for key, _ in patch['operations']]})
    with tempfile.TemporaryDirectory() as temp:
        classes = Path(temp) / 'classes'
        classes.mkdir()
        subprocess.run([str(javac), '-source', '21', '-target', '21', '--add-exports', 'java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED',
                        '-encoding', 'UTF-8', '-d', str(classes), str(HERE / 'FriendsServerRepair.java')], check=True)
        entries = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob('*.class')}
    entries.update(replacements)
    entries['META-INF/MANIFEST.MF'] = b'Manifest-Version: 1.0\r\nMain-Class: FriendsServerRepair\r\n\r\n'
    entries['plan.properties'] = ('\n'.join(lines) + '\n').encode()
    output = REPO / 'test/config/friends/server-startup-fixes.jar'
    output.parent.mkdir(exist_ok=True, parents=True)
    with zipfile.ZipFile(output, 'w') as archive:
        for name, data in sorted(entries.items()):
            info = zipfile.ZipInfo(name, (2020, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            archive.writestr(info, data)
    (HERE / 'bootstrap-review.json').write_text(json.dumps({'patches': report, 'sha256': hashlib.sha256(output.read_bytes()).hexdigest(),
                                                          'minecraftStarted': False}, indent=2) + '\n', encoding='utf-8', newline='\n')
    print(json.dumps({'patches': len(plans), 'output': output.name, 'bytes': output.stat().st_size}))


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('fixture', type=Path)
    parser.add_argument('--javac', type=Path, required=True)
    args = parser.parse_args()
    build(args.fixture, args.javac)
