# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.ha_sheepshead_wrasse set value 1b
scoreboard players add #rec.ha_sheepshead_wrasse rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"ha_sheepshead_wrasse"}}}}}] run function reelrivals:catch/weigh {species:"ha_sheepshead_wrasse",min:15,max:240}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"ha_sheepshead_wrasse",disp:"Губан"}
scoreboard players set #last rr.t 0
