"""Generate and validate the Test fuel overlays without changing native fluid IDs."""
from pathlib import Path
import json
import sys

DATA=Path(__file__).resolve().parents[2]/'test/config/paxi/datapacks/friends_nature/data'
CE='create_engines'
CDG='createdieselgenerators'
AE='aeroengineering:aviation_kerosene'
PC='petrochem'
CA='createaddition'
CF='friends_nature_compat'
output={}

def put(key, value):
    assert key+'.json' not in output
    output[key+'.json']=value

def tag(key, values, flows=True):
    ns, name=key.split(':')
    both=[]
    for fluid in values:
        both.append(fluid)
        if flows and not fluid.startswith('#'):
            owner, name_id=fluid.split(':')
            both.append({'id':owner+':flowing_'+name_id,'required':False})
    put(ns+'/tags/fluid/'+name,{'replace':False,'values':both})

def cdg(name, fluid, rpm, su, burn, pitch, burner, stock=False):
    base={'fluid':fluid,'sound_pitch':pitch,'burner_multiplier':burner}
    for model,r,s in zip(('normal','modular','huge'),rpm,su,strict=True):
        assert 0<r<=256 and 0<s<=16384 and 0<burn<=0.1
        base[model]={'speed':r,'strength':s,'burn_rate':burn}
    put((CDG if stock else CF)+'/'+CDG+'/fuel_type/'+name,base)

def thruster(name,fluid,thrust,consumption):
    assert .8<=thrust<=1.25 and .8<=consumption<=1.3
    put('createpropulsion/thruster_fuels/friends_'+name,
        {'fluid':fluid,'thrust_multiplier':thrust,'consumption_multiplier':consumption})

def northstar(name, fluids, rpm, use, rocket=0):
    entry={'fluids':fluids, 'combustion_engine_rpm':rpm, 'combustion_engine_use':use}
    if rocket: entry['gj_per_mb']=rocket
    put(CF+'/northstar/fuel_type/'+name,entry)

def fuel_recipe(name,kind,fluid,time,amount=1,hot=False):
    key,item=('tag',fluid[1:]) if fluid.startswith('#') else ('fluid',fluid)
    source={'type':'neoforge:'+('tag' if key=='tag' else 'single'),key:item,'amount':amount}
    recipe={'type':kind,'ingredients':[source],'results':[]}
    recipe['burn_time' if kind=='createaddition:liquid_burning' else 'processing_time']=time
    if hot: recipe['superheated']=True
    put(name,recipe)

# Diesel Generators looks up the first matching profile. Create Engines also tags
# biodiesel as diesel. Keep the global convention for pipes, but disambiguate here.
tag(CF+':mineral_diesel',[CDG+':diesel',CE+':diesel',PC+':diesel'])
tag(CF+':standard_kerosene',[CE+':kerosene',PC+':kerosene'])
tag(CF+':aviation',[AE])
tag(CF+':ethanol_fuels',['#c:ethanol',CA+':bioethanol'])
tag('c:kerosene',[AE])
tag('c:hydrogen',[PC+':hydrogen'])
tag('c:oxygen',[PC+':oxygen'])
tag('high_skies:hydrogen',['#c:hydrogen'])
cdg('diesel','#'+CF+':mineral_diesel',[96,96,224],[6144,8192,16384],.05,.9,.6,True)
cdg('ethanol','#'+CF+':ethanol_fuels',[96,96,192],[2048,3072,6144],.05,.7,.9,True)
cdg('kerosene','#'+CF+':standard_kerosene',[112,112,224],[4608,6272,11520],.05,1.05,.8)
cdg('aviation','#'+CF+':aviation',[128,128,256],[5120,7168,12800],.045,1.1,.9)
cdg('methanol','#c:methanol',[104,104,208],[2080,3120,6240],.065,.85,.7)
cdg('biofuel',['northstar:biofuel','northstar:flowing_biofuel'],[80,80,192],[3200,4480,8960],.055,.8,.55)

