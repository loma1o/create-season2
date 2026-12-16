# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.cc_cavefish set value 1b
scoreboard players add #rec.cc_cavefish rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"cc_cavefish"}}}}}] run function reelrivals:catch/weigh {species:"cc_cavefish",min:1,max:12}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"cc_cavefish",disp:"Пещерная рыба"}
scoreboard players set #last rr.t 0
