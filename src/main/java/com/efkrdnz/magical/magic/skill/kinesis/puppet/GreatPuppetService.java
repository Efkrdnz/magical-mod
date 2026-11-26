package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.entity.puppet.GreatPuppetEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.puppet.GiantPose.Action;
import com.efkrdnz.magical.magic.physics.SpaceMagic;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The buttons while a Great Puppet stands: they are no longer the fingers, they are its arms. A tap is a fist at what
 * is looked at, a button kept down on a body takes it up and its release throws it, both tapped stamp, and both kept
 * down a second bring it down on its face. While it gathers, letting go of either puts the ground back.
 */
public final class GreatPuppetService {
    private static final int HELD = 10;
    private static final int TOGETHER = 3;
    private static final int FALLS_AFTER = 20;
    private static final double LOOKS = 96.0D;
    private static final double GRABS = 64.0D;

    private static final Map<UUID, Control> BY_WIELDER = new HashMap<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    private static final class Hand {
        boolean down;
        int downFor;
        long pressedAt;
        boolean isGrabbing;
        boolean isSpent;
    }

    private static final class Control {
        final UUID giant;
        final Hand left = new Hand();
        final Hand right = new Hand();
        boolean isPaired;
        int pairedFor;

        Control(UUID giant) {
            this.giant = giant;
            // The hands that raised it are down still, and are no blow.
            left.down = true;
            right.down = true;
            left.isSpent = true;
            right.isSpent = true;
        }

        Hand hand(int side) {
            return side == HandPair.LEFT ? left : right;
        }
    }

    private GreatPuppetService() {}

    public static GreatPuppetEntity giant(ServerPlayer player) {
        Control control = BY_WIELDER.get(player.getUUID());
        if (control == null) {
            return null;
        }
        Entity entity = player.serverLevel().getEntity(control.giant);
        return entity instanceof GreatPuppetEntity giant && giant.isAlive() ? giant : null;
    }

    public static boolean has(ServerPlayer player) {
        return giant(player) != null;
    }

