"""Build canonical portions from the installed pack's recipes. Run with MODS and vanilla EXTRA.jar.
The catalogue contains identifiers and serving ratios only. No recipe scans during a tick.
"""
from pathlib import Path
import collections
import json
import re
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[2]
DEST = ROOT/'tools/nature-compat/resources/friends_meals.tsv'
FOOD = set('''farmersdelight createfood culturaldelights brewinandchewin fruitsdelight
    aquaculturedelight create_winery ratatouille minecraft aquaculture create
    someassemblyrequired create_confectionery chefsdelight delightfulcreators
    farmersrespite hybrid_aquatic alexsmobs friendsandfoes ars_nouveau arsdelight
    mynethersdelight crabbersdelight supplementaries createaddition
    collectorsreap caverns_and_chasms environmental upgrade_aquatic quark
    neapolitan berry_good easymagic nethersdelight'''.split())
SKIP = {'minecraft:bowl','minecraft:glass_bottle','minecraft:stick','minecraft:bucket',
        'minecraft:water_bucket','minecraft:paper','minecraft:string','minecraft:air',
        'minecraft:gold_ingot','minecraft:gold_nugget','minecraft:kelp_block',
        'createfood:vinegar_bottle','createfood:vinegar_bucket'}
# Stop ingredient traversal at tools, dyes, filters, candles and building materials.
# A red wool filter made with beetroot dye is not a serving of vegetables.
NON_KITCHEN = {
    'minecraft': 'beetroot_soup mushroom_stew rabbit_stew suspicious_stew cookie pumpkin_pie cake bread baked_potato cooked_beef cooked_porkchop cooked_chicken cooked_mutton cooked_rabbit cooked_cod cooked_salmon golden_apple golden_carrot fermented_spider_eye dried_kelp',
    'create':'sweet_roll chocolate_glazed_berries honeyed_apple dough wheat_flour bar_of_chocolate builders_tea',
    'caverns_and_chasms':'cavefish bejeweled_apple golden_milk_bucket',
    'quark':'',
    'friendsandfoes':'',
    'ars_nouveau':'source_berry_pie source_berry_roll',
    'supplementaries':'sugar_cube pancake candy'
}
# Category bits are grain / fruit / veg / protein / sugar. Only actual ingredients count.
BASIC = {
  1:'wheat flour bread dough rice oats bun tortilla pasta noodle noodles cornmeal corn maize baguette rye toast cooked_rice wheat_flour raw_pasta bread_slice',
  2:'apple golden_apple enchanted_golden_apple melon_slice sweet_berries glow_berries chorus_fruit berries coconut mango cherry pineapple kiwi blueberry strawberry orange lemon dragon_fruit grape grapes pear fig peach raspberry plum lychee banana lime',
  4:'tomato tomatoes cucumber potato baked_potato poisonous_potato carrot golden_carrot beetroot onion cabbage cabbage_leaf mushroom red_mushroom brown_mushroom pumpkin pumpkin_slice lettuce eggplant asparagus garlic bamboo_shoot dried_kelp avocado sea_pickle',
  8:'egg milk milk_bucket milk_bottle cheese tofu yogurt beef chicken porkchop mutton rabbit cod salmon tropical_fish pufferfish fish bacon ham meat beef_patty minced_beef calamari crab shrimp cooked_cod cooked_salmon cooked_beef cooked_porkchop cooked_mutton cooked_chicken cooked_rabbit venison spider_eye rotten_flesh emu_egg fried_egg',
  16:'sugar honey_bottle honey honeycomb syrup brown_sugar maple_syrup molasses sugar_cane'
}
TAG_GROUPS = {1:'c:crops/wheat c:crops/rice c:flours/wheat c:foods/bread c:foods/dough c:foods/bread_slice',
              2:'c:foods/fruit c:foods/fruits c:foods/berry c:foods/berries c:fruits',
              4:'c:foods/vegetable c:foods/vegetables c:foods/leafy_green c:mushrooms',
              8:'c:foods/raw_fish c:foods/raw_meat c:foods/cooked_meat c:foods/cooked_fish c:foods/safe_raw_fish c:eggs c:cheeses c:drinks/milk',
              16:'c:sugars'}
