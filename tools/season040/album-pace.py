from pathlib import Path
import random,bisect,itertools,json,statistics
r=Path(__file__).resolve().parents[2];w=Path(__file__).resolve().parent
p=json.loads((r/'tools/season040/album-balance-review.json').read_text());g=json.loads((r/'tools/season040/album-treasure-review.json').read_text())['groups'];rarities=['common','uncommon','rare','epic','legendary','mythical']
card_cums=[list(itertools.accumulate(row['card_weights'])) for row in p['pack_contents']]
mob_cum=list(itertools.accumulate(p['pack_weights'][k] for k in rarities));treasure_cums=[list(itertools.accumulate(group['weights'].get(k,0) for k in rarities)) for group in g]
scenarios=[('kills_only',100,[0,0,0]),('mixed_20',100,[12,6,2]),('mixed_50',100,[30,15,5]),('chests_only',0,[60,30,10])]
results={};trials=250
for scenario,kills_per_cycle,counts in scenarios:
 rng=random.Random(390);out=[]
 for trial in range(trials):
  best=[0]*150;rare_counts=[0]*5;points=0;kills=0;chests=0;packs=0;milestones={};thresholds=[400,500,600,700,800];threshold_index=0
  while 'points_800' not in milestones or 'all_base_categories' not in milestones:
   events=[-1]*kills_per_cycle+[group for group,count in enumerate(counts) for _ in range(count)];rng.shuffle(events)
   for event in events:
    if event==-1:
     kills+=1
     if rng.random()>=.1:continue
     cum=mob_cum
    else:
     chests+=1
     if rng.random()>=g[event]['chance']:continue
     cum=treasure_cums[event]
    pack_type=bisect.bisect_right(cum,rng.randrange(cum[-1]));cum=card_cums[pack_type];packs+=1
    for _ in range(5):
     rarity=bisect.bisect_right(cum,rng.randrange(cum[-1]))+1;slot=rng.randrange(150);old=best[slot]
     if rarity<=old:continue
     best[slot]=rarity;points+=rarity-old;cat=slot//30
     state=lambda:{'packs':packs,'eligible_kills':kills,'eligible_chests':chests}
     if old<3<=rarity:
      rare_counts[cat]+=1
      if rare_counts[cat]==30:
       milestones.setdefault('first_base_category',state())
       if min(rare_counts)==30:milestones.setdefault('all_base_categories',state())
     while threshold_index<len(thresholds) and points>=thresholds[threshold_index]:
      milestones['points_'+str(thresholds[threshold_index])]=state();threshold_index+=1
    if 'points_800' in milestones and 'all_base_categories' in milestones:break
  out.append(milestones)
 summary={}
 for key in out[0]:
  summary[key]={}
  for field in ['packs','eligible_kills','eligible_chests']:
   values=sorted(row[key][field] for row in out);summary[key][field]={'mean':statistics.mean(values),'median':statistics.median(values),'p10':values[int(.1*(trials-1))],'p90':values[int(.9*(trials-1))]}
 results[scenario]={'cycle':{'eligible_kills':kills_per_cycle,'expedition_chests':counts[0],'deep_chests':counts[1],'cataclysm_treasure_chests':counts[2]},'summary':summary}
 print(scenario,{key:{field:round(value['mean'],1) for field,value in summary[key].items()} for key in ['points_400','first_base_category','all_base_categories']})
report={'trials_per_scenario':trials,'seed':390,'model':'actual pack/card weights and probabilities;5 draws;150 numbers;best-rarity retention;health400..900;base rare+30','counts_are_events_not_hours':True,'eligible_chests_only':True,'excludes':['trading','crafting/repacking','opening/UI/travel time','real structure density and encounter rate'],'game_launched':False,'scenarios':results}
(w/'album-pace-review.json').write_bytes((json.dumps(report,indent=2)+'\n').encode())