    /** Both buttons kept down: the ground ahead stands up, if there is enough of it. */
    public static boolean raise(ServerPlayer player) {
        var state = player.getData(MagicalAttachments.MAGIC_STATE);
        MagicSkillResolvedStats stats = MagicContent.PUPPET_GIANT.resolve(state.tuningFor(MagicContent.PUPPET_GIANT.id()));
        long now = player.serverLevel().getGameTime();
        if (has(player) || now < NEXT.getOrDefault(player.getUUID(), 0L) || SpaceMagic.refusesCast(player, state, MagicContent.PUPPET_GIANT)) {
            return false;
        }
        if (!com.efkrdnz.magical.magic.MagicPrice.waived(player) && state.mana() < stats.manaCost()) {
            // Asked before the ground is touched: a giant it cannot pay for never begins to gather.
            com.efkrdnz.magical.magic.MagicCastingService.refuseForMana(player, state, stats.manaCost());
            return false;
        }
        GreatPuppetEntity giant = GreatPuppetEntity.raise(player, stats);
        if (giant == null) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.puppet.no_ground"), true);
            return false;
        }
        if (!StringService.pay(player, stats.manaCost())) {
            giant.discard();
            return false;
        }
        NEXT.put(player.getUUID(), now + stats.cooldownTicks());
        BY_WIELDER.put(player.getUUID(), new Control(giant.getUUID()));
        return true;
    }

    /** For the debug command and the tests: its clock is wound back. */
    public static void ready(ServerPlayer player) {
        NEXT.remove(player.getUUID());
    }

    /** The wielder is gone, or has put the hands away: it comes down. */
    public static void end(UUID id, MinecraftServer server) {
        Control control = BY_WIELDER.remove(id);
        if (control == null || server == null) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(control.giant) instanceof GreatPuppetEntity giant) {
                if (giant.isStanding()) {
                    giant.bringDown();
                } else if (giant.timelineTick() < GreatPuppetEntity.GATHER) {
                    giant.letGo();
                }
            }
        }
    }

    public static void clear() {
        BY_WIELDER.clear();
        NEXT.clear();
    }

    /** The server is stopping and nothing of a giant is saved: every one gives back or lays down what it owes now. */
    public static void settleAll(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (GreatPuppetEntity giant : List.copyOf(level.getEntities(MagicalEntities.GREAT_PUPPET.get(), giant -> true))) {
                giant.settle(level, true);
                giant.discard();
            }
        }
        clear();
    }

    // ---- the buttons ----

    public static void press(ServerPlayer player, int side) {
        Control control = BY_WIELDER.get(player.getUUID());
        if (control == null) {
            return;
        }
        Hand hand = control.hand(side);
        Hand other = control.hand(side == HandPair.LEFT ? HandPair.RIGHT : HandPair.LEFT);
        hand.down = true;
        hand.downFor = 0;
        hand.isSpent = false;
        hand.isGrabbing = false;
        hand.pressedAt = player.serverLevel().getGameTime();
        if (other.down && !other.isSpent && hand.pressedAt - other.pressedAt <= TOGETHER) {
            control.isPaired = true;
            control.pairedFor = 0;
            hand.isSpent = true;
            other.isSpent = true;
        }
    }

    public static void released(ServerPlayer player, int side) {
        Control control = BY_WIELDER.get(player.getUUID());
        GreatPuppetEntity giant = giant(player);
        if (control == null || giant == null) {
            return;
        }
        Hand hand = control.hand(side);
        boolean wasDown = hand.down;
        hand.down = false;
        if (!giant.isStanding()) {
            if (giant.timelineTick() < GreatPuppetEntity.GATHER) {
                // Let go of before it stood.
                giant.letGo();
                BY_WIELDER.remove(player.getUUID());
            }
            return;
        }
        if (control.isPaired) {
            control.isPaired = false;
            giant.act(Action.STAMP, null);
            return;
        }
        if (hand.isGrabbing) {
            hand.isGrabbing = false;
            giant.fling(player.getLookAngle(), side == HandPair.LEFT ? Action.THROW_LEFT : Action.THROW_RIGHT);
            return;
        }
        if (wasDown && !hand.isSpent && hand.downFor < HELD) {
            giant.act(side == HandPair.LEFT ? Action.SLAM_LEFT : Action.SLAM_RIGHT, looked(player));
        }
    }

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Control> entry : List.copyOf(BY_WIELDER.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            GreatPuppetEntity giant = player == null ? null : giant(player);
            if (giant == null) {
                BY_WIELDER.remove(entry.getKey());
                continue;
            }
            tick(player, giant, entry.getValue());
        }
    }

    private static void tick(ServerPlayer player, GreatPuppetEntity giant, Control control) {
        if (!giant.isStanding()) {
            return;
        }
        if (control.isPaired && control.left.down && control.right.down && ++control.pairedFor == FALLS_AFTER) {
            control.isPaired = false;
            giant.act(Action.FALL, null);
            return;
        }
        for (int side : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
            Hand hand = control.hand(side);
            if (hand.down && ++hand.downFor == HELD && !hand.isSpent) {
                hand.isSpent = true;
                LivingEntity body = body(player, giant);
                if (body != null && giant.act(side == HandPair.LEFT ? Action.GRAB_LEFT : Action.GRAB_RIGHT, body.getBoundingBox().getCenter())) {
                    giant.grab(body);
                    hand.isGrabbing = true;
                }
            }
        }
    }

    public static Vec3 lookedAt(ServerPlayer player) {
        return looked(player);
    }

    /** What the wielder looks at: the first body or block, or as far as they look. */
    static Vec3 looked(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 far = eye.add(player.getLookAngle().scale(LOOKS));
        HitResult block = player.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = block.getType() == HitResult.Type.MISS ? far : block.getLocation();
        EntityHitResult body = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, new AABB(eye, end).inflate(1.0D),
                entity -> entity instanceof LivingEntity living && living.isAlive() && !(entity instanceof GreatPuppetEntity), 0.3F);
        return body != null ? body.getLocation() : end;
    }

    private static LivingEntity body(ServerPlayer player, GreatPuppetEntity giant) {
        Vec3 eye = player.getEyePosition();
        Vec3 far = eye.add(player.getLookAngle().scale(GRABS + giant.tall()));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, far, new AABB(eye, far).inflate(1.5D),
                entity -> entity instanceof LivingEntity living && living.isAlive() && !(entity instanceof GreatPuppetEntity)
                        && !KinesisService.spared(player, entity), 0.6F);
        return hit != null && hit.getEntity() instanceof LivingEntity living && living.distanceTo(giant) <= GRABS ? living : null;
    }

    /** What a blast reaches of the strings of a giant wears them. */
    public static void blast(ServerLevel level, Vec3 at, double radius) {
        for (GreatPuppetEntity giant : level.getEntitiesOfClass(GreatPuppetEntity.class, new AABB(at, at).inflate(80.0D))) {
            giant.blast(at, radius);
        }
    }
}
