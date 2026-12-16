# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.aq_pollock set value 1b
scoreboard players add #rec.aq_pollock rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"aq_pollock"}}}}}] run function reelrivals:catch/weigh {species:"aq_pollock",min:3,max:125}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"aq_pollock",disp:"Сайда"}
scoreboard players set #last rr.t 0
