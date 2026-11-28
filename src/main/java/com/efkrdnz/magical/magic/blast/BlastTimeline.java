package com.efkrdnz.magical.magic.blast;

/**
 * When each layer of a blast happens, as pure functions of how big it looks and how long ago the
 * bang was. The server reads {@link #chargeTicks()} and {@link #lifeTicks()} to know when to burst
 * and when to go; the renderer reads everything else at a fractional age, so nothing is synced but
 * the spec.
 *
 * <p>Ages are ticks after the bang: negative during an implosion's charge. Bigger blasts are slower
 * by {@link #tempo()}, the square root of their size, the way a real fireball's time scales with
 * the cube root of its yield - slower than its size, or a big one looks like a small one filmed
 * close.
 */
public record BlastTimeline(float visualSize, int chargeTicks, BlastSignature signature) {
    /** A blast this many blocks across looks as quick as a vanilla one. */
    private static final float BASE_SIZE = 2.0F;
    /** Ticks after a collapse snaps shut before the blast is gone. */
    private static final int AFTER_SNAP = 24;

    public BlastTimeline {
        if (signature == null) {
            signature = BlastSignature.PLAIN;
        }
    }

    /** A plain front with no sequence of its own. */
    public BlastTimeline(float visualSize, int chargeTicks) {
        this(visualSize, chargeTicks, BlastSignature.PLAIN);
    }

    public static BlastTimeline of(BlastSpec spec) {
        return new BlastTimeline(spec.visualSize(), BlastNature.of(spec.attribute()).chargeTicks(), BlastSignature.of(spec.attribute()));
    }

    /** How much slower than a two-block blast this one runs. */
    public float tempo() {
        return clamp((float) Math.sqrt(visualSize / BASE_SIZE), 0.6F, 3.2F);
    }

    /** Ticks from the bang to the last wisp of smoke, every phase of the sequence included. */
    public int lifeTicks() {
        if (collapses()) {
            return snapAge() + AFTER_SNAP;
        }
        return Math.round(34.0F + 22.0F * tempo()) + lingerLength();
    }

    // ---- the sequence ----

    /** How far the damage front has run, for a functional radius {@code radius}: it keeps time with the drawn shock. */
    public float frontRadius(float age, float radius) {
        if (age < 0.0F) {
            return 0.0F;
        }
        return radius * easeOut(clamp(age / shockTicks(), 0.0F, 1.0F));
    }

    /** Whether the front has finished its run. */
    public boolean frontDone(float age) {
        return age >= shockTicks();
    }

    public int afterwindLength() {
        return Math.round(signature.afterwindTicks() * tempo());
    }

    /** The inward draw after the front: 0 outside its window, swelling to 1 and dying away. */
    public float afterwind(float age) {
        int length = afterwindLength();
        if (length <= 0 || age < shockTicks()) {
            return 0.0F;
        }
        float k = (age - shockTicks()) / length;
        if (k >= 1.0F) {
            return 0.0F;
        }
        return smooth(Math.min(1.0F, k * 4.0F)) * smooth(1.0F - k);
    }

    public boolean collapses() {
        return signature.collapseTicks() > 0;
    }

    /** When the collapse begins: once the cloud has bloomed out. */
    public int collapseStart() {
        return Math.round(expandTicks() * 1.6F + 4.0F);
    }

    public int collapseLength() {
        return Math.round(signature.collapseTicks() * tempo());
    }

    /** The tick the collapse snaps shut; a blast that does not collapse never snaps. */
    public int snapAge() {
        return collapses() ? collapseStart() + collapseLength() : Integer.MAX_VALUE;
    }

    /** 0 before the collapse, rising to 1 at the snap. */
    public float collapse(float age) {
        if (!collapses() || age <= collapseStart()) {
            return 0.0F;
        }
        return clamp((age - collapseStart()) / collapseLength(), 0.0F, 1.0F);
    }

    /** The flash of the snap: full at it, gone a few ticks after. */
    public float snap(float age) {
        if (!collapses() || age < snapAge()) {
            return 0.0F;
        }
        float left = 1.0F - (age - snapAge()) / (4.0F + 2.0F * tempo());
        return left <= 0.0F ? 0.0F : left * left;
    }

    public int lingerLength() {
        return Math.round(signature.lingerTicks() * tempo());
    }

    /** Whether a lingering cloud is still biting at this age. */
    public boolean lingering(float age) {
        return lingerLength() > 0 && age >= shockTicks() && age < shockTicks() + lingerLength();
    }

    /** Ticks the entity lives in all: the charge and the life. */
    public int totalTicks() {
        return chargeTicks + lifeTicks();
    }

    /** 0 when the charge begins, 1 at the bang; 1 for a blast with no charge. */
    public float charge(float age) {
        if (chargeTicks <= 0) {
            return 1.0F;
        }
        return clamp(1.0F + age / chargeTicks, 0.0F, 1.0F);
    }

