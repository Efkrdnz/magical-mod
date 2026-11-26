package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.TrainingDummyEntity;
import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.SpaceArsenalStorage;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.rend.RendPush;
import com.efkrdnz.magical.magic.service.CasterOwned;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.rend.TearService;
import com.efkrdnz.magical.network.RendSnapPayload;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.common.util.TriState;

/** The Rend Hold: what is held is pushed through an opening behind it ({@link RendPush}), and kept, or let go of somewhere else. */
final class RendPowers {
    /** Creatures a pocket room will have put in it. */
    static final int CREATURES = 16;
    static final double FOLD_RANGE = 256.0D;
    private static final double STEP = 4.0D;
    private static final double BEHIND = 0.5D;
    private static final int KEPT_ON = 2;
    private static final int NEVER = 32767;
    private static final double ROOM_STEP = 0.5D;
    private static final int ROOM_TRIES = 7;
    private static final String SAID = "message.magical.kinesis.rend.";

    private RendPowers() {}

    /** A boss, or something that is not anybody's to move. */
    private static boolean isAnchored(Entity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES) || entity instanceof EnderDragon || entity instanceof MagicOpponentEntity
                || entity instanceof TrainingDummyEntity || UnwakingCapabilities.controlled(entity);
    }

    private static boolean carriesPlayer(Entity entity) {
        return entity.getIndirectPassengers().iterator().hasNext()
                && entity.getPassengersAndSelf().anyMatch(one -> one != entity && one instanceof Player);
    }

    /** What both do: a breath back, a shove, and it is through. */
    private abstract static class Through implements HoldPower {
        private final Map<HeldThing, Vec3> stood = new HashMap<>();
        private Vec3 middle;
        private Vec3 massStood;
        private Vec3 way;
        private double across;
        private double far;
        private TearEntity mouth;
        private int clock;
        private int waited;
        private boolean sent;

        /** It is there to be pushed into. */
        abstract boolean isReady(KinesisHand hand);

        /** Through: what is left in the hand after this did not go. */
        abstract void send(KinesisHand hand);

        void begin(KinesisHand hand) {}

        void during(KinesisHand hand, int clock) {}

        @Override
        public boolean lingers() {
            return sent;
        }

        @Override
        public int shown(int age) {
            return clock;
        }

        Vec3 stood(HeldThing held) {
            return stood.getOrDefault(held, held.centre());
        }

        Vec3 middle() {
            return middle;
        }

        Vec3 way() {
            return way;
        }

        double across() {
            return across;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            if (middle == null) {
                open(hand);
            }
            if (clock != RendPush.SHOVE || isReady(hand)) {
                clock++;
            } else if (++waited > RendPush.PATIENCE) {
                say(hand, "not_there");
                return Step.DONE;
            }
            if (clock <= RendPush.SENT + KEPT_ON) {
                mouth.keep();
            }
            during(hand, clock);
            if (clock <= RendPush.SENT) {
                push(hand);
            } else {
                hand.carry(1.0D);
            }
            if (clock == RendPush.SENT && !sent) {
                sent = true;
                send(hand);
                Vec3 at = mouth.position();
                hand.sound(MagicalSounds.REND_PASS.get(), at, 1.1F, 0.9F);
                hand.level().sendParticles(MagicalParticles.glass(), at.x, at.y, at.z, 18, 0.2D * across, 0.2D * across, 0.2D * across, 0.08D);
            }
            if (clock < RendPush.OVER) {
                return Step.GOING;
            }
            return hand.things().isEmpty() && hand.mass() == null ? Step.OVER : Step.DONE;
        }

        private void push(KinesisHand hand) {
            Vec3 along = way.scale(RendPush.along(clock, far));
            for (HeldThing held : hand.things()) {
                held.swing(stood(held).add(along));
            }
            if (hand.mass() != null) {
                hand.mass().swing(massStood.add(along));
            }
        }

        private void open(KinesisHand hand) {
            ServerPlayer caster = hand.caster();
            middle = hand.middle();
            way = caster.getLookAngle();
            double half = 0.3D;
            for (HeldThing held : hand.things()) {
                stood.put(held, held.centre());
                half = Math.max(half, held.centre().distanceTo(middle) + held.size * 0.5D);
            }
            if (hand.mass() != null) {
                massStood = hand.mass().centre();
                half = Math.max(half, hand.mass().radius());
            }
            across = half * 2.0D;
            double gap = half + BEHIND;
            BlockHitResult wall = hand.level().clip(new ClipContext(middle, middle.add(way.scale(gap + 0.2D)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            if (wall.getType() != HitResult.Type.MISS) {
                gap = Math.max(0.15D, wall.getLocation().distanceTo(middle) - 0.12D);
            }
            far = gap + half + 0.2D;
            Vec3 at = middle.add(way.scale(gap));
            mouth = TearEntity.mouth(caster, hand.level(), at, way, (float) RendPush.width(across), (float) RendPush.height(across));
            hand.sound(MagicalSounds.REND_TEAR.get(), at, 1.0F, 1.35F);
            begin(hand);
        }

        static void say(KinesisHand hand, String what) {
            hand.caster().displayClientMessage(Component.translatable(SAID + what), true);
        }
    }

    /** Away: things into the storage, what lives into the pocket room. */
    static final class Stow extends Through {
        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.STOW;
        }

        @Override
        public String refusal(KinesisHand hand) {
            String why = null;
            for (HeldThing held : hand.things()) {
                String no = refusal(hand.caster(), held.entity);
                if (no == null) {
                    return null;
                }
                why = no;
            }
            return hand.mass() == null ? why : hand.mass().isWorthStowing() ? null : SAID + "lent";
        }

        private static String refusal(ServerPlayer caster, Entity entity) {
            if (entity instanceof ItemEntity item) {
                return isFree(caster, item) ? null : SAID + "not_yours";
            }
            if (!(entity instanceof Mob) && !(entity instanceof ServerPlayer)) {
                return SAID + "not_that";
            }
            if (SpacePocketService.pocket(caster.server) == null) {
                return "message.magical.pocket_missing_dimension";
            }
            if (TearService.isSealed(caster.serverLevel(), caster.position()) || TearService.isSealed(caster.serverLevel(), entity.position())) {
                return SAID + "sealed";
            }
            return entity instanceof Mob mob ? isTakeable(caster, mob) ? null : SAID + "not_them"
                    : isTakeable(caster, (ServerPlayer) entity) ? null : SAID + "not_them";
        }

        private static boolean isTakeable(ServerPlayer caster, Mob mob) {
            boolean isAnothers = mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null && !pet.getOwnerUUID().equals(caster.getUUID());
            return mob.getType().canSerialize() && !(mob instanceof CasterOwned) && !isAnothers && !isAnchored(mob) && !carriesPlayer(mob);
        }

        private static boolean isTakeable(ServerPlayer caster, ServerPlayer player) {
            return !player.isCreative() && !player.isSpectator() && !SkillTargets.isAlly(caster, player) && caster.canHarmPlayer(player)
                    && !UnwakingCapabilities.refuseTravel(player, SpacePocketService.POCKET_DIMENSION);
        }

        /** Not laid out for show, not somebody else's, and nothing says it may not be picked up. */
        private static boolean isFree(ServerPlayer caster, ItemEntity item) {
            CompoundTag tag = new CompoundTag();
            item.addAdditionalSaveData(tag);
            boolean isAnothers = tag.hasUUID("Owner") && !tag.getUUID("Owner").equals(caster.getUUID());
            return tag.getShort("PickupDelay") != NEVER && !isAnothers && !item.getItem().isEmpty();
        }

        private static boolean isBody(HeldThing held) {
            return held.entity instanceof Mob || held.entity instanceof ServerPlayer;
        }

        @Override
        void begin(KinesisHand hand) {
            isReady(hand);
        }

        @Override
        boolean isReady(KinesisHand hand) {
            return hand.things().stream().noneMatch(Stow::isBody) || SpacePocketService.isRoomThere(hand.caster());
        }

        @Override
        void send(KinesisHand hand) {
            ServerPlayer caster = hand.caster();
            SpaceArsenalStorage storage = SpaceArsenalStorage.of(caster);
            boolean isFull = false;
            for (HeldThing held : List.copyOf(hand.things())) {
                if (refusal(caster, held.entity) != null) {
                    continue;
                }
                if (held.entity instanceof ItemEntity item) {
                    if (store(caster, storage, item)) {
                        hand.things().remove(held);
                    } else {
                        isFull |= mayPickUp(caster, item);
                    }
                } else if (takeIn(hand, held)) {
                    hand.things().remove(held);
                }
            }
            if (hand.mass() != null) {
                boolean[] over = new boolean[1];
                hand.mass().stow(stack -> {
                    boolean fits = storage.store(stack).isEmpty();
                    over[0] |= !fits;
                    return fits;
                });
                isFull |= over[0];
                if (hand.mass().size() == 0) {
                    hand.mass().drop(MagicContent.REND_STOW);
                    hand.forgetMass();
                }
            }
            if (isFull) {
                say(hand, "storage_full");
            }
        }

        private static boolean mayPickUp(ServerPlayer caster, ItemEntity item) {
            return EventHooks.fireItemPickupPre(item, caster).canPickup() != TriState.FALSE;
        }

        /** True when none of it is left out. */
        private static boolean store(ServerPlayer caster, SpaceArsenalStorage storage, ItemEntity item) {
            if (!mayPickUp(caster, item)) {
                return false;
            }
            ItemStack left = storage.store(item.getItem());
            if (left.isEmpty()) {
                item.discard();
                return true;
            }
            item.setItem(left);
            return false;
        }

        private static boolean takeIn(KinesisHand hand, HeldThing held) {
            ServerPlayer caster = hand.caster();
            if (held.entity instanceof ServerPlayer player) {
                held.release();
                SpacePocketService.takeIn(caster, player);
                return true;
            }
            Mob mob = (Mob) held.entity;
            if (SpacePocketService.creatures(caster) >= CREATURES) {
                say(hand, "room_full");
                return false;
            }
            SpacePocketService.open(caster);
            ServerLevel pocket = SpacePocketService.pocket(caster.server);
            Vec3 at = SpacePocketService.place(caster, mob.getDimensions(mob.getPose()));
            held.release();
            mob.ejectPassengers();
            Entity in = mob.teleport(new TeleportTransition(pocket, at, Vec3.ZERO, mob.getYRot(), mob.getXRot(), TeleportTransition.DO_NOTHING));
            if (in instanceof Mob kept) {
                kept.setPersistenceRequired();
                kept.setTarget(null);
                kept.fallDistance = 0.0F;
            }
            return true;
        }
    }

    /** Somewhere else: where the wielder was looking, as fast as the hand was going. */
    static final class Fold extends Through {
        private final Map<HeldThing, Vec3> parting = new HashMap<>();
        private Vec3 massParting = Vec3.ZERO;
        private boolean isThrown;
        private Vec3 to;
        private TearEntity there;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.FOLD;
        }

        @Override
        public String refusal(KinesisHand hand) {
            ServerPlayer caster = hand.caster();
            for (HeldThing held : hand.things()) {
                if (held.entity instanceof Player || carriesPlayer(held.entity)) {
                    return SAID + "not_players";
                }
                if (isAnchored(held.entity)) {
                    return SAID + "not_them";
                }
            }
            to = aimed(hand);
            return TearService.isSealed(caster.serverLevel(), caster.position()) || TearService.isSealed(caster.serverLevel(), to) ? SAID + "sealed" : null;
        }

        /** The first wall the gaze meets, as far off as chunks tick; a hand's breadth of what is held in front of it. */
        private static Vec3 aimed(KinesisHand hand) {
            ServerPlayer caster = hand.caster();
            ServerLevel level = hand.level();
            Vec3 look = caster.getLookAngle();
            Vec3 from = caster.getEyePosition();
            double half = hand.mass() != null ? hand.mass().radius() : 0.3D;
            for (HeldThing held : hand.things()) {
                half = Math.max(half, held.size * 0.5D);
            }
            for (double along = STEP; along <= FOLD_RANGE; along += STEP) {
                Vec3 next = caster.getEyePosition().add(look.scale(along));
                if (!KinesisService.within(level, next)) {
                    break;
                }
                BlockHitResult wall = level.clip(new ClipContext(from, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
                if (wall.getType() != HitResult.Type.MISS) {
                    return wall.getLocation().add(Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i()).scale(half + 0.05D));
                }
                from = next;
            }
            return from;
        }

        @Override
        void begin(KinesisHand hand) {
            isThrown = hand.isFlicked();
            for (HeldThing held : hand.things()) {
                parting.put(held, hand.parting(held.velocity()));
            }
            if (hand.mass() != null) {
                massParting = isThrown ? hand.parting(hand.mass().velocity()) : Vec3.ZERO;
            }
        }

        @Override
        boolean isReady(KinesisHand hand) {
            return true;
        }

        @Override
        void during(KinesisHand hand, int clock) {
            if (clock == RendPush.SHOVE && there == null && KinesisService.within(hand.level(), to)) {
                there = TearEntity.mouth(hand.caster(), hand.level(), to, way(), (float) RendPush.width(across()), (float) RendPush.height(across()));
                hand.sound(MagicalSounds.REND_OPEN.get(), to, 1.2F, 1.2F);
            }
            if (there != null && clock <= RendPush.OVER) {
                there.keep();
            }
        }

        @Override
        void send(KinesisHand hand) {
            if (there == null || !KinesisService.within(hand.level(), to)) {
                say(hand, "no_room_there");
                return;
            }
            Vec3 by = to.subtract(middle());
            boolean isLeft = false;
            for (HeldThing held : List.copyOf(hand.things())) {
                Vec3 at = carriesPlayer(held.entity) ? null : room(hand.level(), held.entity, stood(held).add(by), way());
                if (at == null) {
                    isLeft = true;
                    continue;
                }
                hand.things().remove(held);
                held.release();
                held.entity.teleportTo(at.x, at.y, at.z);
                RendSnapPayload.send(List.of(held.entity));
                held.entity.fallDistance = 0.0F;
                Vec3 velocity = parting.getOrDefault(held, Vec3.ZERO);
                if (isThrown) {
                    hand.fling(held.entity, velocity, MagicContent.REND_FOLD, hand.impactScale());
                } else {
                    KinesisService.impel(held.entity, velocity);
                }
            }
            if (hand.mass() != null) {
                hand.mass().shift(to.subtract(hand.mass().centre()));
                hand.mass().hurl(massParting, MagicContent.REND_FOLD, hand.impactScale());
                hand.forgetMass();
            }
            hand.sound(MagicalSounds.REND_PASS.get(), to, 1.2F, 1.1F);
            if (isLeft) {
                say(hand, "no_room_there");
            }
        }

        /** Where its feet go for its middle to be there, or a little up, or back; null for nowhere. */
        private static Vec3 room(ServerLevel level, Entity entity, Vec3 centre, Vec3 way) {
            Vec3 feet = centre.subtract(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
            AABB box = entity.getBoundingBox().move(feet.subtract(entity.position())).deflate(1.0E-3D);
            for (int back = 0; back < ROOM_TRIES; back++) {
                for (int up = 0; up < ROOM_TRIES; up++) {
                    Vec3 off = way.scale(-ROOM_STEP * back).add(0.0D, ROOM_STEP * up, 0.0D);
                    if (level.noCollision(entity, box.move(off))) {
                        return feet.add(off);
                    }
                }
            }
            return null;
        }
    }
}
