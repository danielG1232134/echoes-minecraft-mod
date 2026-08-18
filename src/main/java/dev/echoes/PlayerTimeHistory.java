package dev.echoes;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class PlayerTimeHistory {
    private static final int HISTORY_TICKS = 5 * 20;
    private static final int MAX_HISTORY_TICKS = 12 * 20;
    private static final Map<UUID, Deque<Snapshot>> HISTORY = new HashMap<>();

    private PlayerTimeHistory() {}

    public static void tick(MinecraftServer server) {
        long tick = server.getTickCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Deque<Snapshot> snapshots = HISTORY.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
            snapshots.addLast(Snapshot.capture(player, tick));
            while (snapshots.size() > MAX_HISTORY_TICKS) snapshots.removeFirst();
        }
    }

    public static boolean rewindFiveSeconds(ServerPlayer player) {
        Deque<Snapshot> snapshots = HISTORY.get(player.getUUID());
        if (snapshots == null) {
            player.displayClientMessage(Component.translatable("message.echoes.hourglass_not_ready")
                .withStyle(ChatFormatting.RED), true);
            return false;
        }

        long targetTick = player.server.getTickCount() - HISTORY_TICKS;
        Snapshot snapshot = null;
        for (Snapshot candidate : snapshots) {
            if (candidate.serverTick() <= targetTick) snapshot = candidate;
            else break;
        }
        if (snapshot == null || snapshot.dimension() != player.level().dimension()) {
            player.displayClientMessage(Component.translatable("message.echoes.dimension")
                .withStyle(ChatFormatting.RED), true);
            return false;
        }

        player.teleportTo(snapshot.position().x, snapshot.position().y, snapshot.position().z);
        player.setYRot(snapshot.yaw());
        player.setXRot(snapshot.pitch());
        player.setDeltaMovement(snapshot.movement());
        player.setHealth(Math.min(snapshot.health(), player.getMaxHealth()));
        player.getFoodData().setFoodLevel(snapshot.food());
        player.getFoodData().setSaturation(snapshot.saturation());
        player.setRemainingFireTicks(snapshot.fireTicks());
        player.setAirSupply(snapshot.air());
        player.serverLevel().sendParticles(ParticleTypes.PORTAL,
            player.getX(), player.getY() + 1.0, player.getZ(), 48, 0.6, 0.9, 0.6, 0.15);
        player.level().playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
            SoundSource.PLAYERS, 0.8f, 1.65f);
        player.displayClientMessage(Component.translatable("message.echoes.hourglass_rewound")
            .withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    private record Snapshot(long serverTick, ResourceKey<Level> dimension, Vec3 position, Vec3 movement,
                            float yaw, float pitch, float health, int food,
                            float saturation, int fireTicks, int air) {
        static Snapshot capture(ServerPlayer player, long serverTick) {
            return new Snapshot(serverTick, player.level().dimension(), player.position(), player.getDeltaMovement(),
                player.getYRot(), player.getXRot(), player.getHealth(),
                player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel(),
                player.getRemainingFireTicks(), player.getAirSupply());
        }
    }
}
