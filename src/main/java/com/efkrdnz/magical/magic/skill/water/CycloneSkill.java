package com.efkrdnz.magical.magic.skill.water;

import com.efkrdnz.magical.entity.apex.CycloneEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.Cyclone;
import com.efkrdnz.magical.magic.cast.CastContext;
import com.efkrdnz.magical.magic.cast.CastResult;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.cast.TuningView;
import com.efkrdnz.magical.magic.primordial.CycloneFeed;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.primordial.StormElement;
import com.efkrdnz.magical.magic.skill.SkillModule;
import com.efkrdnz.magical.magic.visual.Accent;
import com.efkrdnz.magical.magic.visual.CircleAnchor;
import com.efkrdnz.magical.magic.visual.CircleScript;
import com.efkrdnz.magical.magic.visual.ColorRole;
import com.efkrdnz.magical.magic.visual.CoreKind;
import com.efkrdnz.magical.magic.visual.EmblemId;
import com.efkrdnz.magical.magic.visual.FxKinds;
import com.efkrdnz.magical.magic.visual.GlyphKind;
import com.efkrdnz.magical.magic.visual.ProfileCues;
import com.efkrdnz.magical.magic.visual.ReleaseMode;
import com.efkrdnz.magical.magic.visual.SchoolMaterial;
import com.efkrdnz.magical.magic.visual.Silhouette;
import com.efkrdnz.magical.magic.visual.SpinSignature;
import com.efkrdnz.magical.magic.visual.StampId;
import com.efkrdnz.magical.magic.visual.VisualProfile;
import com.efkrdnz.magical.magic.visual.name.SkillNameStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * WATER Tier 5 (fusion of Heaven's Gaze and Rip Current) - a held tornado.
 *
 * <p>Hold the key and the storm forms where you aim; let go before it touches down and it unravels,
 * leaving a short cooldown. Once formed it towers to the top of the world and goes where you look,
 * wearing every block near it away (no roof is shelter) and throwing the debris back down far around
 * it. It pulls bodies in, lifts and flings them, and eats spells: the caster's own projectile spells
 * feed it their element and make it crueller, never bigger; anybody else's are dispelled with a
 * clash, and so is any arrow the caster did not loose. The land colours a calm storm - lava makes
 * it Ember, water Tide. The whole cast is {@link CycloneEntity}; numbers are {@link Cyclone}.
 */
public final class CycloneSkill implements SkillModule {

    @Override
    public MagicSkillDefinition definition() {
        return MagicContent.CYCLONE;
    }

    /**
     * The foot under the crosshair, within {@link Cyclone#AIM_RANGE}: the ground below the block it
     * meets, or below the end of the ray. Null when there is no ground there.
     */
    public static Vec3 aimFoot(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().normalize().scale(Cyclone.AIM_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        Vec3 at = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end;
        BlockPos floor = PrimordialService.floor(level, at, 3, 128);
        return floor == null ? null : Vec3.atBottomCenterOf(floor.above());
    }

    /** True, with the caster told why, when a storm cannot form where they aim. */
    private static boolean refused(ServerPlayer player) {
        if (player.level().dimension().equals(Level.NETHER)) {
            player.displayClientMessage(Component.translatable("message.magical.cyclone.no_sky"), true);
            return true;
        }
        Vec3 foot = aimFoot(player);
        if (foot == null) {
            player.displayClientMessage(Component.translatable("message.magical.cyclone.no_ground"), true);
            return true;
        }
        if (!PrimordialService.opensToSky(player.level(), BlockPos.containing(foot))) {
            player.displayClientMessage(Component.translatable("message.magical.cyclone.no_sky"), true);
            return true;
        }
        return false;
    }

    @Override
    public SkillCastHandler handler() {
        return new SkillCastHandler() {
            @Override
            public TuningView tuning() {
                // Power, Speed and mana; size and duration would only lengthen the server's bill
                return new TuningView(true, true, false, false, true, "screen.magical.tuning.storm_power",
                        "screen.magical.tuning.storm_speed", null, null, "screen.magical.tuning.mana_mercy");
            }

            @Override
            public boolean refuses(ServerPlayer player, boolean sneak) {
                return !ApexService.admit(player, definition()) || refused(player);
            }

            @Override
            public CastResult cast(CastContext ctx) {
                ServerPlayer player = ctx.player();
                Vec3 foot = player == null ? null : aimFoot(player);
                if (foot == null) {
                    return CastResult.FAILED;
                }
                CycloneEntity storm = CycloneEntity.create(player, ctx.stats(), foot);
                if (storm == null) {
                    return CastResult.FAILED;
                }
                ctx.level().addFreshEntity(storm);
                return CastResult.SUCCESS;
            }

            @Override
            public double aimRange() {
                return Cyclone.AIM_RANGE;
            }

            @Override
            public boolean aimDropsToGround() {
                return true;
            }

            @Override
            public boolean holdable() {
                return true;
            }
        };
    }

    /** What the land under a calm storm feeds it: lava Ember, water Tide. */
    public static StormElement ground(ServerLevel level, BlockPos at) {
        BlockState here = level.getBlockState(at);
        BlockState under = level.getBlockState(at.below());
        boolean lava = here.getFluidState().is(FluidTags.LAVA) || under.getFluidState().is(FluidTags.LAVA);
        boolean water = here.getFluidState().is(FluidTags.WATER) || under.getFluidState().is(FluidTags.WATER);
        return StormElement.ground(lava, water);
    }

    public static void tell(Entity owner, CycloneFeed.State state) {
        if (!(owner instanceof ServerPlayer player)) {
            return;
        }
        Component text = state.calm()
                ? Component.translatable("message.magical.cyclone.cleansed")
                : Component.translatable("message.magical.cyclone.fed",
                        Component.translatable(state.element().key()).withColor(state.element().color()),
                        "I".repeat(Math.max(1, state.stacks())));
        player.displayClientMessage(text.copy().withStyle(ChatFormatting.GRAY), true);
    }

    public static void fedCue(ServerLevel level, CycloneFeed.State state, Vec3 at) {
        level.sendParticles(matter(state.element()), at.x, at.y, at.z, 24, 0.6D, 0.6D, 0.6D, 0.12D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    /** The element's own matter, thrown on the server for the moments everybody should see. */
    public static ParticleOptions matter(StormElement element) {
        return switch (element) {
            case DUST -> ParticleTypes.DUST_PLUME;
            case EMBER -> ParticleTypes.FLAME;
            case TIDE -> ParticleTypes.SPLASH;
            case FROST -> ParticleTypes.SNOWFLAKE;
            case RADIANT -> ParticleTypes.END_ROD;
            case MAELSTROM -> ParticleTypes.REVERSE_PORTAL;
            case BLIGHT -> ParticleTypes.SQUID_INK;
            case CRIMSON -> new net.minecraft.core.particles.DustParticleOptions(StormElement.CRIMSON.color(), 1.2F);
            case ARCANE -> ParticleTypes.ENCHANT;
            case STEEL -> ParticleTypes.CRIT;
            case STONE -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
            case DEEP -> ParticleTypes.SCULK_SOUL;
        };
    }

    @Override
    public VisualProfile.Builder profile() {
        return VisualProfile.builder(definition())
                .material(SchoolMaterial.WATER)
                .accent(Accent.NONE)
                .holdable(true)
                .circle(CircleScript.of(SchoolMaterial.WATER).emblem(EmblemId.VORTEX).frame(14)
                        .band(GlyphKind.WAVE_BAND, 12, ColorRole.BRIGHT)
                        .band(GlyphKind.DASHED_RING, 1, ColorRole.INK)
                        .stamps(StampId.SPIRAL, 6).core(CoreKind.RIPPLE, ColorRole.HOT).spin(SpinSignature.COUNTER_FAST))
                .anchor(CircleAnchor.AIM_SURFACE)
                .silhouette(Silhouette.swarm(Silhouette.Form.HELIX, FxKinds.Smoke.MIST_WISP, 24, 3.0F, 9.0F).withRole(ColorRole.DIM))
                .release(ReleaseMode.LIFT, ProfileCues.FirstPersonPreset.CASTER_SURGE)
                .impact(FxKinds.Mark.VORTEX_SPIRAL, FxKinds.Smoke.MIST_WISP, FxKinds.Overlay.VIGNETTE)
                .nameStyle(SkillNameStyle.cycle(100, 0.06F).bold())
                .budget(3)
                .bounds(4.0F, 9.0F, 1.0F);
    }
}
