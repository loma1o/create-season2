# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.ha_squirrelfish set value 1b
scoreboard players add #rec.ha_squirrelfish rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"ha_squirrelfish"}}}}}] run function reelrivals:catch/weigh {species:"ha_squirrelfish",min:1,max:11}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"ha_squirrelfish",disp:"Рыба-белка"}
scoreboard players set #last rr.t 0
