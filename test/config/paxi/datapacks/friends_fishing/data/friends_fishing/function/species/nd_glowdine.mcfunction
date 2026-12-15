# Retain the original reeling player and fish position supplied by the lava rod.
data modify storage reelrivals:cat fresh.nd_glowdine set value 1b
scoreboard players add #rec.nd_glowdine rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"nd_glowdine"}}}}}] run function reelrivals:catch/weigh {species:"nd_glowdine",min:1,max:12}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"nd_glowdine",disp:"Светосардина"}
scoreboard players set #last rr.t 0
