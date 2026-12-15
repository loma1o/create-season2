# Retain the original reeling player and fish position supplied by the lava rod.
data modify storage reelrivals:cat fresh.nd_fortress_grouper set value 1b
scoreboard players add #rec.nd_fortress_grouper rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"nd_fortress_grouper"}}}}}] run function reelrivals:catch/weigh {species:"nd_fortress_grouper",min:25,max:440}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"nd_fortress_grouper",disp:"Крепостной групер"}
scoreboard players set #last rr.t 0
