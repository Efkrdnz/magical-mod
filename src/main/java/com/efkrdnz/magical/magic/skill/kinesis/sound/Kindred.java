package com.efkrdnz.magical.magic.skill.kinesis.sound;

import com.efkrdnz.magical.magic.apex.ApexMatter;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Things of one kind ring together. */
public final class Kindred {
    private Kindred() {}

    public static String kind(Entity body) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(body.getType()).toString();
    }

    public static String kind(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    /** Every block of it round there, the nearest first. */
    static List<BlockPos> blocks(ServerLevel level, Block kind, Vec3 at, double radius, int most) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos middle = BlockPos.containing(at);
        int r = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -r, -r), middle.offset(r, r, r))) {
            if (pos.distToCenterSqr(at.x, at.y, at.z) <= radius * radius && level.isLoaded(pos) && level.getBlockState(pos).is(kind)) {
                found.add(pos.immutable());
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(at.x, at.y, at.z)));
        return found.size() > most ? new ArrayList<>(found.subList(0, most)) : found;
    }

    /** What a pick would have had of it; nothing for ground that is only lent, or that a catastrophe made. */
    static List<ItemStack> worth(ServerLevel level, ServerPlayer caster, ApexTerrain terrain, BlockPos pos) {
        if (terrain.mode() != ApexTerrainMode.LASTING || ApexMatter.get(level).contains(pos)) {
            return List.of();
        }
        return Block.getDrops(level.getBlockState(pos), level, pos, null, caster, new ItemStack(Items.NETHERITE_PICKAXE));
    }

    static void dust(ServerLevel level, BlockPos pos, BlockState state, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, count, 0.3D, 0.3D, 0.3D, 0.1D);
    }
}
