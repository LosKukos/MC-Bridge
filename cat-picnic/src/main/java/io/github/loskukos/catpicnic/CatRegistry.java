package io.github.loskukos.catpicnic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Where every tamed cat was last seen, so the bell and the diary also know about unloaded ones. */
public class CatRegistry extends SavedData {
    public record Known(UUID owner, String name, GlobalPos pos, CatData.Memory memory) {
        static final Codec<Known> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("owner").forGetter(Known::owner),
                Codec.STRING.fieldOf("name").forGetter(Known::name),
                GlobalPos.CODEC.fieldOf("pos").forGetter(Known::pos),
                CatData.Memory.CODEC.fieldOf("memory").forGetter(Known::memory)).apply(i, Known::new));
    }

    private static final Codec<CatRegistry> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Known.CODEC)
            .xmap(CatRegistry::new, r -> r.cats);
    private static final SavedDataType<CatRegistry> TYPE =
            new SavedDataType<>(Identifier.fromNamespaceAndPath(CatPicnic.ID, "cats"), CatRegistry::new, CODEC);

    final Map<UUID, Known> cats;

    private CatRegistry() {
        this.cats = new HashMap<>();
    }

    private CatRegistry(Map<UUID, Known> cats) {
        this.cats = new HashMap<>(cats);
    }

    static CatRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    void put(UUID cat, Known known) {
        if (!known.equals(this.cats.put(cat, known))) this.setDirty();
    }

    void remove(UUID cat) {
        if (this.cats.remove(cat) != null) this.setDirty();
    }
}
