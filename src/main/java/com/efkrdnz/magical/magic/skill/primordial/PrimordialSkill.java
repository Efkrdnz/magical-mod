package com.efkrdnz.magical.magic.skill.primordial;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.*;
import com.efkrdnz.magical.magic.apex.ApexAim;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.cast.*;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.PrimordialUnnaming;
import com.efkrdnz.magical.magic.skill.SkillModule;
import com.efkrdnz.magical.magic.visual.VisualProfile;
import com.efkrdnz.magical.magic.visual.*;
import com.efkrdnz.magical.magic.visual.name.SkillNameStyle;
import com.efkrdnz.magical.magic.visual.name.SkillNames;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Primordial pays its own currency after admission and aim have both succeeded. */
public final class PrimordialSkill implements SkillModule {
    private final MagicSkillDefinition definition;
    private final PrimordialRules.Kind kind;
    public PrimordialSkill(MagicSkillDefinition definition, PrimordialRules.Kind kind) { this.definition = definition; this.kind = kind; }
    @Override public MagicSkillDefinition definition() { return definition; }
    @Override public VisualProfile.Builder profile() {
        int index = kind.ordinal();
        EmblemId emblem = switch (kind) {
            case DOOM -> EmblemId.DOOM;
            case GENESIS -> EmblemId.GENESIS;
            case DAWN -> EmblemId.DAWN;
            case SUNDER -> EmblemId.SUNDER;
            case THE_DEEP -> EmblemId.THE_DEEP;
            case BEFORE -> EmblemId.BEFORE;
        };
        int[] colors = {0xD7B3D5, 0xB8E6BC, 0xFFE3A3, 0xBDD3F0, 0xA7D7E9, 0xD8D8CF};
        return VisualProfile.builder(definition)
                .material(SchoolMaterial.PRIMORDIAL).palette(index)
                .circle(CircleScript.of(SchoolMaterial.PRIMORDIAL).emblem(emblem).frame(17 + index)
                        .band(GlyphKind.SOLID_RING, 2 + index, ColorRole.INK)
                        .band(GlyphKind.DASHED_RING, 7 + index, ColorRole.DIM)
                        .band(GlyphKind.WAVE_BAND, 11 + index, ColorRole.HOT)
                        .core(CoreKind.RIPPLE).spin(SpinSignature.SLOW))
                .anchor(CircleAnchor.NONE)
                .silhouette(Silhouette.custom("apex_none", 1.0F))
                .impact(FxKinds.Mark.CRACK_WEB, FxKinds.Smoke.DUST, FxKinds.Overlay.VIGNETTE)
                .nameStyle(SkillNameStyle.primordial(colors[index], colors[(index + 3) % colors.length], 103 + index * 19));
    }
    @Override public SkillCastHandler handler() {
        return new SkillCastHandler() {
            @Override public boolean selfManaged() { return true; }
            @Override public TuningView tuning() { return TuningView.DEFAULT; }
            @Override public CastResult cast(CastContext context) {
                ServerPlayer player = context.player();
                if (player == null || PrimordialUnnaming.blocks(player) || !ApexService.admit(player, definition)) return CastResult.FAILED;
                PlayerMagicState state = context.state();
                int cost = PrimordialRules.manaCost(state.maxMana(), context.stats().tuning().efficiency());
                if (state.mana() < cost) {
                    MagicCastingService.refuseForMana(player, state, cost);
                    return CastResult.FAILED;
                }
                Vec3 point = ApexAim.groundPoint(player, 160);
                if (point == null) return CastResult.FAILED;
                PrimordialEntity entity = PrimordialEntity.create(player, definition, kind, context.stats(), point, state.perkFor(definition.id()), false);
                if (entity == null) return CastResult.FAILED;
                player.serverLevel().addFreshEntity(entity);
                state.spendMana(cost);
                state.setSkillCooldown(definition.id(), context.stats().cooldownTicks());
                state.sync(player);
                Component omen = Component.translatable("message.magical.primordial.omen", SkillNames.chat(definition));
                for (ServerPlayer witness : player.serverLevel().players()) witness.displayClientMessage(omen, false);
                return CastResult.HANDLED;
            }
        };
    }
}
