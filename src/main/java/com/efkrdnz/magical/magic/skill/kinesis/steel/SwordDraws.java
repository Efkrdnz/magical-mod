package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.TrainingDummyEntity;
import com.efkrdnz.magical.entity.mind.FigmentEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.DrawnTrait;
import com.efkrdnz.magical.magic.service.CasterOwned;
import com.efkrdnz.magical.magic.sword.SwordService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A sword drawn out of a creature: what has one, what it costs it, and where it goes. */
public final class SwordDraws {
    private static final String SAID = "message.magical.kinesis.swordhand.draw.";

    /** Those a sword has been drawn out of, and until when there is no other. */
    private static final Map<UUID, Long> DRAWN = new HashMap<>();

    private SwordDraws() {}

    static void clear() {
        DRAWN.clear();
    }

    /** Why none comes out of it for this wielder, as a message key; null when one does. */
    public static String refusal(ServerPlayer player, LivingEntity body) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (!state.swordArray().drawn() || SwordService.rung(state) < 0) {
            return SAID + "sheathed";
        }
        if (!hasOne(body) || KinesisService.spared(player, body) || body instanceof Player other && !player.canHarmPlayer(other)) {
            return SAID + "nothing";
        }
        if (DRAWN.getOrDefault(body.getUUID(), 0L) > player.level().getGameTime()) {
            return SAID + "again";
        }
        return Guests.hasRoom(player) ? null : SAID + "full";
    }

    private static boolean hasOne(LivingEntity body) {
        return body.isAlive() && !(body instanceof FigmentEntity) && !(body instanceof TrainingDummyEntity) && !(body instanceof CasterOwned)
                && !UnwakingCapabilities.controlled(body);
    }

    /** It is out: the stack that stands for it, and the creature limp. What it costs is the hand's to take. */
    public static ItemStack draw(ServerPlayer player, LivingEntity body) {
        long now = player.level().getGameTime();
        DRAWN.values().removeIf(until -> until <= now);
        DRAWN.put(body.getUUID(), now + DrawnTrait.LASTS);
        ItemStack sword = DrawnSword.out(body);
        for (MagicStatus status : new MagicStatus[] {MagicStatus.ROOTED, MagicStatus.SILENCED}) {
            MagicStatusService.apply(body, status, DrawnTrait.LIMP, MagicContent.SWORDHAND_DRAW.id(), player);
        }
        return sword;
    }

    /** Into the fan behind the back, for as long as it lasts. */
    public static void keep(ServerPlayer player, ItemStack sword, boolean ofPlayer) {
        int lasts = MagicContent.SWORDHAND_DRAW.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.SWORDHAND_DRAW.id())).durationTicks();
        Guests.add(player, sword, ofPlayer ? Math.min(lasts, DrawnTrait.LASTS_PLAYER) : lasts);
    }

    public static float taken(LivingEntity body) {
        return (float) DrawnTrait.taken(body.getMaxHealth(), body instanceof Player);
    }
}
