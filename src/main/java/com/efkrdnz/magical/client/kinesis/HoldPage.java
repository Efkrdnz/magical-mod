package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.ClientMagicState;
import com.efkrdnz.magical.client.text.SkillNameText;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.kinesis.KinesisHold;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.network.KinesisChoosePayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Holds a rung has. Grey is a Hold that can do nothing with what is in the hand. */
record HoldPage(int rung, List<KinesisHold> known, InHand inHand) implements WheelPage {

    static HoldPage of(int rung) {
        return new HoldPage(rung, KinesisHold.known(KinesisService.bonds(ClientMagicState.get())), InHand.read(Minecraft.getInstance()));
    }

    /** The Hold the buttons mean now. */
    static KinesisHold current(int rung) {
        return KinesisHold.pick(ClientMagicState.get().kinesisHold(), KinesisService.bonds(ClientMagicState.get()));
    }

    static Component name(KinesisHold hold) {
        return Component.translatable("hud.magical.kinesis.hold." + hold.key());
    }

    static MagicSkillDefinition skill(KinesisHold hold, boolean right) {
        return MagicContent.get(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, hold.power(right)));
    }

    @Override
    public int size() {
        return known.size();
    }

    @Override
    public int current() {
        return Math.max(0, known.indexOf(current(rung)));
    }

    @Override
    public ResourceLocation icon(int i) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "kinesis/hold_" + known.get(i).key());
    }

    @Override
    public Component name(int i) {
        return name(known.get(i));
    }

    @Override
    public boolean works(int i) {
        return usable(known.get(i), false) || usable(known.get(i), true);
    }

    @Override
    public List<Line> lines(int i) {
        KinesisHold hold = known.get(i);
        return List.of(new Line(power(hold, false), usable(hold, false)), new Line(power(hold, true), usable(hold, true)));
    }

    @Override
    public void choose(int i) {
        KinesisHold hold = known.get(i);
        ClientMagicState.get().setKinesisHold(hold.name());
        PacketDistributor.sendToServer(new KinesisChoosePayload(hold.ordinal()));
    }

    private boolean usable(KinesisHold hold, boolean right) {
        return hold.has(right, KinesisService.bonds(ClientMagicState.get())) && hold.worksOn(right, inHand.bodies(), inHand.mass());
    }

    private Component power(KinesisHold hold, boolean right) {
        MagicSkillDefinition skill = skill(hold, right);
        String side = "hud.magical.kinesis.wheel." + (right ? "right" : "left");
        if (rung < hold.firstRung(right)) {
            return Component.translatable(side + ".locked", SkillNameText.plain(skill), hold.firstRung(right) + 1);
        }
        if (!hold.has(right, KinesisService.bonds(ClientMagicState.get()))) {
            return Component.translatable(side + ".classed", SkillNameText.plain(skill));
        }
        return Component.translatable(side, SkillNameText.plain(skill), skill.resolve(ClientMagicState.get().tuningFor(skill.id())).manaCost());
    }

    /** What is in the hand, as far as a power cares. */
    record InHand(int bodies, boolean mass) {
        static InHand read(Minecraft minecraft) {
            ClientKinesisHands.Shown hand = ClientKinesisHands.own();
            if (hand == null || minecraft.level == null) {
                return new InHand(0, false);
            }
            int bodies = 0;
            for (int id : hand.payload.held()) {
                if (minecraft.level.getEntity(id) instanceof LivingEntity body && body.isAlive()) {
                    bodies++;
                }
            }
            return new InHand(bodies, hand.payload.massRadius() > 0.0F);
        }
    }
}
