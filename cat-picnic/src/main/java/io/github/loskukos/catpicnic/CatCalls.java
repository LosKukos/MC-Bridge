package io.github.loskukos.catpicnic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.ChunkPos;

/** Bringing cats back to their owner. Unloaded cats need their chunk loaded for a moment. */
public final class CatCalls {
    private CatCalls() {}

    private record Pending(UUID cat, UUID player, ServerLevel level, ChunkPos chunk, boolean wasForced, int[] ticksLeft) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    static void remember(Cat cat) {
        if (!(cat.level() instanceof ServerLevel level) || !cat.isTame() || cat.getOwnerReference() == null || !cat.isAlive()) return;
        CatRegistry.get(level.getServer()).put(cat.getUUID(), new CatRegistry.Known(cat.getOwnerReference().getUUID(),
                cat.getName().getString(), GlobalPos.of(level.dimension(), cat.blockPosition()), cat.getData(CatData.MEMORY)));
    }

    static List<CatRegistry.Known> known(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (e instanceof Cat cat) remember(cat);
            }
        }
        return CatRegistry.get(server).cats.values().stream()
                .filter(c -> c.owner().equals(player.getUUID()))
                .sorted(Comparator.comparing(CatRegistry.Known::name))
                .toList();
    }

    static int call(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        known(player);
        int count = 0;
        for (Map.Entry<UUID, CatRegistry.Known> entry : CatRegistry.get(server).cats.entrySet()) {
            if (!entry.getValue().owner().equals(player.getUUID())) continue;
            count++;
            Cat cat = find(server, entry.getKey());
            if (cat != null) {
                bring(cat, player);
                continue;
            }
            ServerLevel level = server.getLevel(entry.getValue().pos().dimension());
            if (level == null) continue;
            ChunkPos chunk = ChunkPos.containing(entry.getValue().pos().pos());
            boolean forced = level.getForceLoadedChunks().contains(chunk.pack());
            level.setChunkForced(chunk.x(), chunk.z(), true);
            PENDING.add(new Pending(entry.getKey(), player.getUUID(), level, chunk, forced, new int[] {100}));
        }
        return count;
    }

    static void tick(MinecraftServer server) {
        PENDING.removeIf(p -> {
            Cat cat = find(server, p.cat());
            ServerPlayer player = server.getPlayerList().getPlayer(p.player());
            boolean done = player == null || --p.ticksLeft()[0] <= 0;
            if (cat != null && player != null) {
                bring(cat, player);
                done = true;
            }
            if (done && !p.wasForced()) p.level().setChunkForced(p.chunk().x(), p.chunk().z(), false);
            return done;
        });
    }

    private static Cat find(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof Cat cat && cat.isAlive()) return cat;
        }
        return null;
    }

    private static void bring(Cat cat, ServerPlayer player) {
        cat.setOrderedToSit(false);
        cat.setInSittingPose(false);
        cat.setLying(false);
        cat.stopRiding();
        cat.getNavigation().stop();
        double dx = player.getRandom().nextDouble() - 0.5;
        double dz = player.getRandom().nextDouble() - 0.5;
        cat.teleportTo(player.level(), player.getX() + dx, player.getY(), player.getZ() + dz, Set.of(), cat.getYRot(), 0, false);
        remember(cat);
    }
}
