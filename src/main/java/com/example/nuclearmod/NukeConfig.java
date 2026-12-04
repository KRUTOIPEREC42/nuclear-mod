package com.example.nuclearmod;

import net.minecraftforge.common.ForgeConfigSpec;

public class NukeConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue RADIUS, BLOCKS_PER_TICK, FUSE_SECONDS, FALLOUT_MINUTES, DECAY_CHANCE;
    public static final ForgeConfigSpec.DoubleValue FALLOUT_DENSITY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        RADIUS = b.comment("Crater radius in blocks (bigger = more lag)").defineInRange("blastRadius", 36, 8, 80);
        BLOCKS_PER_TICK = b.comment("How many blocks are removed per tick (lower = slower shockwave, less lag)").defineInRange("blocksPerTick", 2500, 200, 20000);
        FUSE_SECONDS = b.comment("Seconds between ignition and detonation").defineInRange("fuseSeconds", 6, 1, 10);
        FALLOUT_MINUTES = b.comment("How long the radiation zone lasts, in minutes").defineInRange("radiationZoneMinutes", 10, 1, 120);
        FALLOUT_DENSITY = b.comment("How much of the area around the crater turns into radioactive soil (0..1)").defineInRange("falloutDensity", 0.5, 0.0, 1.0);
        DECAY_CHANCE = b.comment("Radioactive soil decays on a random tick with chance 1/N (default is about 20+ minutes)").defineInRange("soilDecayChance", 20, 1, 2000);
        SPEC = b.build();
    }
}
