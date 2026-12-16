# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.cf_opal_loach set value 1b
scoreboard players add #rec.cf_opal_loach rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"cf_opal_loach"}}}}}] run function reelrivals:catch/weigh {species:"cf_opal_loach",min:2,max:45}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"cf_opal_loach",disp:"Опаловый голец"}
scoreboard players set #last rr.t 0
