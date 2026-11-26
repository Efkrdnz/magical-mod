package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.TrainingDummyEntity;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/**
 * What can be drunk out of a body. A player and a spell-casting opponent have mana of their own;
 * everything else has a little, by its health, that comes back a minute after it was first drawn. The
 * mark is kept on the body, so it outlives a reload and nothing here leaks.
 */
public final class ManaWell {
    private static final String DRAWN = "magical_mana_drawn";
    private static final String REFILLS = "magical_mana_refills";

    private ManaWell() {}

    private static boolean dry(ServerPlayer caster, LivingEntity body) {
        return !body.isAlive() || body.isInvulnerable() || body instanceof Player player && (player.isCreative() || player.isSpectator()) || body instanceof TrainingDummyEntity || body instanceof ArmorStand
                || KinesisService.spared(caster, body);
    }

    /** The undead and the made have no life to give. */
    public static boolean hasLife(ServerPlayer caster, LivingEntity body) {
        return !dry(caster, body) && !body.isInvertedHealAndHarm() && !(body instanceof IronGolem) && !(body instanceof SnowGolem);
    }

    private static PlayerMagicState own(LivingEntity body) {
        if (body instanceof ServerPlayer player) {
            return player.getData(MagicalAttachments.MAGIC_STATE);
        }
        return body instanceof MagicOpponentEntity opponent ? opponent.magicState() : null;
    }

    /** The mana left in it. */
    public static int left(ServerPlayer caster, LivingEntity body) {
        if (dry(caster, body)) {
            return 0;
        }
        PlayerMagicState own = own(body);
        if (own != null) {
            return own.mana();
        }
        CompoundTag mark = body.getPersistentData();
        int drawn = body.level().getGameTime() >= mark.getLong(REFILLS) ? 0 : mark.getInt(DRAWN);
        return Math.max(0, HoldMath.shadowMana(body.getMaxHealth()) - drawn);
    }

    /** Takes up to {@code want} out of it and says how much came. */
    public static int draw(ServerPlayer caster, LivingEntity body, int want) {
        int taken = Math.min(Math.max(0, want), left(caster, body));
        if (taken == 0) {
            return 0;
        }
        PlayerMagicState own = own(body);
        if (own != null) {
            own.setMana(own.mana() - taken);
            if (body instanceof ServerPlayer player) {
                own.sync(player);
            }
            return taken;
        }
        CompoundTag mark = body.getPersistentData();
        long now = body.level().getGameTime();
        if (now >= mark.getLong(REFILLS)) {
            mark.putLong(REFILLS, now + HoldMath.SHADOW_REFILL_TICKS);
            mark.putInt(DRAWN, 0);
        }
        mark.putInt(DRAWN, mark.getInt(DRAWN) + taken);
        return taken;
    }
}
