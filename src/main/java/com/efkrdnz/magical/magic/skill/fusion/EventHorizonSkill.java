package com.efkrdnz.magical.magic.skill.fusion;

import com.efkrdnz.magical.entity.apex.EventHorizonEntity;
import com.efkrdnz.magical.entity.fx.SpellBehavior;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.EventHorizon;
import com.efkrdnz.magical.magic.cast.CastContext;
import com.efkrdnz.magical.magic.cast.CastResult;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.cast.TuningView;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.skill.SkillModule;
import com.efkrdnz.magical.magic.visual.CircleAnchor;
import com.efkrdnz.magical.magic.visual.CircleScript;
import com.efkrdnz.magical.magic.visual.ColorRole;
import com.efkrdnz.magical.magic.visual.CoreKind;
import com.efkrdnz.magical.magic.visual.EmblemId;
import com.efkrdnz.magical.magic.visual.FxKinds;
import com.efkrdnz.magical.magic.visual.GlyphKind;
import com.efkrdnz.magical.magic.visual.SchoolMaterial;
import com.efkrdnz.magical.magic.visual.Silhouette;
import com.efkrdnz.magical.magic.visual.SpinSignature;
import com.efkrdnz.magical.magic.visual.VisualProfile;
import com.efkrdnz.magical.magic.visual.name.SkillNameStyle;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * MAGIC ORIGINATOR (fallen_firmament + diaspora) - Tier 5. A black core where down stops being down:
 * aimed at a block within 96 it hangs two off the face, eats a crater and strips the land out to its
 * reach; aimed at nothing it hangs 64 along the look and lifts everything to it. The whole cast is {@link EventHorizonEntity}; this module is its
 * aim, its refusal and the flight of the masses it swallows, which are child effects of this skill
 * drawn by the {@code block_mass} painter.
 */
public final class EventHorizonSkill implements SkillModule {

    /** Where the core hangs, and whether it was aimed at the ground. */
    public record Core(Vec3 position, boolean grounded) {}

    @Override
    public MagicSkillDefinition definition() {
        return MagicContent.EVENT_HORIZON;
    }

    /**
     * The core under the crosshair, within 96: two off the face of a block, or 64 along the look when
     * the crosshair is on nothing. Null - and the caster told why - for a point nearer than 16.
     */
    public static Core coreFor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        BlockHitResult block = level.clip(new ClipContext(eye, eye.add(look.scale(EventHorizon.RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Core core;
        if (block.getType() == HitResult.Type.BLOCK) {
            Direction face = block.getDirection();
            Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
            core = new Core(block.getLocation().add(normal.scale(EventHorizon.GROUND_LIFT)), true);
        } else {
            core = new Core(eye.add(look.scale(EventHorizon.AIR_DISTANCE)), false);
        }
        return core;
    }

    @Override
    public SkillCastHandler handler() {
        return new SkillCastHandler() {
            @Override
            public TuningView tuning() {
                // a catastrophe tunes its force, its tempo, its reach and its price; duration would
                // only lengthen the server's bill, so it is not offered
                return new TuningView(true, true, true, false, true, "screen.magical.tuning.implosion",
                        "screen.magical.tuning.pull", "screen.magical.tuning.well_radius", null, "screen.magical.tuning.mana_mercy");
            }

            @Override
            public CastResult cast(CastContext ctx) {
                ServerPlayer player = ctx.player();
                Core core = player == null ? null : coreFor(player);
                if (core == null) {
                    return CastResult.FAILED;
                }
                EventHorizonEntity well = EventHorizonEntity.create(player, ctx.stats(), core.position(), core.grounded());
                if (well == null) {
                    return CastResult.FAILED;
                }
                ServerLevel level = ctx.level();
                level.addFreshEntity(well);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 2.0F, 0.4F);
                return CastResult.SUCCESS;
            }

            @Override
            public boolean refuses(ServerPlayer player, boolean sneak) {
                return !ApexService.admit(player, definition()) || coreFor(player) == null;
            }

            @Override
            public double aimRange() {
                return EventHorizon.RANGE;
            }

            @Override
            public double aimTolerance() {
                return 0.0D;
            }
        };
    }

    /** A mass of swallowed blocks: it falls into the core along a curve that speeds up, spinning harder as it goes. */
    @Override
    public SpellBehavior behavior() {
        return entity -> {
            if ((entity.mode() & 2) == 0) {
                entity.finish();
                return;
            }
            var data = entity.serverData();
            Vec3 from = new Vec3(data.getDouble("Fx"), data.getDouble("Fy"), data.getDouble("Fz"));
            Vec3 core = new Vec3(data.getDouble("Cx"), data.getDouble("Cy"), data.getDouble("Cz"));
            double f = Math.min(1.0D, (entity.tickCount + 1) / (double) EventHorizon.MASS_FLIGHT);
            double eased = f * f;
            Vec3 at = from.lerp(core, eased);
            entity.setPos(at.x, at.y, at.z);
            if (entity.tickCount % 4 == 0) {
                PrimordialService.spin(entity, (float) (6.0D + 30.0D * eased));
            }
            if (f >= 1.0D) {
                PrimordialService.drop(entity);
                entity.finish();
            }
        };
    }

    @Override
    public VisualProfile.Builder profile() {
        return VisualProfile.builder(definition())
                .material(SchoolMaterial.VOID)
                .palette(3)
                .circle(CircleScript.of(SchoolMaterial.VOID).emblem(EmblemId.EVENT_HORIZON).frame(14)
                        .band(GlyphKind.SOLID_RING, 1, ColorRole.INK).band(GlyphKind.TICK_BAND, 48, ColorRole.DIM)
                        .band(GlyphKind.WAVE_BAND, 8, ColorRole.HOT)
                        .core(CoreKind.VOID_PIT).spin(SpinSignature.COUNTER_SLOW))
                .anchor(CircleAnchor.NONE)
                .silhouette(Silhouette.custom("block_mass", 2.0F))
                .impact(FxKinds.Mark.SPIRAL_DRAIN, FxKinds.Smoke.DUST, FxKinds.Overlay.IRIS_CLOSE)
                .nameStyle(SkillNameStyle.corrupted(0xC9A6FF, 0xC4B0FF, 5, 0.25F));
    }
}
