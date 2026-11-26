package com.efkrdnz.magical.magic.skill.kinesis.sound;

import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A kind of block comes apart outward from a place, as fast as the sound of it goes. */
public final class Shattering implements KinesisService.Job {
    private static final int SCAR_TICKS = 1200;
    private static final int LIMIT = 200;

    private final ServerLevel level;
    private final ServerPlayer caster;
    private final Block kind;
    private final Vec3 at;
    private final double speed;
    private final boolean keeps;
    private final Deque<BlockPos> cells;
    private final ApexTerrain terrain;
    private int age;

    private Shattering(ServerPlayer caster, Block kind, Vec3 at, double radius, int most, double speed, boolean keeps) {
        this.level = caster.serverLevel();
        this.caster = caster;
        this.kind = kind;
        this.at = at;
        this.speed = speed;
        this.keeps = keeps;
        this.cells = new ArrayDeque<>(Kindred.blocks(level, kind, at, radius, most));
        this.terrain = new ApexTerrain(level, caster, ApexService.terrainModeFor(caster), most);
    }

    /** {@code keeps} for what leaves behind what a pick would have had. */
    public static int start(ServerPlayer caster, Block kind, Vec3 at, double radius, int most, double speed, boolean keeps) {
        Shattering job = new Shattering(caster, kind, at, radius, most, speed, keeps);
        KinesisService.start(job);
        return job.cells.size();
    }

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public boolean tick() {
        age++;
        double reached = age * speed;
        int broken = 0;
        while (!cells.isEmpty() && terrain.canSpend()) {
            BlockPos pos = cells.peek();
            if (pos.distToCenterSqr(at.x, at.y, at.z) > reached * reached) {
                break;
            }
            cells.poll();
            BlockState state = level.getBlockState(pos);
            if (!state.is(kind)) {
                continue;
            }
            List<ItemStack> worth = keeps ? Kindred.worth(level, caster, terrain, pos) : List.of();
            if (!terrain.carve(pos)) {
                continue;
            }
            worth.forEach(stack -> Block.popResource(level, pos, stack));
            if (broken++ < 24) {
                Kindred.dust(level, pos, state, 8);
            }
            if (broken == 1) {
                ResoundService.sound(level, Vec3.atCenterOf(pos), MagicalSounds.RESOUND_SHATTER.get(), 0.8F, 0.9F + 0.4F * level.random.nextFloat());
            }
        }
        return cells.isEmpty() || age > LIMIT || caster.hasDisconnected();
    }

    @Override
    public void end() {
        terrain.finish(SCAR_TICKS, BlockState::isAir);
    }
}
