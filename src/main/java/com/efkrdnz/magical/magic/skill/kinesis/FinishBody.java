package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.finish.FinishPlace;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.network.FinisherEndPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** One body in a finisher: held out of play where {@link FinishPlace} says, until the death that was put off is dealt. */
final class FinishBody {
    private static final double PULL_TICKS = 6.0D;
    /** A wielder whose side is further than this from the body, at once, has left it behind and not taken it along. */
    private static final double LEASH_SQR = 24.0D * 24.0D;

    final LivingEntity victim;
    /** Dead already: only the show is done to it. */
    final boolean isDead;
    private final ServerPlayer wielder;
    private final ServerLevel level;
    private final DamageSource source;
    private final FinishService.Way way;
    private final Vec3 from;
    private final boolean wasNoGravity;
    private boolean wasNoAi;
    private boolean hasLetGo;
    private boolean killing;
    private boolean over;
    private FinishPlace.Spot spot;

    FinishBody(ServerPlayer wielder, LivingEntity victim, DamageSource source, boolean isDead, FinishService.Way way) {
        this.wielder = wielder;
        this.level = wielder.serverLevel();
        this.victim = victim;
        this.source = source;
        this.way = way;
        this.isDead = isDead;
        this.over = isDead;
        this.from = victim.position();
        this.wasNoGravity = victim.isNoGravity();
        this.wasNoAi = victim instanceof Mob mob && mob.isNoAi();
        this.spot = FinishPlace.Spot.beside(victim.getBbWidth(), victim.getBbHeight(), 1);
        if (!isDead) {
            still();
        }
    }

    private void still() {
        victim.setHealth(1.0F);
        victim.stopRiding();
        victim.ejectPassengers();
        victim.clearFire();
        // Held in a portal it would leave by it, frozen.
        victim.setPortalCooldown(Grip.HOST.total() + 20);
        if (victim instanceof Mob mob) {
            mob.setNoAi(true);
        }
        HeldEntityService.hold(victim, victim.position(), Grip.HOST.climax() + 20, true, wielder, KinesisService.HOLD_TAG);
    }

    void stand(FinishPlace.Spot at) {
        spot = at;
    }

    FinishPlace.Spot spot() {
        return spot;
    }

    boolean isOver() {
        return over;
    }

    boolean isKilling() {
        return killing;
    }

    /** Once a tick until it is over: {@code isTime} for the death. */
    void tick(int age, boolean isTime) {
        if (over) {
            return;
        }
        if (!victim.isAlive() || victim.level() != level) {
            lost();
        } else if (isTime) {
            kill();
        } else {
            carry(age);
        }
    }

    /** Gone from under the hands: dead already, unloaded, or carried to another level, where its like must not stand frozen. */
    private void lost() {
        boolean isElsewhere = victim.getRemovalReason() == Entity.RemovalReason.CHANGED_DIMENSION;
        if (isElsewhere) {
            for (ServerLevel other : level.getServer().getAllLevels()) {
                if (other.getEntity(victim.getUUID()) instanceof Mob mob) {
                    mob.setNoAi(wasNoAi);
                    mob.setNoGravity(wasNoGravity);
                }
            }
        }
        close(isElsewhere);
    }

    private void carry(int age) {
        Vec3 feet = spot.isThere() ? from.add(0.0D, spot.rise(), 0.0D) : FinishPlace.feet(wielder, victim.getBbWidth(), victim.getBbHeight(), spot);
        if (!spot.isThere() && feet.distanceToSqr(victim.position()) > LEASH_SQR || !KinesisService.within(level, feet)) {
            kill();
            return;
        }
        if (victim instanceof Mob mob && !mob.isNoAi()) {
            // What had stilled it before is over, and is not to come back when this is.
            wasNoAi = false;
            mob.setNoAi(true);
        }
        HeldEntityService.Hold hold = HeldEntityService.get(victim);
        if (hold == null) {
            hold = HeldEntityService.hold(victim, victim.position(), 20, true, wielder, KinesisService.HOLD_TAG);
        }
        double u = Math.min(1.0D, age / PULL_TICKS);
        hold.position = from.lerp(feet, u * u * (3.0D - 2.0D * u));
        hold.remaining = 20;
    }

    /** The death that was put off, dealt. */
    void kill() {
        if (over) {
            return;
        }
        killing = true;
        letGo();
        ResourceLocation previous = Apex.beginAttribution(way.skill());
        try {
            victim.invulnerableTime = 0;
            victim.setLastHurtByPlayer(wielder);
            victim.setLastHurtByMob(wielder);
            victim.setHealth(0.0F);
            victim.die(source);
        } finally {
            Apex.endAttribution(previous);
            // Whatever a listener threw, nobody is left waiting on this.
            close(!victim.isDeadOrDying());
        }
        if (victim.isDeadOrDying() && victim instanceof Mob) {
            // It has come apart: there is no body left to fall over.
            victim.remove(Entity.RemovalReason.KILLED);
        }
    }

    private void letGo() {
        if (hasLetGo) {
            return;
        }
        hasLetGo = true;
        HeldEntityService.release(victim);
        victim.setNoGravity(wasNoGravity);
        if (victim instanceof Mob mob) {
            mob.setNoAi(wasNoAi);
        }
    }

    void close(boolean isSpared) {
        if (over) {
            return;
        }
        over = true;
        FinishService.forget(this);
        letGo();
        FinishService.send(level, victim.position(), new FinisherEndPayload(victim.getId(), isSpared));
    }

    /** The finisher is over, whatever has become of this. */
    void end() {
        if (over) {
            return;
        }
        if (victim.isAlive() && victim.level() == level) {
            kill();
        } else {
            lost();
        }
    }
}
