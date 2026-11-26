package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.TrainingDummyEntity;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import com.efkrdnz.magical.magic.kinesis.puppet.StrandEnd;
import com.efkrdnz.magical.network.StrandsPayload.State;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * What a string does to what it is in. The lighter end comes: a body is kept inside its length here, and a wielder who is
 * the lighter keeps themselves to it on their own client ({@code PuppetSwing}), because a server cannot move a player.
 */
final class StringHold {
    private static final ResourceLocation SLOWED = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "puppet_strings");
    private static final List<Holder<Attribute>> PACES = List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED);
    private static final double WIDE = 0.3D;
    /** How much of its motion a body is brought up by, to be over a step. */
    private static final double HOP = 0.42D;
    private static final double BRINGS = 0.9D;
    private static final double IN_HAND = 1.4D;

    /** Every body that has been slowed, and by how many strings. */
    private static final Map<LivingEntity, Integer> PACED = new HashMap<>();

    private StringHold() {}

    // ---- thrown ----

    /** A tick of its way; it is in the first thing there is on it. */
    static void fly(StringService strings, ServerPlayer player, Line line) {
        ServerLevel level = player.serverLevel();
        Vec3 from = line.from.lerp(line.to, Math.min(1.0D, (line.age - 1) / (double) Strand.FLIES));
        Vec3 to = line.from.lerp(line.to, Math.min(1.0D, line.age / (double) Strand.FLIES));
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 until = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        EntityHitResult met = ProjectileUtil.getEntityHitResult(level, player, from, until, new AABB(from, until).inflate(1.0D), entity -> hooks(player, whole(entity)), (float) WIDE);
        if (met != null) {
            hook(strings, player, line, whole(met.getEntity()), met.getLocation());
        } else if (wall.getType() != HitResult.Type.MISS) {
            line.block = wall.getBlockPos();
            line.end = StrandEnd.block(wall.getLocation());
            line.draws = true;
            hooked(strings, player, line);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(line.block)), until.x, until.y, until.z, 5, 0.05D, 0.05D, 0.05D, 0.05D);
        } else if (line.age >= Strand.FLIES) {
            line.state = State.MISSED;
            line.age = 0;
            strings.changed();
        }
    }

    /** The whole of something that is hit a part at a time. */
    private static Entity whole(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : entity;
    }

    /** Whether a string of theirs goes into this. */
    static boolean hooks(ServerPlayer player, Entity entity) {
        return KinesisService.movable(player, entity) && !(entity instanceof Projectile) && !(entity instanceof ExperienceOrb)
                && !KinesisService.spared(player, entity) && entity.getRootVehicle() != player.getRootVehicle()
                && !(entity instanceof Player other && other.isCreative());
    }

    private static void hook(StringService strings, ServerPlayer player, Line line, Entity body, Vec3 at) {
        line.body = body;
        line.end = StrandEnd.in(body, at);
        line.draws = isHeavy(body);
        hooked(strings, player, line);
    }

    private static void hooked(StringService strings, ServerPlayer player, Line line) {
        line.state = State.HOOKED;
        line.age = 0;
        line.length = Strand.length(Line.held(player, 1.0F).distanceTo(line.far()));
        strings.changed();
        StringService.soundAt(player.serverLevel(), line.far(), MagicalSounds.PUPPET_HOOK.get(), 0.9F, line.block != null ? 1.1F : 0.9F);
    }

    /** Too heavy to be brought to anybody. */
    private static boolean isHeavy(Entity body) {
        if (!(body instanceof LivingEntity living)) {
            return false;
        }
        boolean isBoss = living.getType().is(Tags.EntityTypes.BOSSES) || living instanceof EnderDragon || living instanceof MagicOpponentEntity
                || living instanceof TrainingDummyEntity || UnwakingCapabilities.controlled(living);
        return Strand.drawsWielder(living.getMaxHealth(), isBoss);
    }

    // ---- held ----

    static void tick(StringService strings, ServerPlayer player) {
        for (Line line : List.copyOf(strings.lines)) {
            if (!line.isHooked()) {
                continue;
            }
            if (line.draws) {
                if (line.isTaut(player) && !player.isPassenger()) {
                    // A fall that a string ends costs nothing, and hanging from one is not flying.
                    player.fallDistance = 0.0F;
                    KinesisService.keepAloft(player);
                }
            } else if (line.isItem()) {
                bring(strings, player, line);
            } else {
                keep(player, line);
            }
        }
    }

    /** To hand. */
    private static void bring(StringService strings, ServerPlayer player, Line line) {
        Vec3 to = Line.held(player, 1.0F).subtract(line.body.position());
        ((ItemEntity) line.body).setNoPickUpDelay();
        if (to.length() < IN_HAND) {
            strings.drop(one -> one == line);
        } else {
            KinesisService.impel(line.body, to.normalize().scale(BRINGS));
        }
        line.length = Strand.length(to.length());
    }

    private static void keep(ServerPlayer player, Line line) {
        if (PuppetWork.isWorked(line.body)) {
            // It goes where it is walked.
            return;
        }
        Entity root = line.body.getRootVehicle();
        Vec3 off = line.far().subtract(Line.held(player, 1.0F));
        Vec3 motion = root instanceof ServerPlayer other ? other.getKnownMovement() : root.getDeltaMovement();
        Vec3 kept = Strand.kept(motion, off, line.length, Strand.DRAWS);
        if (kept == motion || !KinesisService.within(player.serverLevel(), root.position().add(kept))) {
            return;
        }
        boolean isSnagged = root.horizontalCollision && off.horizontalDistance() > line.length;
        KinesisService.impel(root, isSnagged ? new Vec3(kept.x, Math.max(kept.y, HOP), kept.z) : kept);
        if (kept.y > 0.0D) {
            root.fallDistance = 0.0F;
        }
        KinesisService.keepAloft(root);
    }

    // ---- pace ----

    /** Every body as slow as the strings that are in it now make it, whoever's they are. */
    static void settle() {
        Map<LivingEntity, Integer> now = new HashMap<>();
        for (StringService strings : StringService.all()) {
            for (Line line : strings.lines) {
                if (line.isHooked() && line.body instanceof LivingEntity living && living.isAlive()) {
                    now.merge(living, 1, Integer::sum);
                }
            }
        }
        Set<LivingEntity> seen = new HashSet<>(PACED.keySet());
        seen.addAll(now.keySet());
        for (LivingEntity body : seen) {
            int count = now.getOrDefault(body, 0);
            if (count != PACED.getOrDefault(body, 0)) {
                pace(body, count);
            }
        }
        PACED.clear();
        PACED.putAll(now);
    }

    private static void pace(LivingEntity body, int count) {
        for (Holder<Attribute> pace : PACES) {
            AttributeInstance instance = body.getAttribute(pace);
            if (instance == null) {
                continue;
            }
            instance.removeModifier(SLOWED);
            if (count > 0) {
                instance.addTransientModifier(new AttributeModifier(SLOWED, Strand.pace(count, body instanceof Player) - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }
}
