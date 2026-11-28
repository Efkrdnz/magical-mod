package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSchool;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.physics.SpaceMagic;
import com.efkrdnz.magical.magic.physics.SpellNature;
import com.efkrdnz.magical.magic.status.MagicStatus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.EnumSet;
import java.util.Set;

/**
 * The rules every floor beast follows that live outside its own class: its element is resisted and
 * its weakness bites ({@link #onIncomingDamage}), holds are shortened by rank ({@link #holdTicks},
 * asked by {@code MagicStatusService.apply}) and an Apex's spells go through wards ({@link
 * #pierces}, asked by {@code Apex.piercesProtection}).
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class FloorBeasts {
    /** What the design calls a hold: root, sleep, polymorph, exile, and their kin. */
    public static final Set<MagicStatus> HOLDS = EnumSet.of(MagicStatus.ROOTED, MagicStatus.IMMOVABLE,
            MagicStatus.ASLEEP, MagicStatus.POLYMORPHED, MagicStatus.EXILED, MagicStatus.PUPPETED,
            MagicStatus.SOULLESS, MagicStatus.FACING_PINNED, MagicStatus.COMPRESSED);

    private FloorBeasts() {
    }

    /** A hold on a beast, as its rank sits through it; 0 refuses it. Other statuses are untouched. */
    public static int holdTicks(LivingEntity target, MagicStatus status, int ticks) {
        if (target instanceof FloorBeast beast && HOLDS.contains(status)) {
            return beast.beastRank().holdTicks(ticks);
        }
        return ticks;
    }

    /** An Apex beast's lightning goes through a raised Ultimate Protection; its bite does not. */
    public static boolean pierces(DamageSource source) {
        return source != null && source.is(BeastDamageTypes.BEAST_LIGHTNING)
                && source.getEntity() instanceof FloorBeast beast && beast.beastRank().isApex();
    }

    /**
     * Whether a beast's spell may touch this body: no beast hurts another, nor anything on its side -
     * except across the arena, where two sides fight whatever they are ({@link BeastArena#foes}).
     */
    public static boolean mayHurt(Entity beast, Entity target) {
        return target instanceof LivingEntity && (!(target instanceof FloorBeast) || BeastArena.foes(beast, target))
                && com.efkrdnz.magical.magic.service.SkillTargets.isHostile(beast, target);
    }

    /** The natures of a hit, as far as a beast's element can tell: a skill's, vanilla fire and lightning, a body's. */
    public static int naturesOf(DamageSource source) {
        if (source.is(BeastDamageTypes.BEAST_LIGHTNING)) {
            return BeastDamageTypes.LIGHTNING_NATURES;
        }
        if (source.is(BeastDamageTypes.BEAST_FROST)) {
            return BeastDamageTypes.FROST_NATURES;
        }
        ResourceLocation skill = Apex.skillOf(source);
        if (skill != null) {
            int natures = SpaceMagic.natures(skill, "");
            if (natures != 0) {
                return natures;
            }
        }
        if (source.is(DamageTypeTags.IS_LIGHTNING)) {
            return SpellNature.PLASMA.bit();
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT);
        }
        if (source.is(DamageTypeTags.IS_FREEZING)) {
            return SpellNature.COLD.bit();
        }
        Entity direct = source.getDirectEntity();
        return direct != null && direct != source.getEntity() ? SpaceMagic.naturesOf(direct) : 0;
    }

    /**
     * Whether a hit is magic, as a beast's armour judges it: a skill's, a magic damage type, a beast's
     * lightning, or something a spell body threw. A blade, an arrow, a fall or a blast is not.
     */
    public static boolean isMagic(DamageSource source) {
        if (Apex.skillOf(source) != null || source.is(BeastDamageTypes.BEAST_LIGHTNING) || source.is(BeastDamageTypes.BEAST_FROST)
                || source.is(net.neoforged.neoforge.common.Tags.DamageTypes.IS_MAGIC)) {
            return true;
        }
        Entity direct = source.getDirectEntity();
        return direct instanceof com.efkrdnz.magical.entity.fx.SpellEffectEntity
                || direct instanceof BeastSpell && !(direct instanceof StoneRingEntity) && !(direct instanceof IronPlateEntity);
    }

    private static MagicSchool schoolOf(DamageSource source) {
        ResourceLocation skill = Apex.skillOf(source);
        MagicSkillDefinition definition = skill == null ? null : MagicContent.get(skill);
        return definition == null ? null : definition.school();
    }

    /** The share of a hit a beast of this rank takes. */
    public static double factor(FloorBeast beast, DamageSource source) {
        return beast.beastElement().factor(beast.beastRank(), naturesOf(source), schoolOf(source));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof FloorBeast beast) || event.getEntity().level().isClientSide()) {
            return;
        }
        if (beast.evades(event.getSource())) {
            event.setCanceled(true);
            return;
        }
        float armoured = beast.armour(event.getSource(), event.getAmount());
        if (armoured <= 0.0F) {
            event.setCanceled(true);
            return;
        }
        double factor = factor(beast, event.getSource());
        if (factor <= 0.0) {
            event.setCanceled(true);
            return;
        }
        if (factor != 1.0 || armoured != event.getAmount()) {
            event.setAmount((float) (armoured * factor));
        }
    }

    /** A rank's name, coloured for the rank (the Apex's in bold gold). */
    public static net.minecraft.network.chat.Component name(BeastRank rank, net.minecraft.network.chat.Component base) {
        return name(rank, com.efkrdnz.magical.beast.BeastAge.PRIME, base);
    }

    /**
     * "Grizzled Elder Thunderhorn Wolf": the age's word (none for a Prime), the rank's, the beast's,
     * all in the rank's colour, because the colour is the rank's reading.
     */
    public static net.minecraft.network.chat.Component name(BeastRank rank, com.efkrdnz.magical.beast.BeastAge age,
                                                             net.minecraft.network.chat.Component base) {
        net.minecraft.network.chat.Style style = net.minecraft.network.chat.Style.EMPTY
                .withColor(rank.nameColour()).withBold(rank.isApex());
        net.minecraft.network.chat.Component named = net.minecraft.network.chat.Component.translatable("beast.magical.named",
                net.minecraft.network.chat.Component.translatable(rank.langKey()), base);
        if (age.langKey() != null) {
            named = net.minecraft.network.chat.Component.translatable("beast.magical.named",
                    net.minecraft.network.chat.Component.translatable(age.langKey()), named);
        }
        return named.copy().withStyle(style);
    }
}
