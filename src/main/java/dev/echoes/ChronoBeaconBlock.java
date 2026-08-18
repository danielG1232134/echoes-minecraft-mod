package dev.echoes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

public final class ChronoBeaconBlock extends Block {
    public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 2);
    private static final int RADIUS = 8;
    private final Vector3f outlineColor;

    public ChronoBeaconBlock(Properties properties, int outlineRgb) {
        super(properties);
        this.outlineColor = new Vector3f(
            ((outlineRgb >> 16) & 255) / 255.0f,
            ((outlineRgb >> 8) & 255) / 255.0f,
            (outlineRgb & 255) / 255.0f);
        registerDefaultState(stateDefinition.any().setValue(MODE, 0));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            int mode = (state.getValue(MODE) + 1) % 3;
            level.setBlock(pos, state.setValue(MODE, mode), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, 1);
            String message = mode == 0 ? "message.echoes.beacon_slow"
                : mode == 1 ? "message.echoes.beacon_fast_2" : "message.echoes.beacon_fast_3";
            player.displayClientMessage(Component.translatable(message)
                .withStyle(mode == 0 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA), true);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f,
                mode == 0 ? 0.75f : mode == 1 ? 1.25f : 1.6f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos,
                           BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 1);
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int mode = state.getValue(MODE);
        boolean accelerated = mode >= 1;
        ChronoBeaconManager.update(level, pos, mode);
        AABB area = new AABB(pos).inflate(RADIUS, RADIUS, RADIUS);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area)) {
            double dx = living.getX() - (pos.getX() + 0.5);
            double dz = living.getZ() - (pos.getZ() + 0.5);
            if (dx * dx + dz * dz > RADIUS * RADIUS
                    || Math.abs(living.getY() - pos.getY()) > RADIUS) continue;
            if (accelerated) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 8, mode, true, false));
                living.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 8, mode, true, false));
            } else {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 3, true, false));
                living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 8, 2, true, false));
            }
        }
        if (accelerated) accelerateRandomTicks(level, pos, random, mode);
        drawBoundary(level, pos, mode);
        level.scheduleTick(pos, this, 5);
    }

    private static void accelerateRandomTicks(ServerLevel level, BlockPos origin,
                                              RandomSource random, int multiplier) {
        for (int i = 0; i < 24 * multiplier; i++) {
            BlockPos target = origin.offset(random.nextInt(17) - 8,
                random.nextInt(13) - 6, random.nextInt(17) - 8);
            BlockState targetState = level.getBlockState(target);
            if (targetState.isRandomlyTicking()) targetState.randomTick(level, target, random);
        }
    }

    private void drawBoundary(ServerLevel level, BlockPos origin, int mode) {
        DustParticleOptions particle = new DustParticleOptions(
            outlineColor, 0.75f);
        for (int i = 0; i < 128; i++) {
            double angle = Math.PI * 2.0 * i / 128.0;
            double x = origin.getX() + 0.5 + Math.cos(angle) * RADIUS;
            double z = origin.getZ() + 0.5 + Math.sin(angle) * RADIUS;
            level.sendParticles(particle, x, origin.getY() + 0.15, z, 1, 0, 0, 0, 0);
            level.sendParticles(particle, x, origin.getY() + 4.0, z, 1, 0, 0, 0, 0);
            level.sendParticles(particle, x, origin.getY() + 8.0, z, 1, 0, 0, 0, 0);
        }
        for (int i = 0; i <= 32; i++) {
            double y = origin.getY() + i * 0.25;
            level.sendParticles(particle, origin.getX() + 0.5 + RADIUS, y, origin.getZ() + 0.5, 1, 0, 0, 0, 0);
            level.sendParticles(particle, origin.getX() + 0.5 - RADIUS, y, origin.getZ() + 0.5, 1, 0, 0, 0, 0);
            level.sendParticles(particle, origin.getX() + 0.5, y, origin.getZ() + 0.5 + RADIUS, 1, 0, 0, 0, 0);
            level.sendParticles(particle, origin.getX() + 0.5, y, origin.getZ() + 0.5 - RADIUS, 1, 0, 0, 0, 0);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MODE);
    }
}
