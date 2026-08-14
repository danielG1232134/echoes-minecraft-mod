package dev.echoes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TimeMemory {
    private static final int MAX_TICKS = 8 * 20;
    private static final int SAMPLE_EVERY = 4;
    private static final Map<UUID, Memory> MEMORIES = new HashMap<>();

    private TimeMemory() {}

    public static boolean has(ServerPlayer player) {
        return MEMORIES.containsKey(player.getUUID());
    }

    public static void begin(ServerPlayer player) {
        Snapshot start = Snapshot.capture(player);
        MEMORIES.put(player.getUUID(), new Memory(start, new ArrayList<>(List.of(start.position())), 0));
        player.displayClientMessage(Component.translatable("message.echoes.recording")
            .withStyle(ChatFormatting.AQUA), true);
        player.serverLevel().sendParticles(ParticleTypes.ENCHANT,
            player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.45, 0.7, 0.45, 0.25);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS, 0.8f, 1.55f);
    }

    public static boolean rewind(ServerPlayer player) {
        Memory memory = MEMORIES.remove(player.getUUID());
        if (memory == null) return false;
        Snapshot snapshot = memory.start();
        if (player.level().dimension() != snapshot.dimension()) {
            player.displayClientMessage(Component.translatable("message.echoes.dimension")
                .withStyle(ChatFormatting.RED), true);
            return false;
        }

        ServerLevel level = player.serverLevel();
        for (Vec3 point : memory.trail()) {
            level.sendParticles(ParticleTypes.PORTAL, point.x, point.y + 0.9, point.z,
                3, 0.15, 0.35, 0.15, 0.05);
            level.sendParticles(ParticleTypes.END_ROD, point.x, point.y + 0.2, point.z,
                1, 0.02, 0.02, 0.02, 0.0);
        }

        player.teleportTo(snapshot.position().x, snapshot.position().y, snapshot.position().z);
        player.setYRot(snapshot.yaw());
        player.setXRot(snapshot.pitch());
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth(Math.min(snapshot.health(), player.getMaxHealth()));
        player.getFoodData().setFoodLevel(snapshot.food());
        player.getFoodData().setSaturation(snapshot.saturation());
        player.setRemainingFireTicks(snapshot.fireTicks());
        player.setAirSupply(snapshot.air());
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1, player.getZ(),
            1, 0, 0, 0, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
            SoundSource.PLAYERS, 0.85f, 1.8f);
        player.displayClientMessage(Component.translatable("message.echoes.rewound")
            .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Memory memory = MEMORIES.get(player.getUUID());
            if (memory == null) continue;
            int age = memory.age() + 1;
            if (player.level().dimension() != memory.start().dimension() || age > MAX_TICKS) {
                MEMORIES.remove(player.getUUID());
                player.displayClientMessage(Component.translatable("message.echoes.faded")
                    .withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            if (age % SAMPLE_EVERY == 0) {
                memory.trail().add(player.position());
                if (age % 20 == 0) {
                    player.serverLevel().sendParticles(ParticleTypes.WITCH,
                        player.getX(), player.getY() + 0.15, player.getZ(), 2, 0.18, 0.02, 0.18, 0);
                }
            }
            MEMORIES.put(player.getUUID(), new Memory(memory.start(), memory.trail(), age));
        }
    }

    private record Memory(Snapshot start, List<Vec3> trail, int age) {}

    private record Snapshot(ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch,
                            float health, int food, float saturation, int fireTicks, int air) {
        static Snapshot capture(ServerPlayer player) {
            return new Snapshot(player.level().dimension(), player.position(),
                player.getYRot(), player.getXRot(), player.getHealth(),
                player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel(),
                player.getRemainingFireTicks(), player.getAirSupply());
        }
    }
}