# CE reads its data map before falling back to common tags. No gas/liquid substitution.
put(CE+'/data_maps/fluid/fuel',{'replace':False,'values':{
    AE:{'energy_per_mb':40,'autoignition_temperature':2.2,'air_per_mb':1.55,
        'cold_sensitivity':.85,'preignition_temperature':3.6,'soot_factor':.55,'flammability':.5},
    CA+':bioethanol':{'energy_per_mb':27,'autoignition_temperature':3.4,'air_per_mb':1,
        'cold_sensitivity':1.8,'charge_cooling':.08,'soot_factor':0,'preignition_temperature':5,'flammability':1.5},
    'northstar:biofuel':{'energy_per_mb':31,'autoignition_temperature':1.65,'air_per_mb':1.6,
        'cold_sensitivity':1.1,'soot_factor':.9,'flammability':.5}
}})
# Northstar normalizes to still fluid. Its existing CDG entries are already valid.
northstar('diesel',[CE+':diesel',PC+':diesel'],32,.04)
northstar('gasoline',[CE+':gasoline',PC+':gasoline'],32,.04)
northstar('ethanol',[CE+':ethanol',CDG+':ethanol'],24,.06)
northstar('methanol',[CE+':methanol'],24,.075)
northstar('plant_oil',[CE+':plant_oil',CDG+':plant_oil',CA+':seed_oil'],16,.075)
northstar('kerosene',[CE+':kerosene',PC+':kerosene'],32,.045)
northstar('aviation',[AE],40,.045,1)
for ns in (CE,PC):
    thruster(ns,ns+':kerosene',1.05,.9)
    thruster(ns+'_diesel',ns+':diesel',1.1,.85)
    thruster(ns+'_gasoline',ns+':gasoline',1.2,.9)
thruster('aeroengineering',AE,1.1,.85)
thruster('ethanol',CE+':ethanol',.95,1)
thruster('plant_oil',CE+':plant_oil',.9,1.1)
thruster('methanol',CE+':methanol',1,1.15)
thruster('seed_oil',CA+':seed_oil',.9,1.1)
thruster('bioethanol',CA+':bioethanol',.95,1)
for ns in ('high_skies','northstar',PC):
    thruster(ns+'_hydrogen',ns+':hydrogen',1.10,1.15)

# Petrochem consumption is amount / duration per tick under load.
for key,fluid,time in [('alcohol','#'+CF+':ethanol_fuels',8),('methanol','#c:methanol',7)]:
    fuel_recipe(CF+'/recipe/gasoline_engine_fuel/'+key,PC+':gasoline_engine_fuel',fluid,time)
fuel_recipe(CF+'/recipe/diesel_engine_fuel/biofuel',PC+':diesel_engine_fuel','northstar:biofuel',4)
# Create Addition and Northstar both defined biofuel with very different heat levels.
# Keep the expensive original superheated route, Northstar's own 1600-tick route is unchanged.
burner=CA+':liquid_burning'
fuel_recipe(CA+'/recipe/liquid_burning/diesel',burner,'#'+CF+':mineral_diesel',24000,1000)
fuel_recipe(CA+'/recipe/liquid_burning/biofuel',burner,CA+':bioethanol',24000,1000,True)
for key,fluid,time in [('kerosene','#c:kerosene',20000),('methanol','#c:methanol',7000),
                       ('biogas','ratatouille:bio_gas',4800)]:
    fuel_recipe(CF+'/recipe/liquid_burning/'+key,burner,fluid,time,1000)

if __name__=='__main__':
    check='--check' in sys.argv
    for name,value in output.items():
        dest=DATA/name
        if check:
            assert json.loads(dest.read_text('utf8'))==value, name
        else:
            dest.parent.mkdir(parents=True,exist_ok=True)
            dest.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n','utf8',newline='\n')
    print(('Verified' if check else 'Generated'),len(output),'fluid resources')
