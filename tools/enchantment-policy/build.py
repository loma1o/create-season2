from pathlib import Path
import argparse,subprocess,zipfile,hashlib,json
here=Path(__file__).resolve().parent;repo=here.parents[1]
p=argparse.ArgumentParser();p.add_argument('classpath',type=Path);p.add_argument('work',type=Path);a=p.parse_args();a.work.mkdir(parents=True,exist_ok=True)
classes=a.work/'classes';classes.mkdir(exist_ok=True)
cp=a.classpath.read_text().strip().replace('\\','/');sources=list((here/'src').rglob('*.java'))
arg=a.work/'compile.args';arg.write_bytes(('-proc:none --release 21 -encoding UTF-8 -cp "'+cp+'" -d "'+classes.resolve().as_posix()+'" '+' '.join('"'+s.as_posix()+'"' for s in sources)).encode())
subprocess.run(['D:/tool/prism/java/java-runtime-delta/bin/javac.exe','@'+str(arg)],check=True)
entries={f.relative_to(classes).as_posix():f.read_bytes() for f in classes.rglob('*.class')}
entries['META-INF/coremods.json']=b'{"friends_enchantment_rules":"META-INF/friends-enchantment-rules.js"}\n'
entries['META-INF/friends-enchantment-rules.js']=(here/'coremod.js').read_bytes()
entries['META-INF/neoforge.mods.toml']=(here/'neoforge.mods.toml').read_bytes()
entries['LICENSE']=(repo/'tools/adventure-compat/LICENSE').read_bytes()
artifact=repo/'artifacts/friends-enchantment-rules-1.0.0.jar'
with zipfile.ZipFile(artifact,'w',compression=zipfile.ZIP_DEFLATED) as z:
 for name in sorted(entries):
  info=zipfile.ZipInfo(name,(2020,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,entries[name])
print(json.dumps({'artifact':artifact.name,'sha256':hashlib.sha256(artifact.read_bytes()).hexdigest()}))
