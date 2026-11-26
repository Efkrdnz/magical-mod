package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Wring: what a body carries comes out of it, and what ails the wielder goes in. */
final class WringPowers {
    private WringPowers() {}

    /** Shaken until it lets go of what it carries; from Hundred Hands its good effects come away too. */
    static final class ShakeOut implements HoldPower {
        private static final int TICKS = 14;
        /** A hen lays no more than once in this long, however often she is shaken. */
        private static final int LAY_AGAIN = 6000;
        private static final String LAID = "magical_shaken_until";
        private static final int EFFECT_CAP = 1200;
        private static final int AMPLIFIER_CAP = 2;
        private static final int EFFECTS_FROM = 2;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.SHAKE;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D);
            for (HeldThing held : hand.things()) {
                Vec3 jerk = new Vec3(Math.sin(age * 2.2D) * 0.4D, Math.cos(age * 1.6D) * 0.3D, Math.sin(age * 1.9D + 1.0D) * 0.4D);
                held.swing(held.centre().add(jerk));
            }
            if (age % 4 == 1) {
                hand.sound(MagicalSounds.KINESIS_GRAB.get(), hand.middle(), 0.7F, 1.3F + 0.1F * (age % 3));
            }
            if (age < TICKS) {
                return Step.GOING;
            }
            for (HeldThing held : List.copyOf(hand.things())) {
                if (held.entity instanceof LivingEntity body && !KinesisService.spared(hand.caster(), body)) {
                    shake(hand, body);
                }
            }
            return Step.DONE;
        }

        private static void shake(KinesisHand hand, LivingEntity body) {
            int stagger = Math.max(20, hand.stats(MagicContent.TELEKINESIS_SHAKE).durationTicks());
            body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, stagger, 2), hand.caster());
            if (body instanceof Player) {
                body.addEffect(new MobEffectInstance(MobEffects.CONFUSION, stagger + 40, 0), hand.caster());
            } else if (body instanceof Mob mob) {
                mob.setTarget(null);
                List<ItemStack> out = new ArrayList<>();
                if (hasPockets(mob)) {
                    empty(mob, out);
                }
                giveUp(hand, mob, out);
                out.forEach(stack -> toward(hand, mob, stack));
                if (!out.isEmpty()) {
                    hand.sound(SoundEvents.ITEM_PICKUP, body.position(), 0.8F, 0.8F);
                }
            }
            if (hand.rung() >= EFFECTS_FROM && !(body instanceof Player)) {
                takeEffects(hand, body);
            }
        }

        /** The mod's own bodies wear copies, and a witch and a trader conjure what they drink: none of it is theirs to lose. */
        private static boolean hasPockets(Mob mob) {
            return !(mob instanceof Witch) && !(mob instanceof WanderingTrader)
                    && !BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace().equals(MagicalMod.MODID);
        }

        /** Hands, pockets and what an enderman has dug up: moved, so it is not there to drop again. */
        private static void empty(Mob mob, List<ItemStack> out) {
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                ItemStack stack = mob.getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    out.add(stack.copy());
                    mob.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            if (mob instanceof InventoryCarrier carrier) {
                SimpleContainer pockets = carrier.getInventory();
                for (int i = 0; i < pockets.getContainerSize(); i++) {
                    ItemStack stack = pockets.removeItemNoUpdate(i);
                    if (!stack.isEmpty()) {
                        out.add(stack);
                    }
                }
            }
            if (mob instanceof EnderMan enderman) {
                BlockState carried = enderman.getCarriedBlock();
                if (carried != null) {
                    out.add(new ItemStack(carried.getBlock()));
                    enderman.setCarriedBlock(null);
                }
            }
        }

        private static void giveUp(KinesisHand hand, Mob mob, List<ItemStack> out) {
            if (mob instanceof Sheep sheep && sheep.readyForShearing()) {
                sheep.shear(hand.level(), SoundSource.PLAYERS, new ItemStack(Items.SHEARS));
            } else if (mob instanceof Chicken chicken && !chicken.isBaby()) {
                long now = hand.level().getGameTime();
                if (now >= chicken.getPersistentData().getLong(LAID)) {
                    chicken.getPersistentData().putLong(LAID, now + LAY_AGAIN);
                    out.add(new ItemStack(Items.EGG));
                }
            }
        }

        private static void toward(KinesisHand hand, Mob mob, ItemStack stack) {
            Vec3 at = mob.getBoundingBox().getCenter();
            ItemEntity item = new ItemEntity(hand.level(), at.x, at.y, at.z, stack);
            item.setPickUpDelay(10);
            hand.level().addFreshEntity(item);
            KinesisService.start(new TelekinesisModes.Steer(hand.level(), hand.caster(), item, 1.0D, 60));
        }

        /** Moved and never copied: what the wielder takes, the body loses. */
        private static void takeEffects(KinesisHand hand, LivingEntity body) {
            for (MobEffectInstance effect : List.copyOf(body.getActiveEffects())) {
                Holder<MobEffect> kind = effect.getEffect();
                if (kind.value().getCategory() != MobEffectCategory.BENEFICIAL) {
                    continue;
                }
                int ticks = effect.isInfiniteDuration() ? EFFECT_CAP : Math.min(EFFECT_CAP, effect.getDuration());
                if (hand.caster().addEffect(new MobEffectInstance(kind, ticks, Math.min(AMPLIFIER_CAP, effect.getAmplifier())))) {
                    body.removeEffect(kind);
                    hand.level().sendParticles(ParticleTypes.ENCHANT, body.getX(), body.getY(0.6D), body.getZ(), 12, 0.3D, 0.4D, 0.3D, 0.2D);
                }
            }
        }
    }

    /** The wielder's harm, into the bodies held: fire, frost and every harmful effect, one body after another. */
    static final class Pour implements HoldPower {
        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.SHAKE;
        }

        @Override
        public String refusal(KinesisHand hand) {
            if (victims(hand).isEmpty()) {
                return "message.magical.kinesis.needs_body";
            }
            LivingEntity caster = hand.caster();
            boolean ails = caster.getRemainingFireTicks() > 0 || caster.getTicksFrozen() > 0 || !harm(caster).isEmpty();
            if (!ails) {
                return "message.magical.kinesis.nothing_to_pour";
            }
            boolean taken = victims(hand).stream().anyMatch(body -> caster.getRemainingFireTicks() > 0 && !body.fireImmune()
                    || caster.getTicksFrozen() > 0 && body.canFreeze() || harm(caster).stream().anyMatch(effect -> takes(body, effect)));
            return taken ? null : "message.magical.kinesis.will_not_take";
        }

        /** Whether vanilla would put this effect on that body at all: not immune, and not already worse off. */
        private static boolean takes(LivingEntity body, MobEffectInstance effect) {
            MobEffectInstance has = body.getEffect(effect.getEffect());
            return body.canBeAffected(effect) && (has == null || has.getAmplifier() < effect.getAmplifier()
                    || has.getAmplifier() == effect.getAmplifier() && !has.isInfiniteDuration()
                            && (effect.isInfiniteDuration() || has.getDuration() < effect.getDuration()));
        }

        private static LivingEntity first(List<LivingEntity> victims, java.util.function.Predicate<LivingEntity> takes) {
            return victims.stream().filter(takes).findFirst().orElse(null);
        }

        private static List<LivingEntity> victims(KinesisHand hand) {
            return hand.bodies().stream().filter(body -> !KinesisService.spared(hand.caster(), body)).toList();
        }

        private static List<MobEffectInstance> harm(LivingEntity body) {
            return body.getActiveEffects().stream()
                    .filter(effect -> effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).toList();
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D);
            List<LivingEntity> victims = victims(hand);
            if (victims.isEmpty()) {
                return Step.DONE;
            }
            LivingEntity caster = hand.caster();
            int next = 0;
            for (MobEffectInstance effect : harm(caster)) {
                for (int tries = 0; tries < victims.size(); tries++) {
                    LivingEntity body = victims.get(next++ % victims.size());
                    if (body.addEffect(new MobEffectInstance(effect), caster)) {
                        caster.removeEffect(effect.getEffect());
                        break;
                    }
                }
            }
            LivingEntity burns = first(victims, body -> !body.fireImmune());
            if (caster.getRemainingFireTicks() > 0 && burns != null) {
                burns.setRemainingFireTicks(Math.max(burns.getRemainingFireTicks(), caster.getRemainingFireTicks()));
                caster.clearFire();
            }
            LivingEntity freezes = first(victims, LivingEntity::canFreeze);
            if (caster.getTicksFrozen() > 0 && freezes != null) {
                freezes.setTicksFrozen(Math.max(freezes.getTicksFrozen(), caster.getTicksFrozen()));
                caster.setTicksFrozen(0);
            }
            LivingEntity first = victims.get(0);
            hand.level().sendParticles(ParticleTypes.WITCH, first.getX(), first.getY(0.6D), first.getZ(), 18, 0.3D, 0.4D, 0.3D, 0.1D);
            hand.sound(SoundEvents.BOTTLE_EMPTY, first.position(), 1.0F, 0.8F);
            return Step.DONE;
        }
    }
}
