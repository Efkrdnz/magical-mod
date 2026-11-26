package com.efkrdnz.magical.client.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.primordial.PrimordialCasts;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.shape.DeepShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Moves this client's own player through a Deep's water, before their own physics run, because the
 * server cannot hand a player a velocity. Under the surface they are slowed as in water, buoyed
 * against gravity and drawn toward the heart and down; jump swims up and sneak dives. Still Water
 * lets nothing rise. The Brine Wall's face carries a body out with it. The caster, who is exempt, is
 * left alone in their own sea. The server drowns them and keeps the flight count at nothing.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class DeepClient {
    /** Vanilla's gravity, taken off a body's velocity after it has moved by it. */
    private static final double GRAVITY = 0.08D;
    private static final double DRAG = 0.88D;
    private static final double SWIM_UP = 0.12D;
    private static final double DIVE = -0.16D;

    private DeepClient() {}

    @SubscribeEvent
    public static void beforePlayerPhysics(PlayerTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || event.getEntity() != player || !PrimordialCasts.any()
                || player.isSpectator() || player.isCreative() || player.getAbilities().flying) {
            return;
        }
        for (PrimordialEntity cast : PrimordialCasts.live()) {
            if (cast.kind() != PrimordialRules.Kind.THE_DEEP || cast.exempts(player.getId())) {
                continue;
            }
            DeepShape shape = cast.deep();
            int t = cast.age();
            double x = player.getX() - cast.getX();
            double y = player.getY() - cast.getY();
            double z = player.getZ() - cast.getZ();
            double d = Math.max(0.5D, Math.sqrt(x * x + z * z));
            if (shape.carries(d, y, t)) {
                carry(player, x / d, z / d);
                return;
            }
            if (shape.inSea(x, y, z, t)) {
                swim(player, shape, x / d, z / d, shape.current(d, t));
                return;
            }
        }
    }

    private static void swim(LocalPlayer player, DeepShape shape, double outX, double outZ, double pull) {
        Input keys = player.input.keyPresses;
        double target = keys.jump() ? SWIM_UP : keys.shift() ? DIVE : -shape.sink() - 0.01D;
        if (shape.still()) {
            target = Math.min(target, -0.03D);
        }
        Vec3 v = player.getDeltaMovement();
        // Vanilla moves by this velocity first and only then takes gravity off what it keeps, so the
        // last tick's swim is read back with that gravity undone.
        double vy = Mth.lerp(0.25D, v.y / 0.98D + GRAVITY, target);
        if (shape.still()) {
            vy = Math.min(vy, target);
        }
        player.setDeltaMovement(v.x * DRAG - outX * pull, vy, v.z * DRAG - outZ * pull);
        player.fallDistance = 0.0F;
    }

    private static void carry(LocalPlayer player, double outX, double outZ) {
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(outX * 1.0D + v.x * 0.2D, Math.max(v.y / 0.98D + GRAVITY, 0.2D), outZ * 1.0D + v.z * 0.2D);
        player.fallDistance = 0.0F;
    }
}
