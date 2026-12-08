package friends.maritime;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class SnowAttachments {
    public static final DeferredRegister<AttachmentType<?>> TYPES=DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES,"friends_maritime_weather");
    public static final java.util.function.Supplier<AttachmentType<SnowLedger>> TYPE=TYPES.register("weather_snow",
        () -> AttachmentType.builder(SnowLedger::new).serialize(CompoundTag.CODEC.xmap(SnowLedger::read,SnowLedger::write)).build());
}
