package com.example.nuclearmod;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One detonation: shockwave crater (spread over many ticks), mushroom cloud, fallout and a radiation zone. */
public class Blast {
    final ServerLevel level;
    final BlockPos c;
    final int R;
    final long[] order;
    final RandomSource rnd;
    final int zoneTicks;
    final int falloutTotal;
    int idx = 0, age = 0, falloutDone = 0;
    boolean craterDone = false;

    Blast(ServerLevel level, BlockPos c) {
        this.level = level;
        this.c = c;
        this.R = NukeConfig.RADIUS.get();
        this.rnd = level.getRandom();
        this.zoneTicks = NukeConfig.FALLOUT_MINUTES.get() * 1200;
        this.falloutTotal = (int) (11.8 * R * R * NukeConfig.FALLOUT_DENSITY.get());
        this.order = buildOrder();
        initialBlast();
    }

    /** All offsets of a slightly flattened sphere, sorted from the centre outwards. */
    private long[] buildOrder() {
        int ys = (int) Math.ceil(R / 1.4);
        long r2 = (long) R * R;
        int n = 0;
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -ys; y <= ys; y++) {
            double e = x * x + z * z + (y * 1.4) * (y * 1.4);
            if (e <= r2) n++;
        }
        long[] arr = new long[n];
        int i = 0;
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -ys; y <= ys; y++) {
            double e = x * x + z * z + (y * 1.4) * (y * 1.4);
            if (e > r2) continue;
            long packed = (x + 128) | ((long) (y + 128) << 8) | ((long) (z + 128) << 16);
            arr[i++] = ((long) (e * 16) << 32) | packed;
        }
        Arrays.sort(arr);
        return arr;
    }

    private void initialBlast() {
        Vec3 cv = Vec3.atCenterOf(c);
        double reach = R * 2.0;
        level.playSound(null, c, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 40.0F, 0.4F);
        level.playSound(null, c, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 60.0F, 0.5F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c).inflate(reach))) {
            double d = e.position().distanceTo(cv);
            if (d > reach) continue;
            double f = 1 - d / reach;
            e.hurt(level.damageSources().explosion(null, null), (float) (300 * f * f));
            if (d < R * 1.5) e.setSecondsOnFire(15);
            Vec3 dir = e.position().subtract(cv).normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(dir.scale(3 * f).add(0, 1.2 * f, 0)));
            e.hurtMarked = true;
            e.addEffect(new MobEffectInstance(ModEffects.RADIATION.get(), 1200, d < R ? 2 : 1));
        }
    }

    boolean tick() {
        age++;
        mushroom();
        if (!craterDone) {
            int budget = NukeConfig.BLOCKS_PER_TICK.get(), iter = 0, cap = budget * 3;
            while (idx < order.length && budget > 0 && iter < cap) {
                iter++;
                long k = order[idx++];
                double e = (k >>> 32) / 16.0;
                int x = (int) (k & 255) - 128, y = (int) ((k >> 8) & 255) - 128, z = (int) ((k >> 16) & 255) - 128;
                BlockPos p = c.offset(x, y, z);
                if (!level.hasChunkAt(p)) continue;
                BlockState s = level.getBlockState(p);
                if (s.isAir() || s.getDestroySpeed(level, p) < 0) continue;
                if (Math.sqrt(e) / R > 0.82 && rnd.nextFloat() < 0.35F) {
                    if (s.isSolidRender(level, p) && rnd.nextFloat() < 0.3F)
                        level.setBlock(p, Blocks.BLACKSTONE.defaultBlockState(), 2 | 16);
                    continue;
                }
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                budget--;
            }
            if (idx >= order.length) craterDone = true;
        } else if (falloutDone < falloutTotal) {
            int n = Math.min(NukeConfig.BLOCKS_PER_TICK.get() / 8 + 50, falloutTotal - falloutDone);
            for (int i = 0; i < n; i++) placeFallout();
            falloutDone += n;
        }
        if (age % 20 == 0) irradiate();
        return age >= zoneTicks && craterDone && falloutDone >= falloutTotal;
    }

    private void placeFallout() {
        double a = rnd.nextDouble() * Math.PI * 2, r = R * (0.5 + 1.5 * rnd.nextDouble());
        int x = c.getX() + (int) (Math.cos(a) * r), z = c.getZ() + (int) (Math.sin(a) * r);
        if (!level.hasChunkAt(new BlockPos(x, c.getY(), z))) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        BlockPos p = new BlockPos(x, y, z);
        BlockState s = level.getBlockState(p);
        if (s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)) {
            level.setBlock(p, ModBlocks.RADIOACTIVE_SOIL.get().defaultBlockState(), 2 | 16);
            BlockPos up = p.above();
            BlockState us = level.getBlockState(up);
            if (!us.isAir() && us.getCollisionShape(level, up).isEmpty() && us.getFluidState().isEmpty())
                level.setBlock(up, Blocks.AIR.defaultBlockState(), 2 | 16);
            if (rnd.nextInt(14) == 0 && level.getBlockState(up).isAir())
                level.setBlock(up, Blocks.FIRE.defaultBlockState(), 3);
        }
    }

    double intensity(Vec3 p) {
        if (age >= zoneTicks) return 0;
        double dx = p.x - c.getX(), dz = p.z - c.getZ();
        double d = Math.sqrt(dx * dx + dz * dz), zone = R * 2.2;
        if (d > zone) return 0;
        int surf = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(p.x), (int) Math.floor(p.z));
        if (p.y < surf - 6) return 0; // deep underground (a bunker) is safe
        return 10 * (1 - d / zone) * (1 - (double) age / zoneTicks);
    }

    private void irradiate() {
        for (ServerPlayer p : level.players()) {
            double i = intensity(p.position());
            if (i < 0.3) continue;
            int amp = i > 6 ? 2 : i > 3 ? 1 : 0;
            p.addEffect(new MobEffectInstance(ModEffects.RADIATION.get(), 100, amp, false, true, true));
        }
    }

    private void fx(ParticleOptions o, double x, double y, double z, int n, double dx, double dy, double dz, double sp) {
        for (ServerPlayer pl : level.players()) level.sendParticles(pl, o, true, x, y, z, n, dx, dy, dz, sp);
    }

    private void mushroom() {
        if (age > 260) return;
        double cx = c.getX() + 0.5, cy = c.getY() + 1, cz = c.getZ() + 0.5;
        double topY = Math.min(age * 0.9, R * 1.5), sr = Math.max(2, R * 0.09);
        if (age == 1) {
            fx(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 6, R * 0.15, 2, R * 0.15, 0);
            fx(ParticleTypes.FLASH, cx, cy + 5, cz, 3, 1, 1, 1, 0);
        }
        if (age <= 50) fx(ParticleTypes.FLAME, cx, cy + 2, cz, 40, R * 0.25, 2, R * 0.25, 0.15);
        for (int i = 0; i < 10; i++) {
            double y = cy + rnd.nextDouble() * topY, a = rnd.nextDouble() * 6.283, r = rnd.nextDouble() * sr;
            fx(ParticleTypes.LARGE_SMOKE, cx + Math.cos(a) * r, y, cz + Math.sin(a) * r, 1, 0.3, 0.3, 0.3, 0.02);
            if (i % 3 == 0) fx(ParticleTypes.FLAME, cx + Math.cos(a) * r, y, cz + Math.sin(a) * r, 1, 0.2, 0.2, 0.2, 0.02);
        }
        if (age > 20) {
            double capR = R * 0.5 * Math.min(1.0, age / 120.0);
            for (int i = 0; i < 24; i++) {
                double a = rnd.nextDouble() * 6.283, rr = capR * (0.6 + 0.4 * rnd.nextDouble());
                double yy = cy + topY + (rnd.nextDouble() - 0.5) * R * 0.2;
                fx(i % 4 == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                        cx + Math.cos(a) * rr, yy, cz + Math.sin(a) * rr, 1, 0.4, 0.4, 0.4, 0.02);
            }
        }
    }
}
