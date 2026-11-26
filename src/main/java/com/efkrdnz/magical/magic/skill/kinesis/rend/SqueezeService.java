package com.efkrdnz.magical.magic.skill.kinesis.rend;

import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpaceAuthorityService;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.rend.Squeeze;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Sneak and scroll in the Rend stance, inside a domain of your own: the hands draw its wall in, and what its laws do grows ({@link Squeeze}). */
public final class SqueezeService {
    private SqueezeService() {}

    /** A notch out or in. Nothing for anyone whose hands are not free, or who is not inside; one that moves no wall is free. */
    public static void notch(ServerPlayer player, int step) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (KinesisService.authority(state) != HandBond.SPACE || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
                || ReadyHands.free(player) != HandPair.BOTH) {
            return;
        }
        SpaceSubspaceEntity domain = SpaceAuthorityService.activeSubspace(player, state);
        if (domain == null || domain.level() != player.level() || !domain.containsEntity(player)) {
            return;
        }
        float next = Squeeze.next(domain.radius(), domain.raised(), step, stands(player, domain));
        if (next == domain.radius()) {
            say(player, domain);
            return;
        }
        if (!MagicSinService.spendManaForSkill(player, state, Squeeze.MANA)) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return;
        }
        state.sync(player);
        domain.squeeze(next);
        felt(player, domain, step);
        say(player, domain);
    }

    /** How far from its middle the wall has to stay: it ends where its wielder is outside it, by the feet or by the middle. */
    private static double stands(ServerPlayer player, SpaceSubspaceEntity domain) {
        if (domain.followsOwner()) {
            return 0.0D;
        }
        Vec3 at = domain.position();
        return Math.max(player.position().distanceTo(at), player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D).distanceTo(at));
    }

    private static void felt(ServerPlayer player, SpaceSubspaceEntity domain, int step) {
        ServerLevel level = player.serverLevel();
        Vec3 at = domain.position();
        float pitch = (step < 0 ? 0.75F : 0.6F) + 0.45F * (domain.density() - 1.0F);
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_STRAIN.get(), SoundSource.PLAYERS, 1.1F, pitch);
        ApexQuake.shake(level, at, 0.05D, domain.raised() + 4.0D, 6);
    }

    private static void say(ServerPlayer player, SpaceSubspaceEntity domain) {
        player.displayClientMessage(Component.translatable("message.magical.kinesis.rend.squeezed", String.format(java.util.Locale.ROOT, "%.0f", domain.radius()),
                String.format(java.util.Locale.ROOT, "%.0f", domain.raised()), Math.round(domain.density() * 100.0F)), true);
    }
}
