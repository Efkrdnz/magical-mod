package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.entity.verse.VerseBodySpawner;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.incantation.Incantation;
import com.efkrdnz.magical.magic.incantation.LevelReciteWorld;
import com.efkrdnz.magical.magic.incantation.ProjectilePlan;
import com.efkrdnz.magical.magic.incantation.RecitePlan;
import com.efkrdnz.magical.magic.incantation.ReciteSession;
import com.efkrdnz.magical.magic.incantation.Reciter;
import com.efkrdnz.magical.magic.incantation.ShotPlan;
import com.efkrdnz.magical.magic.incantation.ShotState;
import com.efkrdnz.magical.magic.incantation.VerseContent;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What a caster does when charge reaches it. The slot was the price: no mana is asked. */
final class InscriptionCast {
    static final double NEAREST_REACH = 16.0D;
    static final int LEAST_REST = 10;
    /** Every verse an item casts is the base magic's: it is nobody's skill. */
    private static final ResourceLocation SKILL = MagicContent.INCANTATION_1.id();

    /** Whether it was cast, and how many ticks its caster rests. */
    record Cast(boolean done, int rest) {
    }

    private InscriptionCast() {
    }

    /** Whether nothing may leave for this caster now. */
    static boolean mute(Site site, Part caster) {
        Spell spell = caster.spell();
        if (spell == null || spell.isEmpty() || site.holdsFire()) {
            return true;
        }
        if (spell.at() == Spell.At.NEAREST && site.nearest(site.reach()) == null) {
            return true;
        }
        if (spell.kind() == Spell.Kind.SKILL) {
            return !site.loose() && InscriptionSkill.mute(site.owner(), spell);
        }
        return line(spell) == null;
    }

    static Cast fire(Site site, Part caster, int turns) {
        Spell spell = caster.spell();
        if (spell == null || spell.isEmpty()) {
            return new Cast(false, LEAST_REST);
        }
        Vec3 origin = origin(site, spell.from());
        if (spell.kind() == Spell.Kind.SKILL) {
            if (site.loose()) {
                // It wants somebody to be cast by: here it goes up in smoke, and the slot with it.
                InscriptionFx.fizzle(site.level(), site.end());
                return new Cast(true, LEAST_REST);
            }
            return InscriptionSkill.fire(site.owner(), spell, aim(site, site.owner().getEyePosition(), spell.at()), turns);
        }
        return verses(site, spell, caster.value(), turns, origin);
    }

    private static Cast verses(Site site, Spell spell, int level, int turns, Vec3 origin) {
        Incantation line = line(spell);
        if (line == null) {
            return new Cast(false, LEAST_REST);
        }
        ServerPlayer owner = site.owner();
        PlayerMagicState state = owner.getData(MagicalAttachments.MAGIC_STATE);
        ReciteSession session = ReciteSession.of(line, VerseContent.CATALOGUE);
        RecitePlan plan = Reciter.recite(session, line.breath(), SlotLevels.mana(level), 1.0D, new LevelReciteWorld(owner, state, -1));
        ShotPlan shot = turns > 0 ? held(plan.root(), Reading.holds(turns)) : plan.root();
        VerseBodySpawner.spawn(site.level(), owner, shot, origin, aim(site, origin, spell.at()), SKILL);
        return new Cast(true, Math.max(LEAST_REST, plan.cooldownTicks()));
    }

    /** The same shot with everything in it that stands standing so many times as long. */
    static ShotPlan held(ShotPlan shot, float times) {
        List<ProjectilePlan> bodies = new ArrayList<>();
        for (ProjectilePlan body : shot.bodies()) {
            ShotState stamped = body.stamped().copy();
            stamped.hold(times);
            bodies.add(new ProjectilePlan(body.prototype(), body.verse(), stamped, body.payloadKind(), body.fuseTicks(),
                    body.hasPayload() ? held(body.payload(), times) : null));
        }
        return new ShotPlan(bodies, shot.state());
    }

    private static Incantation line(Spell spell) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (String raw : spell.ids()) {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id == null || VerseContent.CATALOGUE.get(id) == null) {
                return null;
            }
            ids.add(id);
        }
        Incantation line = new Incantation();
        return ids.isEmpty() || !line.write(ids, ids.size(), VerseContent.CATALOGUE) ? null : line;
    }

    /** What nobody holds has neither eyes nor feet. */
    private static Vec3 origin(Site site, Spell.From from) {
        ServerPlayer owner = site.owner();
        if (site.loose()) {
            return site.at();
        }
        return switch (from) {
            case PLATE -> clear(owner, site.at());
            case EYES -> owner.getEyePosition().add(owner.getLookAngle().scale(0.4D)).add(0.0D, -0.1D, 0.0D);
            case FEET -> owner.position().add(0.0D, 0.1D, 0.0D);
        };
    }

    /** Not through a wall that is nearer than the plate. */
    private static Vec3 clear(ServerPlayer holder, Vec3 plate) {
        Vec3 eyes = holder.getEyePosition();
        BlockHitResult wall = holder.level().clip(new ClipContext(eyes, plate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, holder));
        return wall.getType() == HitResult.Type.MISS ? plate : eyes.lerp(wall.getLocation(), 0.8D);
    }

    private static Vec3 aim(Site site, Vec3 origin, Spell.At at) {
        return switch (at) {
            case LOOK, TRAVEL -> site.look(origin);
            case STRUCK -> toward(site, origin, site.struck());
            case STRIKER -> toward(site, origin, site.striker());
            case NEAREST -> toward(site, origin, site.nearest(site.reach()));
            case SELF -> new Vec3(0.0D, -1.0D, 0.0D);
            case UP -> new Vec3(0.0D, 1.0D, 0.0D);
        };
    }

    private static Vec3 toward(Site site, Vec3 origin, LivingEntity target) {
        if (target == null || !target.isAlive() || target.level() != site.level()) {
            return site.look(origin);
        }
        Vec3 way = target.getBoundingBox().getCenter().subtract(origin);
        return way.lengthSqr() < 1.0E-4D ? site.look(origin) : way.normalize();
    }
}
