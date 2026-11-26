package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.steel.PincushionEntity;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.PinPose;
import com.efkrdnz.magical.magic.sword.SwordImpacts;
import com.efkrdnz.magical.magic.sword.rack.SwordArms;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Every sword there is into what one hand holds: one cast of Pincushion, from the first of them leaving to the last coming out. */
public final class SwordPins {
    private static final List<SwordPins> ALL = new ArrayList<>();
    /** What comes out takes so much of what went in with it. */
    private static final double AGAIN = 0.25D;
    private static final int REFRESH = 20;
    /** Ticks without a word from the hand, after which they were never to go in. */
    private static final int UNHEARD = 3;
    /** How soon they come out of what is dead. */
    private static final int SPENT = 8;

    private static final class Pin {
        final LivingEntity target;
        final PincushionEntity body;
        final List<Integer> swords;
        final List<ItemStack> arms;
        Vec3 at;
        boolean isOut;
        HeldEntityService.Hold hold;

        Pin(LivingEntity target, PincushionEntity body, List<Integer> swords, List<ItemStack> arms) {
            this.target = target;
            this.body = body;
            this.swords = swords;
            this.arms = arms;
        }
    }

    private final ServerPlayer player;
    private final List<Pin> pins = new ArrayList<>();
    private int age;
    private int unheard;
    private boolean isIn;

    private SwordPins(ServerPlayer player) {
        this.player = player;
    }

