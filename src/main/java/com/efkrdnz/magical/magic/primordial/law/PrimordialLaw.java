package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialTerrain;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/**
 * What one Primordial does once its omen is over: its rules on bodies, the ground it plans to change
 * and when, and how long it lingers. One instance per cast, on the server only; everything a client
 * needs to draw it comes from the cast's synced numbers through the skill's pure shape class.
 */
public abstract class PrimordialLaw {
    protected final PrimordialEntity cast;

    protected PrimordialLaw(PrimordialEntity cast) {
        this.cast = cast;
    }

    /** Ticks from the end of the omen to the end of the law. */
    public abstract int length();

    /** Ticks the cast lingers after its law, for what it leaves behind to fade. */
    public int aftermath() {
        return 100;
    }

    /** The box bodies are looked for in, around the cast. */
    public AABB reach() {
        double r = cast.radius() + 4.0D;
        return cast.getBoundingBox().inflate(r, r, r);
    }

    /** The law's first tick, after the omen. */
    public void begin(ServerLevel level) {}

    /** Every tick of the law and its aftermath; {@code age} counts from the end of the omen. */
    public abstract void tick(ServerLevel level, List<LivingEntity> bodies, int age);

    /**
     * The age at which the ground plan is fixed and built; by default as the law begins. A law may ask
     * for a negative age, inside the omen, to start ground work that is hidden under something the
     * clients already draw (Sunder's slab under its copy); it then gets {@link #prepareGround} and
     * {@link #omenTick} from that age on.
     */
    public int planAt() {
        return 0;
    }

    /** Reads what the plan is built over, once, just before it is planned; for a law that plans inside the omen. */
    public void prepareGround(ServerLevel level) {}

    /** Every omen tick from {@link #planAt} on, for a law whose ground starts moving before the omen ends. */
    public void omenTick(ServerLevel level, List<LivingEntity> bodies, int age) {}

    /**
     * Builds the ground plan, called on a worker thread: capture what it needs (centre, sizes) before
     * returning the supplier, and touch no level inside it. Nothing to change by default.
     */
    public Supplier<PrimordialEdits> planner(ServerLevel level) {
        return () -> PrimordialEdits.EMPTY;
    }

    /** The rule for {@code CUSTOM} cells, when the law plans any. */
    public PrimordialTerrain.Custom custom() {
        return (level, pos, standing, arg) -> null;
    }

    /**
     * What counts as still this cast's own when its borrowed ground is given back (a block a player
     * put there since is kept), or null for the default rule.
     */
    public java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> stillOurs() {
        return null;
    }

    /**
     * Whether a planned cell not yet written must still be written when the cast ends early (its
     * caster gone, the catastrophes cleared): true for ground that is in the air, which exists nowhere
     * but in the law. Everything else is simply never written. Nothing by default.
     */
    public boolean finishes(int payload, int age) {
        return false;
    }

    /** How many blocks the cast may change at most. */
    public int cap() {
        return 300_000;
    }
}
