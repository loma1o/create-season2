from pathlib import Path
import subprocess,sys,zipfile,hashlib,tempfile
root=Path(__file__).resolve().parent
work=Path(sys.argv[1]).resolve();work.mkdir(parents=True,exist_ok=True)
import re
atlas=[line.split('\t')[0] for line in (root/'resources/atlas.tsv').read_text(encoding='utf8').splitlines() if line.strip()]
profiles=re.findall(r'"([^"]+)"',(root/'src/friends/nature/Temperaments.java').read_text(encoding='utf8'))
if sorted(profiles)!=sorted(atlas) or len(set(profiles))!=len(profiles):
 raise ValueError(f'Check fish profiles for duplicates and missing species: {set(atlas)^set(profiles)}')
cp=Path(sys.argv[2]).read_text()
version=re.search(r'^version="([^"]+)"', (root/'resources/META-INF/neoforge.mods.toml').read_text(encoding='utf8'),re.M).group(1)
out=root.parents[1]/f'artifacts/friends-nature-compat-{version}.jar'
# Removed event subscribers (e.g. AtlasScreen$Entry) must not survive a reused build folder.
with tempfile.TemporaryDirectory(dir=work) as fresh:
 classes=Path(fresh)/'classes';classes.mkdir()
 args=Path(fresh)/'compile.args'
 args.write_text('-encoding UTF-8 -proc:none -cp "'+cp+'" -d "'+classes.as_posix()+'" '+' '.join('"'+p.as_posix()+'"' for p in sorted(root.glob('src/**/*.java'))))
 subprocess.run(['D:/tool/prism/java/java-runtime-delta/bin/javac.exe','@'+str(args)],check=True)
 with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
  for base in [classes,root/'resources']:
   for p in sorted(base.rglob('*')):
    if p.is_file():
     info=zipfile.ZipInfo(p.relative_to(base).as_posix(),(2026,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,p.read_bytes())
print(out.name,hashlib.sha256(out.read_bytes()).hexdigest())
