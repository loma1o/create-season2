from pathlib import Path
import argparse,subprocess,zipfile,hashlib,json,tomllib
here=Path(__file__).resolve().parent;repo=here.parents[1]
p=argparse.ArgumentParser();p.add_argument('classpath',type=Path);p.add_argument('work',type=Path);a=p.parse_args();a.work.mkdir(parents=True,exist_ok=True)
classes=a.work/'classes';classes.mkdir(exist_ok=True)
cp=a.classpath.read_text().strip().replace('\\','/');sources=list((here/'src').rglob('*.java'))
arg=a.work/'compile.args';arg.write_bytes(('-proc:none --release 21 -encoding UTF-8 -cp "'+cp+'" -d "'+classes.resolve().as_posix()+'" '+' '.join('"'+s.as_posix()+'"' for s in sources)).encode())
subprocess.run(['D:/tool/prism/java/java-runtime-delta/bin/javac.exe','@'+str(arg)],check=True)
entries={f.relative_to(classes).as_posix():f.read_bytes() for f in classes.rglob('*.class')}
resources=here/'resources'
def read_resource(path):
 return path.read_text(encoding='utf-8').encode('utf-8')
entries.update({f.relative_to(resources).as_posix():read_resource(f) for f in (resources/'data').rglob('*.json')})
entries['META-INF/coremods.json']=b'{"friends_dragon_control":"META-INF/friends-dragon-control.js"}\n'
entries['META-INF/friends-dragon-control.js']=read_resource(here/'coremod.js')
entries['META-INF/neoforge.mods.toml']=read_resource(here/'neoforge.mods.toml')
entries['LICENSE']=read_resource(repo/'tools/adventure-compat/LICENSE')
version=tomllib.loads(entries['META-INF/neoforge.mods.toml'].decode('utf-8'))['mods'][0]['version']
artifact=repo/'artifacts'/f'friends-dragon-control-{version}.jar'
with zipfile.ZipFile(artifact,'w',compression=zipfile.ZIP_DEFLATED) as z:
 for name in sorted(entries):
  info=zipfile.ZipInfo(name,(2020,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,entries[name])
print(json.dumps({'artifact':artifact.name,'sha256':hashlib.sha256(artifact.read_bytes()).hexdigest()}))
