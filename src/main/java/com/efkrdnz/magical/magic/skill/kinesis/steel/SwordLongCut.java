package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.entity.steel.LongCutEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.LongCut;
import com.efkrdnz.magical.magic.mind.DreamService;
import com.efkrdnz.magical.magic.sword.SwordImpacts;
import com.efkrdnz.magical.magic.sword.SwordMath;
import com.efkrdnz.magical.magic.sword.rack.SwordArms;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The Long Cut while it is in the hands: what went into it, what it costs, and how it is let go of. */
public final class SwordLongCut {
    private static final String SAID = "message.magical.kinesis.swordhand.cut";
    private static final int SECOND = 20;
    private static final int HUMS = 25;

    private record Member(int sword, ItemStack arm) {}

    private final ServerPlayer player;
    /** Those in neither hand. */
    private final List<Member> members;
    private final LongCutEntity body;
    private int age;

    private SwordLongCut(ServerPlayer player, List<Member> members, List<ItemStack> arms) {
        this.player = player;
        this.members = members;
        MagicSkillResolvedStats stats = stats(player);
        body = LongCutEntity.of(player, arms, stats.speed(), stats.size());
    }

    static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.SWORDHAND_LONG_CUT.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.SWORDHAND_LONG_CUT.id()));
    }

    /** Whether it would, but for its price; says why not. */
    static boolean mayBegin(ServerPlayer player) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (!KinesisService.bonds(state).has(MagicContent.SWORDHAND_LONG_CUT.id().getPath())) {
            return false;
        }
        int left = state.skillCooldown(MagicContent.SWORDHAND_LONG_CUT.id());
        if (left > 0) {
            player.displayClientMessage(Component.translatable(SAID + ".resting", (left + SECOND - 1) / SECOND), true);
            return false;
        }
        if (DreamService.isDream(player) || player.level().dimension() == SpacePocketService.POCKET_DIMENSION) {
            player.displayClientMessage(Component.translatable(SAID + ".here"), true);
            return false;
        }
        return true;
    }

    /** The first second of it has been paid for; {@code held} is what the two hands have. */
    static SwordLongCut begin(ServerPlayer player, List<ItemStack> held) {
        List<Member> members = new ArrayList<>();
        int present = SwordhandService.present(player);
        for (int sword = 0; sword < Integer.SIZE; sword++) {
            ItemStack arm = (present & 1 << sword) == 0 ? ItemStack.EMPTY : SwordhandService.armOf(player, sword);
            if (!arm.isEmpty() && SwordhandService.lend(player, sword)) {
                members.add(new Member(sword, arm.copy()));
            }
        }
        Guests.stay(player, LongCut.FALLS_AT + SECOND);
        List<ItemStack> arms = new ArrayList<>(held);
        members.forEach(member -> arms.add(member.arm()));
        SwordLongCut cut = new SwordLongCut(player, List.copyOf(members), arms);
        cut.sound(MagicalSounds.SWORDHAND_HOST.get(), 1.0F, 0.75F);
        cut.sound(MagicalSounds.SWORDHAND_GROW.get(), 1.4F, 1.0F);
        return cut;
    }

    /** False when it is to fall. */
    boolean tick() {
        age++;
        if (age % HUMS == 0 && age < LongCut.FALLS_AT) {
            sound(MagicalSounds.SWORDHAND_GROW.get(), 1.0F + (float) body.charge(0.0F), 1.0F - 0.3F * (float) body.charge(0.0F));
        }
        return age < LongCut.FALLS_AT && (age % SECOND != 0 || SwordhandService.pay(player, stats(player).manaCost()));
    }

    /** Whether all that went into it is still its own. */
    boolean holds() {
        return !body.isRemoved() && body.cut() == null && player.level() == body.level() && members.stream().allMatch(member ->
                SwordhandService.isLent(player, member.sword())
                        && (Guests.isGuest(member.sword()) || ItemStack.matches(member.arm(), SwordhandService.armOf(player, member.sword()))));
    }

    /** Let go of: every sword of it is spent. How many ticks the hands are on it. */
    int fall() {
        MagicSkillResolvedStats stats = stats(player);
        double worth = SwordMath.oneBladeBlast(body.arms().size()) * stats.damage() / Math.max(1.0F, MagicContent.SWORDHAND_LONG_CUT.baseDamage());
        LongCut cut = body.fall(player, (float) worth);
        members.forEach(member -> SwordhandService.sendAway(player, member.sword()));
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.setSkillCooldown(MagicContent.SWORDHAND_LONG_CUT.id(), stats.cooldownTicks());
        state.sync(player);
        sound(MagicalSounds.SWORDHAND_FALL.get(), 1.5F + 2.0F * (float) cut.charge(), 1.15F - 0.35F * (float) cut.charge());
        return cut.over();
    }

    /** Taken back, with nothing cut. */
    void end() {
        members.forEach(member -> SwordhandService.takeBack(player, member.sword()));
        if (body.cut() == null) {
            body.discard();
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    // ---- as it falls ----

    /** One wound, made of every sword in it. */
    public static void strike(ServerPlayer player, LongCutEntity cut, LivingEntity body, List<ItemStack> arms, double amount) {
        body.invulnerableTime = 0;
        SwordArms.strike(player.serverLevel(), player, body, arms, arms.size(), player.damageSources().indirectMagic(cut, player), amount,
                MagicContent.SWORDHAND_LONG_CUT.id());
        SwordImpacts.shear(player.serverLevel(), body.getBoundingBox().getCenter(), SwordArms.accent(arms));
        SwordhandService.struck(player);
    }

    public static void impel(LivingEntity body, Vec3 shove) {
        SwordCuts.impel(body, shove);
    }
}
