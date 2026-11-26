package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.ClientMagicState;
import com.efkrdnz.magical.client.text.SkillNameText;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService;
import com.efkrdnz.magical.network.KinesisStancePayload;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** The stances a rung has for hands that hold nothing. Taking one calls the hands out. */
record StancePage(int rung, List<HandStance> known) implements WheelPage {

    static StancePage of(int rung) {
        return new StancePage(rung, HandStance.known(KinesisService.bonds(ClientMagicState.get())));
    }

    static Component name(HandStance stance) {
        return Component.translatable("hud.magical.kinesis.stance." + stance.key());
    }

    @Override
    public int size() {
        return known.size();
    }

    @Override
    public int current() {
        return Math.max(0, known.indexOf(HandStance.pick(ClientMagicState.get().kinesisStance(), KinesisService.bonds(ClientMagicState.get()))));
    }

    @Override
    public ResourceLocation icon(int i) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "kinesis/stance_" + known.get(i).key());
    }

    @Override
    public Component name(int i) {
        return name(known.get(i));
    }

    @Override
    public boolean works(int i) {
        return true;
    }

    @Override
    public List<Line> lines(int i) {
        HandStance stance = known.get(i);
        String key = "hud.magical.kinesis.stance." + stance.key();
        Component second = switch (stance) {
            case BRAWL -> Component.translatable(key + ".2");
            case GUARD -> Component.translatable(key + ".2", MagicContent.TELEKINESIS_GUARD
                    .resolve(ClientMagicState.get().tuningFor(MagicContent.TELEKINESIS_GUARD.id())).manaCost());
            case SKY -> Component.translatable(key + ".2", skyPowers());
            case REND, REAP, RESOUND, SWORDHAND, PUPPETEER -> Component.translatable(key + ".2");
        };
        Component first = switch (stance) {
            case REND -> Component.translatable(key + ".1", CrackService.shatterMana(MagicContent.REND_CRACK
                    .resolve(ClientMagicState.get().tuningFor(MagicContent.REND_CRACK.id()))));
            case REAP -> Component.translatable(key + ".1", MagicContent.REAP_PULL
                    .resolve(ClientMagicState.get().tuningFor(MagicContent.REAP_PULL.id())).manaCost());
            case RESOUND -> Component.translatable(key + ".1", MagicContent.RESOUND_SNAP
                    .resolve(ClientMagicState.get().tuningFor(MagicContent.RESOUND_SNAP.id())).manaCost());
            case SWORDHAND -> Component.translatable(key + ".1", MagicContent.SWORDHAND_CUT
                    .resolve(ClientMagicState.get().tuningFor(MagicContent.SWORDHAND_CUT.id())).manaCost());
            case PUPPETEER -> Component.translatable(key + ".1", MagicContent.PUPPET_STRING
                    .resolve(ClientMagicState.get().tuningFor(MagicContent.PUPPET_STRING.id())).manaCost());
            default -> Component.translatable(key + ".1");
        };
        return List.of(new Line(first, true), new Line(second, true));
    }

    private Component skyPowers() {
        MutableComponent powers = SkillNameText.plain(MagicContent.TELEKINESIS_REPULSE).copy();
        for (MagicSkillDefinition skill : List.of(MagicContent.TELEKINESIS_STILLNESS, MagicContent.TELEKINESIS_ASCENSION)) {
            if (rung >= skill.tier()) {
                powers.append(", ").append(SkillNameText.plain(skill));
            }
        }
        return powers;
    }

    @Override
    public void choose(int i) {
        HandStance stance = known.get(i);
        ClientMagicState.get().setKinesisStance(stance.name());
        PacketDistributor.sendToServer(new KinesisStancePayload(stance.ordinal()));
    }
}
