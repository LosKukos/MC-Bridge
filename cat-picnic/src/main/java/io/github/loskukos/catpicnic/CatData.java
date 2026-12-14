package io.github.loskukos.catpicnic;

import java.util.Optional;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Everything the mod remembers on a cat. */
public final class CatData {
    private CatData() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CatPicnic.ID);

    /** Item ids of what the cat is wearing, empty when nothing. Synced to clients for rendering. */
    public record Accessories(String bow, String hat) {
        public static final Accessories NONE = new Accessories("", "");
        static final Codec<Accessories> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("bow", "").forGetter(Accessories::bow),
                Codec.STRING.optionalFieldOf("hat", "").forGetter(Accessories::hat)).apply(i, Accessories::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Accessories> STREAM = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Accessories::bow, ByteBufCodecs.STRING_UTF8, Accessories::hat, Accessories::new);
    }

    public record Memory(Optional<GlobalPos> bed, Optional<GlobalPos> slept, int pets, int meals, int gifts, long fedAt, long giftAt) {
        public static final Memory NONE = new Memory(Optional.empty(), Optional.empty(), 0, 0, 0, -100000L, -100000L);
        static final Codec<Memory> CODEC = RecordCodecBuilder.create(i -> i.group(
                GlobalPos.CODEC.optionalFieldOf("bed").forGetter(Memory::bed),
                GlobalPos.CODEC.optionalFieldOf("slept").forGetter(Memory::slept),
                Codec.INT.optionalFieldOf("pets", 0).forGetter(Memory::pets),
                Codec.INT.optionalFieldOf("meals", 0).forGetter(Memory::meals),
                Codec.INT.optionalFieldOf("gifts", 0).forGetter(Memory::gifts),
                Codec.LONG.optionalFieldOf("fed_at", -100000L).forGetter(Memory::fedAt),
                Codec.LONG.optionalFieldOf("gift_at", -100000L).forGetter(Memory::giftAt)).apply(i, Memory::new));

        Memory withBed(Optional<GlobalPos> v) { return new Memory(v, slept, pets, meals, gifts, fedAt, giftAt); }
        Memory withSlept(GlobalPos v) { return new Memory(bed, Optional.of(v), pets, meals, gifts, fedAt, giftAt); }
        Memory petted() { return new Memory(bed, slept, pets + 1, meals, gifts, fedAt, giftAt); }
        Memory fed(long now) { return new Memory(bed, slept, pets, meals + 1, gifts, now, giftAt); }
        Memory gifted(long now) { return new Memory(bed, slept, pets, meals, gifts + 1, fedAt, now); }
    }

    public static final Supplier<AttachmentType<Accessories>> ACCESSORIES = ATTACHMENTS.register("accessories",
            () -> AttachmentType.builder(() -> Accessories.NONE).serialize(Accessories.CODEC.fieldOf("value")).sync(Accessories.STREAM).build());

    public static final Supplier<AttachmentType<Memory>> MEMORY = ATTACHMENTS.register("memory",
            () -> AttachmentType.builder(() -> Memory.NONE).serialize(Memory.CODEC.fieldOf("value")).build());
}
