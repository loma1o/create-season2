# Choose the same generation of lure as the off-hand stack, including pre-0.7.8 saves.
scoreboard players set #conv rr.t 0
$execute if items entity @s weapon.offhand friends_nature_compat:fishing_lure run clear @s friends_nature_compat:fishing_lure[minecraft:custom_data~{reelrivals:{lure:"$(species)"}}] 1
$execute if items entity @s weapon.offhand minecraft:slime_ball run clear @s minecraft:slime_ball[minecraft:custom_data~{reelrivals:{lure:"$(species)"}}] 1
$title @s actionbar {"translate":"friends.lure.used","with":["$(disp)"],"color":"green"}
playsound minecraft:entity.experience_orb.pickup master @s ~ ~ ~ 0.7 1.6