    // ---- the flash ----

    public float flashTicks() {
        return 3.0F + 1.5F * tempo();
    }

    /** The white flash: full at the bang and gone in a few ticks. */
    public float flash(float age) {
        if (age < 0.0F) {
            return 0.0F;
        }
        float left = 1.0F - age / flashTicks();
        return left <= 0.0F ? 0.0F : left * left;
    }

    // ---- the fireball ----

    public float expandTicks() {
        return 3.5F + 3.0F * tempo();
    }

    /** The fireball's radius: a quarter of its size at the bang, all of it by the end of the expansion, then a slow swell. */
    public float fireballRadius(float age) {
        if (age < 0.0F) {
            return 0.0F;
        }
        float out = easeOutExpo(age / expandTicks());
        float swell = 1.0F + 0.18F * clamp(age / lifeTicks(), 0.0F, 1.0F);
        return visualSize * (0.22F + 0.78F * out) * swell;
    }

    /** 1 white-hot at the bang, falling toward 0 as it cools to smoke. */
    public float heat(float age) {
        if (age < 0.0F) {
            return 1.0F;
        }
        return (float) Math.exp(-age / (4.0F + 5.0F * tempo()));
    }

    /** How much of the fireball is still light: whole until it has cooled, gone by a third of its life. */
    public float fireballFade(float age) {
        if (age < 0.0F) {
            return 0.0F;
        }
        float holds = 6.0F + 6.0F * tempo();
        float gone = holds + 8.0F + 8.0F * tempo();
        if (age <= holds) {
            return 1.0F;
        }
        return smooth(1.0F - (age - holds) / (gone - holds));
    }

    // ---- the shock ----

    public float shockTicks() {
        return 5.0F + 4.0F * tempo();
    }

    /** The shock front's radius: out to well past the fireball, fast, then gone. */
    public float shockRadius(float age) {
        if (age < 0.0F) {
            return 0.0F;
        }
        return visualSize * 2.6F * easeOut(clamp(age / shockTicks(), 0.0F, 1.0F));
    }

    public float shockFade(float age) {
        if (age < 0.0F || age > shockTicks()) {
            return 0.0F;
        }
        return smooth(1.0F - age / shockTicks());
    }

    public float groundTicks() {
        return 10.0F + 8.0F * tempo();
    }

    /** The dust ring running out along the ground. */
    public float groundRadius(float age) {
        if (age < 0.0F) {
            return 0.0F;
        }
        return visualSize * 3.2F * easeOut(clamp(age / groundTicks(), 0.0F, 1.0F));
    }

    public float groundFade(float age) {
        if (age < 0.0F || age > groundTicks()) {
            return 0.0F;
        }
        float k = age / groundTicks();
        return smooth(Math.min(1.0F, k * 6.0F)) * smooth(1.0F - k);
    }

    // ---- the smoke ----

    /** 0 before the smoke, rising to 1 as the fireball gives way to it, then thinning out. */
    public float smoke(float age) {
        if (age < 1.0F) {
            return 0.0F;
        }
        float in = smooth(clamp((age - 1.0F) / (expandTicks() * 1.5F), 0.0F, 1.0F));
        if (collapses()) {
            // Thick until it is swallowed: gone by the snap.
            return in * smooth(clamp((snapAge() - age) / (collapseLength() * 0.25F), 0.0F, 1.0F));
        }
        float hold = shockTicks() + lingerLength();
        float tail = lifeTicks() - hold;
        float out = smooth(clamp((lifeTicks() - age) / Math.max(1.0F, Math.min(tail, lifeTicks() * 0.45F)), 0.0F, 1.0F));
        return in * out;
    }

    /** How far the cloud has risen, in blocks. */
    public float rise(float age) {
        if (age <= 0.0F || collapses()) {
            return 0.0F;
        }
        float k = clamp(age / lifeTicks(), 0.0F, 1.0F);
        return visualSize * 1.6F * (1.0F - (1.0F - k) * (1.0F - k));
    }

    /** How far the drawing can reach from the centre at the worst moment, for culling. */
    public float reach() {
        return visualSize * 3.4F + 1.0F;
    }

    /** The reach a lingering or collapsing cloud may hold, in blocks: its bloom and its drift. */
    public float cloudRadius(float age) {
        float k = clamp(age / Math.max(1.0F, expandTicks() * 2.0F), 0.0F, 1.0F);
        return visualSize * (0.8F + 1.2F * easeOut(k));
    }

    // ---- curves ----

    static float easeOut(float k) {
        float x = 1.0F - clamp(k, 0.0F, 1.0F);
        return 1.0F - x * x * x;
    }

    static float easeOutExpo(float k) {
        float x = clamp(k, 0.0F, 1.0F);
        return x >= 1.0F ? 1.0F : 1.0F - (float) Math.pow(2.0D, -9.0D * x);
    }

    static float smooth(float k) {
        float x = clamp(k, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }
}
