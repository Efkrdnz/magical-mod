package com.efkrdnz.magical.client.puppet;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What a string that is in something heavier than its wielder does to them: they are the end that comes. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class PuppetSwing {
    private static final double HOP = 0.42D;

    private PuppetSwing() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player.isPassenger() || player.isSpectator() || player.getAbilities().flying) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        boolean isHeld = false;
        for (ClientPuppets.Shown shown : ClientPuppets.strings(player.getId())) {
            if (!shown.isHooked() || !shown.row.draws() || shown.row.end().isBody() && player.clientLevel.getEntity(shown.row.end().entity()) == null) {
                continue;
            }
            Vec3 off = Strand.held(player.position(), player.getBbHeight()).subtract(ClientPuppets.end(shown.row.end(), 1.0F));
            motion = Strand.kept(motion, off, shown.row.length(), Strand.SWINGS);
            isHeld |= Strand.isTaut(off.length(), shown.row.length());
        }
        if (!isHeld) {
            return;
        }
        if (!player.onGround()) {
            motion = Strand.swung(motion);
        } else if (player.horizontalCollision && motion.y > 0.05D) {
            // Over the edge it is drawn against.
            motion = new Vec3(motion.x, Math.max(motion.y, HOP), motion.z);
        }
        player.setDeltaMovement(motion);
        player.fallDistance = 0.0F;
    }
}
