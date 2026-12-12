"""Build independent compatibility code; no game/FML startup or patched mod redistribution."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import zipfile

here = Path(__file__).resolve().parent
repo = here.parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('classpath', type=Path)
parser.add_argument('elixirum', type=Path)
parser.add_argument('legacy_api', type=Path, help='Compile-only official Fragmentum 0.0.13; never packaged')
parser.add_argument('work', type=Path)
parser.add_argument('--jdk', type=Path, default=Path('D:/tool/prism/java/java-runtime-delta/bin'))
args = parser.parse_args()
args.work.mkdir(parents=True, exist_ok=True)
legacy = 'dev/obscuria/fragmentum/'
target = 'dev/createfriends/adventure/'
mapping = {
    'api/Deferred': 'Legacy$Deferred',
    'api/Fragmentum': 'Legacy$PlatformAccess',
    'api/IPlatform': 'Legacy$PlatformInfo',
    'api/v1/common/FragmentumRegistry': 'Legacy$RegistryAccessBridge',
    'api/v1/common/IRegistrar': 'Legacy$Registrar',
    'api/v1/common/FragmentumFactory': 'Legacy$Factory',
    'api/v1/common/FragmentumNetworking': 'Legacy$Networking',
    'api/v1/common/IPayloadRegistrar': 'Legacy$PayloadRegistrar',
    'api/v1/common/event/Event': 'Legacy$Callbacks',
    'api/v1/common/event/EventToken': 'Legacy$Token',
    'api/v1/common/event/EventHandler': 'Legacy$EventHandler',
    'api/v1/common/easing/Easing': 'Legacy$Easing',
    'api/v1/common/easing/EasingFunction': 'Legacy$EasingFunction',
    'api/v1/common/text/TextWrapper': 'Legacy$TextWrapper',
    'api/v1/server/FragmentumServerRegistry': 'Legacy$ServerRegistry',
    'api/v1/server/FragmentumServerRegistry$CommandRegistrar': 'Legacy$CommandRegistrar',
    'api/v1/server/FragmentumServerEvents': 'Legacy$ServerEvents',
    'api/v1/server/FragmentumServerEvents$Start': 'Legacy$ServerStart',
    'api/v1/server/FragmentumServerEvents$Stop': 'Legacy$ServerStop',
    'api/v1/server/FragmentumServerEvents$Save': 'Legacy$ServerSave',
    'api/v1/server/FragmentumServerEvents$StartDataReload': 'Legacy$ServerReload',
    'api/v1/client/FragmentumClientRegistry': 'ClientLegacy$RegistryBridge',
    'api/v1/client/IClientRegistrar': 'ClientLegacy$Registrar',
    'api/v1/client/IClientRegistrar$ItemColorProvider': 'ClientLegacy$ItemColorProvider',
    'api/v1/client/IClientRegistrar$ModelLayerProvider': 'ClientLegacy$ModelLayerProvider',
    'api/v1/client/IClientRegistrar$TexturedParticleProvider': 'ClientLegacy$TexturedParticleProvider',
    'api/v1/client/FragmentumClientEvents': 'ClientLegacy$Events',
    'api/v1/client/FragmentumClientEvents$ClientTick': 'ClientLegacy$ClientTick',
    'api/v1/client/FragmentumClientEvents$WorldRender': 'ClientLegacy$WorldRender',
}
mapping = {legacy + k: target + v for k, v in mapping.items()}
with zipfile.ZipFile(args.elixirum) as z:
    names = [name[:-6].replace('/', '.') for name in z.namelist()
             if name.endswith('.class') and legacy.encode() in z.read(name)]
    for required in ('dev.obscuria.elixirum.server.ServerIngredients',
                     'dev.obscuria.elixirum.common.alchemy.brewing.BrewingProcessor'):
        if required not in names: names.append(required)
names.append('net.sweenus.simplytooltips.SimplyTooltips')
names.append('net.sweenus.simplyswords.loot.PityLootManager')
names.append('net.sweenus.simplyswords.api.SimplySwordsAPI')
names.extend('com.klikli_dev.occultism.common.entity.job.'+kind+'WeatherJob' for kind in ('Rain','Thunder','Clear'))

script = (here / 'coremod.js').read_text('utf-8').replace('MAPPINGS', json.dumps(mapping)).replace('NAMES', json.dumps(sorted(names)))
classes = args.work / 'classes'
classes.mkdir(exist_ok=True)
cp = args.classpath.read_text().strip().replace('\\', '/') + ';' + args.elixirum.resolve().as_posix() + ';' + args.legacy_api.resolve().as_posix()
sources = sorted((here / 'src').rglob('*.java'))
flags = args.work / 'javac.args'
flags.write_text('--release 21 -proc:none -encoding UTF-8 -cp "' + cp + '" -d "' + classes.resolve().as_posix() + '" '
                 + ' '.join('"' + p.as_posix() + '"' for p in sources), encoding='utf-8')
subprocess.run([str(args.jdk / 'javac.exe'), '@' + str(flags)], check=True)
entries = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob('*.class')}
assert not any(k.startswith('dev/obscuria/') for k in entries), 'No split packages or copied original classes'
entries['META-INF/neoforge.mods.toml'] = (here / 'neoforge.mods.toml').read_bytes()
entries['META-INF/coremods.json'] = b'{"friends_elixirum":"META-INF/friends-elixirum.js"}\n'
entries['META-INF/friends-elixirum.js'] = script.encode()
entries['LICENSE'] = (here / 'LICENSE').read_bytes()
artifact = repo / 'artifacts/friends-adventure-compat-0.1.0.jar'
with zipfile.ZipFile(artifact, 'w', compression=zipfile.ZIP_DEFLATED) as z:
    for name in sorted(entries):
        info=zipfile.ZipInfo(name,(2020,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,entries[name])
report={'artifact':artifact.name,'sha256':hashlib.sha256(artifact.read_bytes()).hexdigest(),
        'elixirumSha256':hashlib.sha256(args.elixirum.read_bytes()).hexdigest(),'coremodTargets':sorted(names),
        'mapping':mapping,'minecraftStarted':False,'originalJarsModified':False}
(args.work/'build.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
(args.work/'friends-elixirum.js').write_text(script,encoding='utf-8')
print(json.dumps({k:v for k,v in report.items() if k not in ('mapping','coremodTargets')}))
