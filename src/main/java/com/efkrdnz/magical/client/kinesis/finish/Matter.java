package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.client.hud.MagicalClientConfig;
import com.efkrdnz.magical.magic.kinesis.finish.DeathMatter;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a creature is made of, as blocks and particles; with gore off everything is made of dust.
 *
 * @param core   what is seen inside it, null for nothing
 * @param crumbs what flies off it, null for none
 * @param dust   the colour of its spray
 * @param extra  something of its own, null for none
 */
record Matter(BlockState core, BlockState crumbs, int dust, ParticleOptions extra, boolean isWet, boolean hasSpine) {
    private static final Matter PUFFS = new Matter(null, null, 0xD8D8D8, ParticleTypes.POOF, false, false);

    static Matter of(Entity entity) {
        return MagicalClientConfig.FINISHER_GORE.get() ? of(named(entity)) : PUFFS;
    }

    private static DeathMatter named(Entity entity) {
        DeathMatter named = DeathMatter.named(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath());
        if (named != DeathMatter.FLESH) {
            return named;
        }
        return entity.getType().is(EntityTypeTags.SKELETONS) ? DeathMatter.BONE : entity.getType().is(EntityTypeTags.ARTHROPOD) ? DeathMatter.ICHOR
                : entity.getType().is(EntityTypeTags.ZOMBIES) ? DeathMatter.ROT : named;
    }

    private static Matter of(DeathMatter matter) {
        BlockState wart = Blocks.NETHER_WART_BLOCK.defaultBlockState();
        return switch (matter) {
            case FLESH -> made(matter, wart, wart, 0x8E0B12, null);
            case ROT -> made(matter, wart, wart, 0x5C1C18, null);
            case BONE -> made(matter, Blocks.BONE_BLOCK.defaultBlockState(), Blocks.BONE_BLOCK.defaultBlockState(), 0xE4DDC6, ParticleTypes.POOF);
            case ICHOR -> made(matter, Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.SLIME_BLOCK.defaultBlockState(), 0x7FA01C, null);
            case IRON -> made(matter, Blocks.IRON_BLOCK.defaultBlockState(), Blocks.IRON_BLOCK.defaultBlockState(), 0xB9B9B9, ParticleTypes.CRIT);
            case STONE -> made(matter, Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 0x8A8A8A, ParticleTypes.POOF);
            case SLIME -> made(matter, Blocks.SLIME_BLOCK.defaultBlockState(), Blocks.SLIME_BLOCK.defaultBlockState(), 0x6FC05A, ParticleTypes.ITEM_SLIME);
            case MAGMA -> made(matter, Blocks.MAGMA_BLOCK.defaultBlockState(), Blocks.MAGMA_BLOCK.defaultBlockState(), 0xE2661A, ParticleTypes.FLAME);
            case ENDER -> made(matter, Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.PURPLE_CONCRETE.defaultBlockState(), 0x9A2BC9, ParticleTypes.REVERSE_PORTAL);
            case SNOW -> made(matter, Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState(), 0xF4FBFF, ParticleTypes.SNOWFLAKE);
            case PLANT -> made(matter, Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(), 0x4F9A35, null);
            case SPIRIT -> made(matter, null, null, 0xC9DCEC, ParticleTypes.SOUL);
            case SCULK -> made(matter, Blocks.SCULK.defaultBlockState(), Blocks.SCULK.defaultBlockState(), 0x0E4A57, ParticleTypes.SCULK_SOUL);
        };
    }

    private static Matter made(DeathMatter matter, BlockState core, BlockState crumbs, int dust, ParticleOptions extra) {
        return new Matter(core, crumbs, dust, extra, matter.isWet(), matter.isFleshy());
    }

    /** What a cut through it is; null for what there is nothing in. */
    BlockState section() {
        return equals(PUFFS) ? Blocks.LIGHT_GRAY_CONCRETE_POWDER.defaultBlockState() : core;
    }

    /** A little of it, from a wound. */
    void drip(ClientLevel level, Vec3 at, double spread) {
        RandomSource random = level.random;
        Vec3 from = at.add(random.triangle(0.0D, spread), random.triangle(0.0D, spread * 0.5D), random.triangle(0.0D, spread));
        if (crumbs != null && random.nextInt(2) == 0) {
            level.addParticle(new BlockParticleOption(isWet ? ParticleTypes.FALLING_DUST : ParticleTypes.BLOCK, crumbs), from.x, from.y, from.z, 0.0D, 0.0D, 0.0D);
        }
        level.addParticle(new DustParticleOptions(dust, 0.9F), from.x, from.y, from.z, 0.0D, 0.0D, 0.0D);
    }

    /** A wound opening, the way {@code way} (its length is how hard). */
    void burst(ClientLevel level, Vec3 at, Vec3 way, double spread, int count) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 off = new Vec3(random.triangle(0.0D, 1.0D), random.triangle(0.0D, 1.0D), random.triangle(0.0D, 1.0D));
            Vec3 from = at.add(off.scale(spread * 0.5D));
            Vec3 to = way.scale(0.5D + random.nextDouble()).add(off.scale(0.16D)).add(0.0D, 0.08D, 0.0D);
            if (crumbs != null) {
                // Crumbs are thrown a tenth of what they are asked for, and a little up.
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, crumbs), from.x, from.y, from.z, to.x * 10.0D, to.y * 10.0D, to.z * 10.0D);
            }
            if (i % 2 == 0) {
                Vec3 mist = from.add(to.scale(random.nextDouble() * 2.0D));
                level.addParticle(new DustParticleOptions(dust, 1.0F + random.nextFloat() * 0.8F), mist.x, mist.y, mist.z, to.x, to.y, to.z);
            }
            if (extra != null && i % 3 == 0) {
                level.addParticle(extra, from.x, from.y, from.z, to.x * 0.5D, to.y * 0.5D, to.z * 0.5D);
            }
        }
    }
}