    private MagicSkillResolvedStats stats() {
        return MagicContent.SWORDHAND_PINCUSHION.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.SWORDHAND_PINCUSHION.id()));
    }

    public static boolean hasSwords(ServerPlayer player) {
        return SwordhandService.present(player) != 0;
    }

    /** {@code ground} is the middle of what is held that is no body, or null. */
    public static SwordPins begin(ServerPlayer player, List<LivingEntity> bodies, Vec3 ground, double radius) {
        int present = SwordhandService.present(player);
        int things = bodies.size() + (ground == null ? 0 : 1);
        List<List<Integer>> swords = new ArrayList<>();
        List<List<ItemStack>> arms = new ArrayList<>();
        int taken = 0;
        for (int sword = 0; sword < Integer.SIZE && things > 0; sword++) {
            ItemStack arm = (present & 1 << sword) == 0 ? ItemStack.EMPTY : SwordhandService.armOf(player, sword).copy();
            if (arm.isEmpty() || !SwordhandService.lend(player, sword)) {
                continue;
            }
            int to = taken++ % things;
            if (to == swords.size()) {
                swords.add(new ArrayList<>());
                arms.add(new ArrayList<>());
            }
            swords.get(to).add(sword);
            arms.get(to).add(arm);
        }
        SwordPins cast = new SwordPins(player);
        int stays = cast.stats().durationTicks();
        for (int i = 0; i < swords.size(); i++) {
            LivingEntity body = i < bodies.size() ? bodies.get(i) : null;
            int lasts = body instanceof ServerPlayer ? Math.min(stays, PinPose.STAYS_PLAYER) : body == null ? SPENT : stays;
            Vec3 middle = body == null ? ground : body.getBoundingBox().getCenter();
            double half = body == null ? radius : Math.max(body.getBbWidth(), body.getBbHeight() * 0.7D) * 0.5D;
            PincushionEntity shown = PincushionEntity.of(player, body, middle, half, arms.get(i), PinPose.IN + lasts);
            cast.pins.add(new Pin(body, shown, swords.get(i), arms.get(i)));
        }
        ALL.add(cast);
        return cast;
    }

    /** The hand is still on it, and the ground it holds is there now. False when they are not its any more. */
    public boolean hears(Vec3 ground) {
        unheard = 0;
        for (Pin pin : pins) {
            if (pin.target == null && ground != null) {
                pin.body.setPos(ground);
            }
            if (!isIn && pin.swords.stream().anyMatch(sword -> !SwordhandService.isLent(player, sword))) {
                return false;
            }
        }
        return true;
    }

    /** In, from every side at once. */
    public void goIn() {
        isIn = true;
        for (Pin pin : pins) {
            pin.swords.forEach(sword -> SwordhandService.sendAway(player, sword));
            Vec3 at = pin.body.middle(1.0F);
            player.level().playSound(null, at.x, at.y, at.z, MagicalSounds.SWORDHAND_PIN.get(), SoundSource.PLAYERS, 1.5F, 1.0F);
            if (pin.target != null) {
                pin.at = pin.target.position();
                strike(pin, stats().damage() * pin.arms.size());
            }
        }
    }

    private void strike(Pin pin, double amount) {
        LivingEntity body = pin.target;
        if (!body.isAlive() || body.level() != player.level() || KinesisService.spared(player, body)) {
            return;
        }
        body.invulnerableTime = 0;
        if (SwordArms.strike(player.serverLevel(), player, body, pin.arms, pin.arms.size(), player.damageSources().indirectMagic(pin.body, player), amount,
                MagicContent.SWORDHAND_PINCUSHION.id())) {
            pin.arms.stream().filter(arm -> DrawnSword.of(arm) != null).forEach(arm -> DrawnTraits.struck(player, body, arm, stats().damage()));
        }
        Vec3 at = body.getBoundingBox().getCenter();
        for (int i = 0; i < Math.min(5, pin.arms.size()); i++) {
            SwordImpacts.cut(player.serverLevel(), at, PinPose.way(i, pin.arms.size()).scale(-1.0D), SwordArms.accent(pin.arms.get(i)));
        }
        SwordhandService.struck(player);
    }

    // ---- the tick ----

    static void tick() {
        for (SwordPins cast : List.copyOf(ALL)) {
            if (!cast.step()) {
                cast.end();
                ALL.remove(cast);
            }
        }
    }

    private boolean step() {
        age++;
        if (!player.isAlive() || player.hasDisconnected() || pins.isEmpty() || pins.getFirst().body.level() != player.level()) {
            return false;
        }
        if (!isIn) {
            return ++unheard < UNHEARD;
        }
        boolean goesOn = false;
        for (Pin pin : pins) {
            double t = pin.body.age(0.0F);
            if (t < pin.body.out()) {
                goesOn = true;
                keep(pin, t);
            } else if (!pin.isOut) {
                out(pin);
            }
        }
        return goesOn;
    }

    /** It hangs where it was, on all of them. */
    private void keep(Pin pin, double t) {
        LivingEntity body = pin.target;
        if (body == null) {
            return;
        }
        if (!body.isAlive() || body.level() != player.level()) {
            pin.body.out(Math.min(pin.body.out(), (int) t + SPENT));
            release(pin);
            return;
        }
        if (UnwakingCapabilities.controlled(body)) {
            return;
        }
        if (body instanceof ServerPlayer other) {
            KinesisService.tether(other, pin.at);
        } else if (pin.hold == null && HeldEntityService.get(body) == null) {
            pin.hold = HeldEntityService.hold(body, pin.at, REFRESH, true, player, KinesisService.HOLD_TAG);
        } else if (pin.hold != null) {
            pin.hold.remaining = REFRESH;
        }
        body.fallDistance = 0.0F;
    }

    private void out(Pin pin) {
        pin.isOut = true;
        release(pin);
        Vec3 at = pin.body.middle(1.0F);
        player.level().playSound(null, at.x, at.y, at.z, MagicalSounds.SWORDHAND_UNPIN.get(), SoundSource.PLAYERS, 1.3F, 1.0F);
        if (pin.target != null) {
            strike(pin, stats().damage() * pin.arms.size() * AGAIN);
        }
    }

    private static void release(Pin pin) {
        if (pin.hold != null && pin.target != null && HeldEntityService.get(pin.target) == pin.hold) {
            HeldEntityService.release(pin.target);
        }
        pin.hold = null;
    }

    /** What has not gone in goes back where it was. */
    private void end() {
        for (Pin pin : pins) {
            release(pin);
            if (!isIn) {
                pin.swords.forEach(sword -> SwordhandService.takeBack(player, sword));
                pin.body.discard();
            }
        }
    }

    static void clear() {
        ALL.forEach(SwordPins::end);
        ALL.clear();
    }
}
