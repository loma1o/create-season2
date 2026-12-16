# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.aq_red_grouper set value 1b
scoreboard players add #rec.aq_red_grouper rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"aq_red_grouper"}}}}}] run function reelrivals:catch/weigh {species:"aq_red_grouper",min:5,max:160}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"aq_red_grouper",disp:"Красный групер"}
scoreboard players set #last rr.t 0
