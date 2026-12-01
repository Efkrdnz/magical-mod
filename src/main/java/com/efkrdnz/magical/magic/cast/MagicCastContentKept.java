package com.efkrdnz.magical.magic.cast;

import com.efkrdnz.magical.magic.GreedVaultService;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicPassiveContent;
import com.efkrdnz.magical.magic.SpaceAuthorityService;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.SpaceWalkerService;
import net.minecraft.network.chat.Component;

/** Handlers for the KEPT skills: thin wrappers over their existing services. */
public final class MagicCastContentKept {
    private MagicCastContentKept() {}

    public static void register() {
        SkillCastRegistry.register(MagicContent.VAULT_OF_AVARICE, SkillCastRegistry.selfManaged(ctx -> {
            if (!ctx.state().isPassiveEnabled(MagicPassiveContent.SIN_GREED.id())) {
                ctx.player().displayClientMessage(Component.translatable("message.magical.skill_locked"), true);
                return;
            }
            if (ctx.sneak() || ctx.player().isShiftKeyDown()) {
                GreedVaultService.depositAll(ctx.player());
            } else {
                GreedVaultService.open(ctx.player());
            }
        }));
        SkillCastRegistry.register(MagicContent.CREATE_SUBSPACE, SkillCastRegistry.selfManaged(ctx ->
                SpaceAuthorityService.createOrDismissSubspace(ctx.player(), ctx.state(), 0, ctx.player().isShiftKeyDown())));
        SkillCastRegistry.register(MagicContent.MANIPULATE_SPACE, SkillCastRegistry.holdHint("message.magical.space_hold_to_manipulate"));
        SkillCastRegistry.register(MagicContent.POCKET_DIMENSION, SkillCastRegistry.selfManaged(ctx -> SpacePocketService.cast(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.SPACE_WALKER, SkillCastRegistry.selfManaged(ctx -> {
            if (ctx.player().isShiftKeyDown()) {
                SpaceWalkerService.open(ctx.player());
            } else {
                SpaceWalkerService.blink(ctx.player());
            }
        }));
        SkillCastRegistry.register(MagicContent.SOVEREIGN_AEGIS, SkillCastRegistry.holdHint("message.magical.sovereign_aegis_hold"));
        SkillCastRegistry.register(MagicContent.GABRIEL, SkillCastRegistry.holdHint("message.magical.sovereign_aegis_hold"));
        SkillCastRegistry.register(MagicContent.JUDGEMENT, new SkillCastHandler() {
            @Override
            public CastResult cast(CastContext ctx) {
                return MagicCastingService.legacyJudgement(ctx.player(), ctx.stats()) ? CastResult.SUCCESS : CastResult.FAILED;
            }

            @Override
            public TuningView tuning() {
                return TuningView.NO_SPEED.labels("screen.magical.tuning.judgement_force", null,
                        "screen.magical.tuning.beam_radius", null);
            }
        });
        SkillCastRegistry.register(MagicContent.BLACK_FLAMES, SkillCastRegistry.holdHint("message.magical.black_flames_hold"));
        SkillCastRegistry.register(MagicContent.SPATIAL_ARSENAL, SkillCastRegistry.holdHint("message.magical.spatial_arsenal_hold"));
        SkillCastRegistry.register(MagicContent.SOUL_VOW, SkillCastRegistry.holdHint("message.magical.soul_vow_hold"));
        SkillCastRegistry.register(MagicContent.WEIGH, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.soul.WeighService.cast(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.SOULFIRE, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.soul.SoulfireService.cast(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.REQUIEM, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.soul.RequiemService.cast(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.SOUL_LANTERN, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.soul.LanternService.cast(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.TIDEBOUND, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.soul.TideboundService.cast(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.SOUL_SIGHT, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.soul.SoulSightService.toggle(ctx.player(), ctx.state())));
        // A press on Incantation k recites slot k. Self-managed: the service bills the verses it
        // read and sets the cooldown from the beat, so the registry's mana and cooldown never apply.
        SkillCastRegistry.register(MagicContent.INCANTATION_1, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.incantation.IncantationService.recite(ctx, 0)));
        SkillCastRegistry.register(MagicContent.INCANTATION_2, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.incantation.IncantationService.recite(ctx, 1)));
        SkillCastRegistry.register(MagicContent.INCANTATION_3, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.incantation.IncantationService.recite(ctx, 2)));
        SkillCastRegistry.register(MagicContent.INCANTATION_4, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.incantation.IncantationService.recite(ctx, 3)));
        // The Grimoire: a press opens the book. Self-managed, so opening it costs no mana and starts no cooldown.
        SkillCastRegistry.register(MagicContent.GRIMOIRE, SkillCastRegistry.selfManaged(ctx -> {
            if (ctx.player() != null) {
                com.efkrdnz.magical.network.MagicalNetwork.sendOpenGrimoire(ctx.player());
            }
        }));
        // The Authority of Chaos. Three presses and a hold, and all three presses are deliberately
        // tiny: Burden places one grain, the Last Grain places one more, and Criticality has no
        // damage of its own at all. Everything that happens afterwards comes out of the Pile.
        SkillCastRegistry.register(MagicContent.BURDEN, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.chaos.ChaosAuthorityService.burden(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.FRACTURE, SkillCastRegistry.holdHint("message.magical.fracture_hold"));
        SkillCastRegistry.register(MagicContent.LAST_GRAIN, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.chaos.ChaosAuthorityService.lastGrain(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.CRITICALITY, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.chaos.ChaosAuthorityService.criticality(ctx.player(), ctx.state())));
        // The Authority of Causality. The Board opens free and starts no cooldown, exactly as the
        // Grimoire does; the other four are self-managed because the service bills them itself.
        SkillCastRegistry.register(MagicContent.CAUSAL_BOARD, SkillCastRegistry.selfManaged(ctx -> {
            if (ctx.player() != null) {
                com.efkrdnz.magical.network.MagicalNetwork.sendOpenCausalBoard(ctx.player());
            }
        }));
        // The Mark is chosen off the bodies in reach, not taken off the crosshair: the press only
        // hints, and CausalAnchorOverlay sends the body the hold was released on.
        SkillCastRegistry.register(MagicContent.CAUSAL_ANCHOR,
                SkillCastRegistry.holdHint("message.magical.anchor_hold"));
        SkillCastRegistry.register(MagicContent.DECREE, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.causality.CausalityService.decree(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.RECOMPENSE, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.causality.CausalityService.recompense(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.SUSPEND, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.causality.CausalityService.suspend(ctx.player(), ctx.state())));
        // The Authority of Mind. Daydream is a client toggle (DaydreamInput owns the key), so the
        // server only ever sees it if that input is bypassed; the hint says what the skill is.
        SkillCastRegistry.register(MagicContent.DAYDREAM,
                SkillCastRegistry.holdHint("message.magical.daydream_hold"));
        SkillCastRegistry.register(MagicContent.UNVEIL, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.mind.MindService.unveil(ctx.player(), ctx.state())));
        // Insist is a hold: GenericHoldInput reports it and MindService's tick does the work, so the
        // press itself has nothing to do - and nothing to bill.
        SkillCastRegistry.register(MagicContent.INSIST, SkillCastRegistry.selfManaged(ctx -> {}));
        // Lull bills itself: a sneak into your own dream is free, a refusal costs nothing.
        // The Authority of Sound: the Score opens free, the Song bills itself, and the Riff is
        // a hold the server plays note by note (RiffService), so its press does nothing.
        SkillCastRegistry.register(MagicContent.SCORE, SkillCastRegistry.selfManaged(ctx -> com.efkrdnz.magical.magic.sound.SongService.openScore(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.SONG, SkillCastRegistry.selfManaged(ctx -> com.efkrdnz.magical.magic.sound.SongService.toggle(ctx.player(), ctx.state())));
        SkillCastRegistry.register(MagicContent.RIFF, SkillCastRegistry.selfManaged(ctx -> { }));
        SkillCastRegistry.register(MagicContent.LULL, SkillCastRegistry.selfManaged(ctx ->
                com.efkrdnz.magical.magic.mind.DreamService.lull(ctx.player(), ctx.state(), ctx.sneak())));
        // Circle Arsenal is hold/release like Gabriel and Black Flames: the press only hints.
        SkillCastRegistry.register(MagicContent.CIRCLE_ARSENAL, new SkillCastHandler() {
            @Override
            public CastResult cast(CastContext ctx) {
                ctx.player().displayClientMessage(Component.translatable("message.magical.circle_arsenal_hold"), true);
                return CastResult.HANDLED;
            }

            @Override
            public boolean holdGated() {
                return true;
            }

            @Override
            public String holdHintKey() {
                return "message.magical.circle_arsenal_hold";
            }

            @Override
            public TuningView tuning() {
                return TuningView.DEFAULT.labels("screen.magical.tuning.volley_force",
                        "screen.magical.tuning.firing_cadence", "screen.magical.tuning.domain_radius", null);
            }
        });
        SkillCastRegistry.register(MagicContent.FLARE_RING, new SkillCastHandler() {
            @Override
            public CastResult cast(CastContext ctx) {
                return MagicCastingService.legacyFlareRing(ctx.player(), ctx.stats());
            }
        });
        SkillCastRegistry.register(MagicContent.DIVINE_DIVIDER, new SkillCastHandler() {
            @Override
            public CastResult cast(CastContext ctx) {
                return MagicCastingService.legacyDivineDivider(ctx.player(), ctx.stats()) ? CastResult.SUCCESS : CastResult.FAILED;
            }

            @Override
            public MobCastProfile mob() {
                return MobCastProfile.attack(0.0F, 5.0F);
            }

            @Override
            public TuningView tuning() {
                return TuningView.DEFAULT.labels("screen.magical.tuning.cut_force",
                        "screen.magical.tuning.wind_drive", "screen.magical.tuning.blade_width", null);
            }
        });
        SkillCastRegistry.register(MagicContent.ABYSSAL_DISCHARGE, new SkillCastHandler() {
            @Override
            public CastResult cast(CastContext ctx) {
                return MagicCastingService.legacyAbyssalDischarge(ctx.player(), ctx.stats()) ? CastResult.SUCCESS : CastResult.FAILED;
            }

            @Override
            public MobCastProfile mob() {
                return MobCastProfile.attack(0.0F, 6.0F);
            }
        });
    }
}
