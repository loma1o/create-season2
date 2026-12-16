# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.cf_echo_eel set value 1b
scoreboard players add #rec.cf_echo_eel rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"cf_echo_eel"}}}}}] run function reelrivals:catch/weigh {species:"cf_echo_eel",min:10,max:240}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"cf_echo_eel",disp:"Эхо-угорь"}
scoreboard players set #last rr.t 0
