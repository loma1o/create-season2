"""Offline pin/config/data verification. Does not launch Minecraft."""
from pathlib import Path
import argparse,hashlib,json,re,tomllib,zipfile
p=argparse.ArgumentParser();p.add_argument('--jars',required=True,type=Path);a=p.parse_args()
root=Path(__file__).resolve().parents[2];test=root/'test';tool=Path(__file__).parent
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
classes=0
pins=json.loads((tool/'locked.json').read_text())
for row in pins:
 jar=a.jars/row['filename']
 if not jar.exists() and row['slug']=='botania-revived':jar=a.jars.parent/'botany489/botania.jar'
 assert sha(jar)==row['sha256'],row['slug']
 meta=tomllib.loads((test/'mods'/(row['slug']+'.pw.toml')).read_text())
 assert meta['filename']==row['filename'] and meta['side']=='both'
 assert meta['download']=={'url':row['url'],'hash-format':'sha256','hash':row['sha256']}
 with zipfile.ZipFile(jar) as z:
  assert z.testzip() is None
  for name in z.namelist():
   if name.endswith('.class'):assert int.from_bytes(z.read(name)[6:8],'big')<=65;classes+=1
mod=tomllib.loads((test/'mods/friends-nature-compat.pw.toml').read_text())
assert mod['side']=='both' and mod['download']['hash']==sha(root/'artifacts'/mod['filename'])
config=tomllib.loads((test/'config/botania-common.toml').read_text())
assert config['modules']['exploration'] and not config['modules']['creative'] and not config['modules']['asg'] and not config['modules']['skybox']
assert not config['integrations']['thaumaturge']['node_boost']['enabled'] and not config['enderPickpocket']
assert config['manaEnchanter'] and config['relics']
for group in ['storage','backpacks']:
 for tier,slots in zip(['manasteel','elementium','terrasteel','gaia','alfsteel'],[108,117,126,144,162]):
  assert config['integrations']['sophisticated'][group][tier]['inventory_slots']==slots
  assert config['integrations']['sophisticated'][group][tier]['upgrade_slots']==5
finty=tomllib.loads((test/'config/fintastic.toml').read_text())['Configs for Fintastic']
for key in ['Replace Vanilla Cod?','Replace Vanilla Salmon?','Allow Fintastic Cod?','Allow Fintastic Salmon?']:assert finty[key] is False
pack=test/'config/paxi/datapacks/friends_nature';small=json.loads((pack/'data/hybrid_aquatic/tags/item/small_fish.json').read_text())
assert small['replace'] and len(small['values'])==33 and all(v.startswith('hybrid_aquatic:') for v in small['values'])
assert json.loads((pack/'data/hybrid_aquatic/loot_modifiers/fishing_treasure.json').read_text())['conditions']==[{'condition':'minecraft:random_chance','chance':0.0}]
catalog=json.loads((tool/'fish-catalog.json').read_text(encoding='utf-8'));assert len(catalog)==51 and len({row['species'] for row in catalog})==51
functions=test/'config/paxi/datapacks/friends_fishing/data/friends_fishing/function';dispatch=(functions/'upgrade_aquatic.mcfunction').read_text()
for row in catalog:
 file=functions/'species'/(row['species']+'.mcfunction');text=file.read_text(encoding='utf-8')
 assert row['species'] in text and row['name'] in text and text.count('function reelrivals:catch/weigh ')==1 and text.count('function reelrivals:catch/score ')==1
 assert f'min:{row["min"]},max:{row["max"]}' in text and dispatch.count('function friends_fishing:species/'+row['species']+'\n')==1
 assert 0<row['min']<row['max']<=800
order=json.loads((test/'config/paxi/datapack_load_order.json').read_text())['loadOrder'];assert order.count('friends_nature')==1 and order[-1]=='friends_dragons_balance'
manifest=tomllib.loads((test/'pack.toml').read_text());index=tomllib.loads((test/'index.toml').read_text())['files'];assert manifest['name'].endswith(' Test') and re.fullmatch(r'\d+\.\d+\.\d+',manifest['version'])
assert manifest['index']['hash']==sha(test/'index.toml')
assert len({row['file'] for row in index})==len(index)
for row in index:assert sha(test/row['file'])==row['hash'],row['file']
paths={row['file'] for row in index}
for path in list(pack.rglob('*'))+list(functions.glob('species/ha_*.mcfunction')):
 if path.is_file():assert path.relative_to(test).as_posix() in paths
print(json.dumps({'officialPins':len(pins),'java21Classes':classes,'newSpecies':len(catalog),'packEntries':len(index),'gameStarted':False}))