# A recipe accepting a tag has one result for every substitution. Use one typical
# ingredient, never a sum of the entire tag or its most nutritious member.
PREFER = {
  'c:foods/bread':'minecraft:bread','c:foods/leafy_green':'farmersdelight:cabbage_leaf',
  'c:drinks/milk':'minecraft:milk_bucket','c:foods/raw_meat':'minecraft:beef',
  'c:foods/cooked_meat':'minecraft:cooked_beef','c:eggs':'minecraft:egg',
  'c:foods/raw_fish':'minecraft:cod','c:foods/safe_raw_fish':'minecraft:cod',
  'c:foods/cooked_fish':'minecraft:cooked_cod','c:foods/vegetable':'minecraft:carrot',
  'c:foods/fruit':'minecraft:apple','c:foods/berry':'minecraft:sweet_berries',
  'c:crops/tomato':'farmersdelight:tomato','c:crops/onion':'farmersdelight:onion',
  'c:crops/cabbage':'farmersdelight:cabbage','c:crops/beetroot':'minecraft:beetroot',
  'c:crops/carrot':'minecraft:carrot','c:crops/potato':'minecraft:potato',
  'c:crops/wheat':'minecraft:wheat','c:crops/rice':'farmersdelight:rice',
  'c:flours/wheat':'create:wheat_flour','c:foods/dough':'create:dough',
  'c:foods/raw_beef':'minecraft:beef','c:foods/cooked_beef':'minecraft:cooked_beef'
}
TYPE_ORDER = ['farmersdelight:cooking','minecraft:crafting_shaped','minecraft:crafting_shapeless',
              'brewinandchewin:fermenting','minecraft:smelting','minecraft:smoking',
              'minecraft:campfire_cooking','farmersdelight:cutting','create:mixing',
              'create:compacting','create:deploying','create:filling','create:cutting','create:pressing']
tags = collections.defaultdict(list)
recipes = {}
models = set()
def read(path, data):
    if '/tags/item/' in path:
        tag = path.split('/')[1]+':'+path.split('/tags/item/')[1][:-5]
        if data.get('replace'):tags[tag].clear()
        tags[tag].extend(v if isinstance(v,str) else v['id'] for v in data['values'])
    elif data.get('type') in TYPE_ORDER:
        recipes[path]=data

def families(tag,seen=()):
    if tag in seen:return set()
    values=set()
    for x in tags.get(tag,()):
        if x.startswith('#'):values.update(families(x[1:],seen+(tag,)))
        elif ':' in x:values.add(x)
    return values

def unpack(el):
    if isinstance(el,str):
        if el.startswith('#'):return unpack({'tag':el[1:]})
        return el if ':' in el else 'minecraft:'+el
    if isinstance(el,list):return next((v for a in el if (v:=unpack(a))),None)
    if not isinstance(el,dict):return None
    if 'fluid' in el or 'fluidTag' in el or 'amount' in el:
        name=el.get('fluid',el.get('fluidTag',el.get('tag','')))
        # Count nutrients from the liquid, not millibuckets as separate food items.
        if name.split(':')[-1] in ('milk','milk_bucket'):return 'minecraft:milk_bucket'
        if name.split(':')[-1] in ('honey','syrup','sugar'):return 'minecraft:sugar'
        return None
    if 'children' in el:return unpack(el['children'])
    if 'tag' in el:
        key=el['tag']
        if key in PREFER:return PREFER[key]
        options=[v for v in families(key) if v in models]
        return min(options,key=lambda k:(k.split(':')[0] not in ('minecraft','farmersdelight'),len(k),k),default=None)
    v=el.get('item') or el.get('id')
    return unpack(v) if v else None

