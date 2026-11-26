package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.DrawnTrait;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Ground in the shape of a sword, in both hands of its wielder: what of it is theirs, and how much it has left in it. */
final class GroundSword {
    private static final ResourceLocation HEAVY = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "ground_sword");
    private static final double SLOWED = -0.5D;
    /** Ticks in which the hand that made it is still on it. */
    private static final int NEW = 20;
    private static final int SEEN = 60;

    final ItemStack stack;
    private final ServerLevel level;
    private final List<BlockState> states;
    private final List<BlockState> kept = new ArrayList<>();
    private final long since;
    private int blows = DrawnTrait.BLOWS;
    /** Where whoever has it was last, in its own level. */
    private Vec3 last;

    GroundSword(ServerPlayer player, List<BlockState> states, BitSet theirs) {
        level = player.serverLevel();
        since = level.getGameTime();
        last = player.position();
        this.states = List.copyOf(states);
        stack = DrawnSword.of(states, most().getName());
        for (int i = theirs.nextSetBit(0); i >= 0 && i < states.size(); i = theirs.nextSetBit(i + 1)) {
            kept.add(states.get(i));
        }
        weigh(player, true);
    }

    private Block most() {
        return states.stream().map(BlockState::getBlock).max(java.util.Comparator.comparingLong(block -> states.stream().filter(state -> state.is(block)).count())).orElseThrow();
    }

    boolean isNew(ServerPlayer player) {
        return player.level().getGameTime() - since < NEW;
    }

    boolean isHere(ServerPlayer player) {
        if (player.level() == level) {
            last = player.position();
        }
        return player.isAlive() && player.level() == level;
    }

    /** A blow of it has landed on somebody; false for the last. */
    boolean struck() {
        return --blows > 0;
    }

    private static void weigh(ServerPlayer player, boolean isHeld) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && isHeld) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(HEAVY, SLOWED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (speed != null) {
            speed.removeModifier(HEAVY);
        }
    }

    /** It comes apart before whoever held it: what is theirs falls there as the blocks it was. */
    void breaks(ServerPlayer player) {
        weigh(player, false);
        Vec3 look = player.getLookAngle();
        Vec3 feet = player.level() == level ? player.position() : last;
        Vec3 from = feet.add(0.0D, player.getEyeHeight(), 0.0D).add(look.scale(2.0D));
        Vec3 way = new Vec3(look.x, Math.max(0.1D, look.y), look.z);
        int seen = 0;
        for (BlockState state : states) {
            if (seen++ < SEEN) {
                Vec3 at = from.add(way.scale(0.25D * seen));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 6, 0.4D, 0.4D, 0.4D, 0.1D);
            }
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.4F, 0.6F);
        for (int i = 0; i < kept.size(); i++) {
            Vec3 at = from.add(way.scale(0.2D * i % 6.0D)).add(spread(0.6D), 0.0D, spread(0.6D));
            if (!level.getBlockState(BlockPos.containing(at)).getCollisionShape(level, BlockPos.containing(at)).isEmpty()) {
                at = feet.add(0.0D, 1.0D, 0.0D);
            }
            fall(kept.get(i), at, way.scale(0.15D).add(spread(0.12D), 0.1D, spread(0.12D)));
        }
        kept.clear();
    }

    private double spread(double far) {
        return (level.random.nextDouble() - 0.5D) * 2.0D * far;
    }

    private void fall(BlockState state, Vec3 at, Vec3 velocity) {
        FallingBlockEntity block = new FallingBlockEntity(EntityType.FALLING_BLOCK, level);
        CompoundTag tag = new CompoundTag();
        tag.put("BlockState", NbtUtils.writeBlockState(state));
        tag.putInt("Time", 1);
        block.load(tag);
        block.setPos(at);
        block.setStartPos(BlockPos.containing(at));
        level.addFreshEntity(block);
        KinesisService.loose(block, velocity);
    }
}
