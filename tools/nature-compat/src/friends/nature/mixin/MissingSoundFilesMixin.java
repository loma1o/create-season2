package friends.nature.mixin;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before sounds.json validation, use existing sound handles for absent files only. */
@Mixin(targets = "net.minecraft.client.sounds.SoundManager$Preparations", remap = false)
abstract class MissingSoundFilesMixin {
    @Shadow private Map<ResourceLocation, Resource> soundCache;

    @Inject(method = "listResources", at = @At("TAIL"), require = 1)
    private void friends$soundAliases(ResourceManager resources, CallbackInfo ci) {
        var sounds = new HashMap<>(soundCache);
        // Design n' Decor uses the same four break/place and six step/hit/fall
        // samples as the vanilla chain, but references an absent namespace.
        for (int i = 1; i <= 4; i++)
            friends$alias(sounds, "design_decor:sounds/large_chain/break" + i, "minecraft:sounds/block/chain/break" + i);
        for (int i = 1; i <= 6; i++)
            friends$alias(sounds, "design_decor:sounds/large_chain/place" + i, "minecraft:sounds/block/chain/step" + i);
        for (int i = 2; i <= 3; i++)
            friends$alias(sounds, "galosphere:sounds/block/pink_salt_pillar/emerge" + i,
                "galosphere:sounds/entity/pink_salt_pillar/emerge" + i);
        for (int i = 5; i <= 7; i++)
            friends$alias(sounds, "createbionics:sounds/matchbox_idle_" + i,
                "createbionics:sounds/matchbox_idle_" + (i - 4));
        soundCache = sounds;
    }

    private static void friends$alias(Map<ResourceLocation, Resource> sounds, String missing, String existing) {
        Resource replacement = sounds.get(ResourceLocation.parse(existing + ".ogg"));
        if (replacement != null) sounds.putIfAbsent(ResourceLocation.parse(missing + ".ogg"), replacement);
    }
}