def parse(recipe):
    if 'pattern' in recipe and 'key' in recipe:
        values=[recipe['key'][c] for row in recipe['pattern'] for c in row if c in recipe['key']]
    else:values=recipe.get('ingredients',[recipe.get('ingredient')])
    inputs=[]
    for part in values:
        ingredient=unpack(part)
        if ingredient and ingredient not in SKIP:
            count=part.get('count',1) if isinstance(part,dict) else 1
            if isinstance(count,int) and 1<=count<=16:inputs.extend([ingredient]*count)
    outputs=recipe.get('results',recipe.get('result'))
    if not isinstance(outputs,list):outputs=[outputs]
    if not inputs or not outputs:return
    result=outputs[0]
    if isinstance(result,dict):
        if 'amount' in result or 'fluid' in result or result.get('chance',1)<1:return
        if isinstance(result.get('item'),dict):result=result['item']
    out=unpack(result)
    if not out or out in inputs or out in SKIP or out not in models or out.split(':')[0] not in FOOD:return
    count=result.get('count',1) if isinstance(result,dict) else 1
    if isinstance(count,int) and 1<=count<=64 and len(inputs)<=16:
        return out, count, sorted(inputs)

def catalogue():
    base={}
    # Ars Delight registers its meat as raw_chimera/raw_wilden_meat. Some
    # dependents provide their own Diet tags instead of the c:foods families.
    for name in ('wilden_meat', 'chimera_meat'):
        for prefix in ('', 'grilled_'):
            for suffix in ('', '_slice'):
                food = 'arsdelight:' + prefix + name + suffix
                if food in models:base[food]=8
    for food,mask in {'arsdelight:wilden_sauce':8, 'arsdelight:arch_soup':4,
                      'ars_elemental:flashpine_pod':2}.items():
        if food in models:base[food]=mask
    for x in models:
        ns,name=x.split(':')
        if ns in FOOD:
            for bit,names in BASIC.items():
                if name in names.split():base[x]=bit
    for bit,keys in TAG_GROUPS.items():
        for key in keys.split():
            for x in families(key) & models:base.setdefault(x,bit)
    forms={}
    for path,recipe in sorted(recipes.items()):
        # Optional Fruits of Archwood recipes ship with their models even
        # when neither the pods nor the finished items are registered.
        if path.startswith('data/arsdelight/') and 'archwood_good:dawnberry_pod' not in models:
            if any(c.get('modid')=='archwood_good' for c in recipe.get('neoforge:conditions',[])):continue
        parsed=parse(recipe)
        if not parsed:continue
        output,count,inputs=parsed
        ns,name=output.split(':')
        if ns in NON_KITCHEN and name not in NON_KITCHEN[ns].split():continue
        if name.endswith(('_crate','_sack','_bag','_bundle','_bale','_on_a_stick')) or name in ('cloth_filter','keg','feeding_trough'):continue
        if output in base and output.split(':')[1] in BASIC[base[output]].split() and not output.startswith('minecraft:cooked_'):continue
        if any(':' not in v or v.endswith(('_crate','_bag','_sack','_bale','_punnet')) for v in inputs):continue
        if any(v.endswith('_block') and not v.startswith(('farmersdelight:', 'createfood:', 'culturaldelights:')) for v in inputs):continue
        # Packing pieces back into the original loaf, wheel or melon is not a new dish.
        if len(inputs)>1 and len(set(inputs))==1 and inputs[0].endswith(('_slice','_wedge','_slices')):continue
        rank=(path.split('/')[1]!=output.split(':')[0], TYPE_ORDER.index(recipe['type']),path)
        if output not in forms or rank<forms[output][0]:forms[output]=(rank,count,inputs)
    # Farmer's Delight feasts dispense four portions from the placed block.
    for dish,portion in [('wilden_salad','bowl_of_wilden_salad'),('wilden_salad','horn_roll'),
                         ('honey_glazed_chimera','bowl_of_honey_glazed_chimera')]:
        if 'arsdelight:'+portion in models:
            forms['arsdelight:'+portion]=(None,4,forms['arsdelight:'+dish][2])
    # Placed cakes are seven helpings. A slice and an actual bite use the same profile.
    forms['minecraft:cake']=(None,7,['minecraft:wheat']*3+['minecraft:sugar']*2+['minecraft:egg']+['minecraft:milk_bucket']*3)
    for food in ('farmersdelight:cake_slice','createfood:cake_slice'):
        if food in models:forms[food]=(None,1,['minecraft:cake'])
    def walk(k,seen=()):
        if k not in forms or k in seen or len(seen)>=12:return base.get(k,0)
        bits=0
        for v in forms[k][2]:bits|=walk(v,seen+(k,))
        return bits or base.get(k,0)
    rows=[]
    for food in sorted(set(forms)|set(base)):
        mask=walk(food)
        if not mask:continue
        _,count,parts=forms.get(food,(None,1,[]))
        parts=[x for x in parts if walk(x) and x!=food]
        name=food.split(':')[1]
        drink=bool(re.search('(?:^|_)(?:juice|soda|tea|wine|liqueur|cocktail|cider|coffee|punch|smoothie|mead|beer|ale|milkshake|milk|lemonade|drink|nectar|cocoa|latte)(?:_|$)',name))
        kind='sip' if drink else 'slice' if name in ('cake','cake_slice') else 'meal' if len(parts)>=2 or mask.bit_count()>1 else 'single'
        if food.startswith('arsdelight:') and name.endswith('_hornbeer'):kind='sip'
        if name in ('cookie','pumpkin_pie_slice') or (kind=='meal' and count>=2 and len(parts)<=count):kind='snack'
        if food in ('arsdelight:horn_roll','arsdelight:bowl_of_wilden_salad','arsdelight:bowl_of_honey_glazed_chimera'):kind='meal'
        if kind!='sip' and mask.bit_count()==1 and (name in BASIC[mask].split() or re.fullmatch('(?:raw|cooked|smoked|baked|fried|roasted)_[a-z]+',name)):kind='single'
        rows.append((food,mask,kind,count,*parts))
    return rows

