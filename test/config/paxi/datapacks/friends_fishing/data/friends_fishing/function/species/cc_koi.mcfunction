# Retain the original reeling player and fish position supplied by Reel Rivals.
data modify storage reelrivals:cat fresh.cc_koi set value 1b
scoreboard players add #rec.cc_koi rr.rec 0
scoreboard players set #last rr.t 0
execute as @e[type=item,distance=..0.05,sort=nearest,limit=1,nbt={Item:{components:{"minecraft:custom_data":{reelrivals:{ua:1b,unweighed:1b,species:"cc_koi"}}}}}] run function reelrivals:catch/weigh {species:"cc_koi",min:3,max:80}
execute if score #last rr.t matches 1.. run function reelrivals:catch/score {species:"cc_koi",disp:"Карп кои"}
scoreboard players set #last rr.t 0
