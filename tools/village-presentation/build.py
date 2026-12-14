from pathlib import Path
import subprocess,sys,zipfile,hashlib
root=Path(__file__).resolve().parent
work=Path(sys.argv[1]).resolve();work.mkdir(parents=True,exist_ok=True)
cp=Path(sys.argv[2]).read_text().split('"')[1]
classes=work/'classes';classes.mkdir(exist_ok=True)
src=sorted(root.glob('src/**/*.java'))
args=work/'compile.args'
args.write_text('-proc:none -cp "'+cp+'" -d "'+classes.as_posix()+'" '+' '.join('"'+p.as_posix()+'"' for p in src))
subprocess.run(['D:/tool/prism/java/java-runtime-delta/bin/javac.exe','@'+str(args)],check=True)
out=root.parents[1]/'artifacts/friends-village-presentation-1.0.1.jar'
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
 for base in [classes,root/'resources']:
  for p in sorted(base.rglob('*')):
   if p.is_file():
    info=zipfile.ZipInfo(p.relative_to(base).as_posix(),(2026,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED
    z.writestr(info,p.read_bytes())
print(out.name,hashlib.sha256(out.read_bytes()).hexdigest())
