# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.aq_catfish set value 1b
scoreboard players add #rec.aq_catfish rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"aq_catfish"}}}}}] run function reelrivals:catch/weigh {species:"aq_catfish",min:4,max:270}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"aq_catfish",disp:"Канальный сомик"}
scoreboard players set #last rr.t 0
