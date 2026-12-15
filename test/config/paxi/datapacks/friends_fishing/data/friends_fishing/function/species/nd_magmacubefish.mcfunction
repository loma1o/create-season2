# Retain the original reeling player and fish position supplied by the lava rod.
data modify storage reelrivals:cat fresh.nd_magmacubefish set value 1b
scoreboard players add #rec.nd_magmacubefish rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"nd_magmacubefish"}}}}}] run function reelrivals:catch/weigh {species:"nd_magmacubefish",min:3,max:98}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"nd_magmacubefish",disp:"Магмокуб"}
scoreboard players set #last rr.t 0
