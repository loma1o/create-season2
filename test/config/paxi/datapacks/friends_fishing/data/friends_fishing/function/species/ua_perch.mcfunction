# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.ua_perch set value 1b
scoreboard players add #rec.ua_perch rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"ua_perch"}}}}}] run function reelrivals:catch/weigh {species:"ua_perch",min:2,max:20}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"ua_perch",disp:"Окунь"}
scoreboard players set #last rr.t 0