if __name__=='__main__':
    for jar in [Path(sys.argv[2])]+sorted(Path(sys.argv[1]).glob('*.jar')):
        with zipfile.ZipFile(jar) as z:
            for path in z.namelist():
                if not path.endswith('.json'):continue
                if '/models/item/' in path and path.startswith('assets/'):
                    models.add(path.split('/')[1]+':'+path.split('/models/item/')[1][:-5])
                elif path.startswith('data/') and ('/tags/item/' in path or ('/recipe/' in path and path.split('/')[1] in FOOD)):
                    try:obj=json.loads(z.read(path).decode('utf-8-sig'))
                    except (UnicodeError,json.JSONDecodeError):continue
                    if isinstance(obj,dict):read(path,obj)
    for file in sorted((ROOT/'test/config/paxi/datapacks').glob('*/data/*/recipe/**/*.json')):
        read('data/'+file.as_posix().split('/data/')[-1],json.loads(file.read_text('utf8')))
    rows=catalogue()
    by_id={x[0]:x[1] for x in rows}
    for key,mask in [('minecraft:cake',25),('farmersdelight:hamburger',13),('farmersdelight:mixed_salad',4),
                     ('createfood:cheeseburger',9),('farmersdelight:apple_cider',18),('farmersdelight:hot_cocoa',24),
                     ('createfood:apple_cream_mini_waffle',27),('minecraft:cooked_beef',8),
                     ('arsdelight:wilden_stew',12),('arsdelight:grilled_chimera_skewer',12),
                     ('arsdelight:bowl_of_honey_glazed_chimera',27),('arsdelight:horn_roll',30)]:
        assert by_id[key]==mask,(key,by_id[key],mask)
    assert 'minecraft:red_wool' not in by_id
    for key,mask,kind,count,*_ in rows:
        if key.startswith('arsdelight:') and key.endswith('_hornbeer'):assert kind=='sip'
        if key in ('arsdelight:horn_roll','arsdelight:bowl_of_wilden_salad','arsdelight:bowl_of_honey_glazed_chimera'):
            assert kind=='meal' and count==4 and mask&8
    text=''.join('\t'.join(map(str,row))+'\n' for row in rows)
    print(len(rows),collections.Counter(x[2] for x in rows))
    if '--check' in sys.argv:assert DEST.read_text('utf8')==text
    else:DEST.write_text(text,'utf8',newline='\n')
