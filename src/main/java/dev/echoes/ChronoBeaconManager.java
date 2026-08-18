package dev.echoes;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

public final class ChronoBeaconManager {
    private static final int RADIUS_SQUARED = 8 * 8;
    private static final Map<ResourceKey<Level>, Map<Long, BeaconState>> ACTIVE = new HashMap<>();
    private static final Map<Entity, Double> PROJECTILE_TIME_SCALE = new WeakHashMap<>();

    private ChronoBeaconManager() {}

    public static void update(ServerLevel level, BlockPos pos, int mode) {
        ACTIVE.computeIfAbsent(level.dimension(), key -> new HashMap<>())
            .put(pos.asLong(), new BeaconState(pos.immutable(), mode,
                level.getServer().getTickCount() + 20));
    }

    public static boolean shouldSkipEntityTick(Entity entity) {
        if (entity instanceof Player || !(entity.level() instanceof ServerLevel level)) return false;
        if (entity instanceof Projectile) {
            updateProjectileSpeed(level, entity);
            return false;
        }
        int slowFields = countFields(level, entity.getX(), entity.getY(), entity.getZ(), 0);
        if (slowFields == 0) return false;
        int divisor = 1 << Math.min(slowFields, 4);
        return level.getServer().getTickCount() % divisor != 0;
    }

    private static void updateProjectileSpeed(ServerLevel level, Entity projectile) {
        int slowFields = countFields(level, projectile.getX(), projectile.getY(),
            projectile.getZ(), 0);
        double wantedScale = Math.pow(0.5, Math.min(slowFields, 4));
        double currentScale = PROJECTILE_TIME_SCALE.getOrDefault(projectile, 1.0);
        if (wantedScale != currentScale) {
            projectile.setDeltaMovement(projectile.getDeltaMovement().scale(wantedScale / currentScale));
            projectile.hasImpulse = true;
            if (wantedScale == 1.0) {
                PROJECTILE_TIME_SCALE.remove(projectile);
            } else {
                PROJECTILE_TIME_SCALE.put(projectile, wantedScale);
            }
        }
    }

    public static int getEntityTimeMultiplier(Entity entity) {
        if (entity instanceof Player || !(entity.level() instanceof ServerLevel level)) return 1;
        int multiplier = countFields(level, entity.getX(), entity.getY(), entity.getZ(), 1) * 2
            + countFields(level, entity.getX(), entity.getY(), entity.getZ(), 2) * 3;
        return Math.max(1, Math.min(multiplier, 12));
    }

    public static boolean shouldSkipBlockTick(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof ChronoBeaconBlock) return false;
        int slowFields = countFields(level, pos.getX() + 0.5, pos.getY() + 0.5,
            pos.getZ() + 0.5, 0);
        if (slowFields == 0) return false;
        int divisor = 1 << Math.min(slowFields, 4);
        return level.getServer().getTickCount() % divisor != 0;
    }

    private static boolean isInsideField(ServerLevel level, double x, double y, double z, int mode) {
        return countFields(level, x, y, z, mode) > 0;
    }

    private static int countFields(ServerLevel level, double x, double y, double z, int mode) {
        Map<Long, BeaconState> beacons = ACTIVE.get(level.dimension());
        if (beacons == null) return 0;
        long now = level.getServer().getTickCount();
        Iterator<BeaconState> iterator = beacons.values().iterator();
        int count = 0;
        while (iterator.hasNext()) {
            BeaconState beacon = iterator.next();
            if (beacon.expiresAt() < now) {
                iterator.remove();
            } else if (beacon.mode() == mode && insideCylinder(beacon.pos(), x, y, z)) {
                count++;
            }
        }
        return count;
    }

    private static boolean insideCylinder(BlockPos center, double x, double y, double z) {
        double dx = x - (center.getX() + 0.5);
        double dz = z - (center.getZ() + 0.5);
        return dx * dx + dz * dz <= RADIUS_SQUARED
            && Math.abs(y - (center.getY() + 0.5)) <= 8;
    }

    private record BeaconState(BlockPos pos, int mode, long expiresAt) {}
}
