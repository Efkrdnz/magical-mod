package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.skill.kinesis.soul.Spirits;
import com.efkrdnz.magical.network.SpiritPayload;
import com.efkrdnz.magical.network.SpiritPayload.Stage;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Everybody this client knows to be out of their body, or on their way out of it or back. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientSpirits {
    /** How long coming home is seen. */
    public static final int HOME_TICKS = 14;
    /** Out of sight for so long this is forgotten: the server says so again to whoever comes to see them. */
    private static final int UNSEEN_TICKS = 20;

    public static final class Spirit {
        public final SpiritPayload payload;
        public final Stage stage;
        public int age;
        private int unseen;

        private Spirit(SpiritPayload payload) {
            this.payload = payload;
            this.stage = Stage.byOrdinal(payload.stage());
        }
    }

    private static final Map<Integer, Spirit> SPIRITS = new HashMap<>();
    private static ClientLevel seen;

    private ClientSpirits() {}

    public static void receive(SpiritPayload payload) {
        Spirit spirit = new Spirit(payload);
        Spirits.set(true, payload.id(), spirit.stage == Stage.OUT);
        Player player = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getPlayerByUUID(payload.id());
        if (player != null && spirit.stage != Stage.OUT && spirit.stage != Stage.DRAWING) {
            player.noPhysics = player.isSpectator();
        }
        if (spirit.stage == Stage.NONE) {
            SPIRITS.remove(payload.player());
        } else {
            SPIRITS.put(payload.player(), spirit);
        }
    }

    public static Collection<Spirit> all() {
        return SPIRITS.values();
    }

    public static Spirit of(int player) {
        return SPIRITS.get(player);
    }

    /** The ticks this wielder's hands have been in their own chest; below 0 for hands that are not. */
    public static float drawing(int player, float partial) {
        Spirit spirit = SPIRITS.get(player);
        return spirit == null || spirit.stage != Stage.DRAWING ? -1.0F : spirit.age + partial;
    }

    public static boolean isOwnOut() {
        Player player = Minecraft.getInstance().player;
        return player != null && Spirits.isOut(player);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != seen) {
            seen = minecraft.level;
            clear();
        }
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        SPIRITS.values().removeIf(spirit -> {
            spirit.age++;
            spirit.unseen = minecraft.level.getEntity(spirit.payload.player()) == null ? spirit.unseen + 1 : 0;
            boolean over = spirit.unseen > UNSEEN_TICKS || spirit.stage == Stage.HOME && spirit.age > HOME_TICKS
                    || spirit.age > spirit.payload.ticks() + 40 && spirit.stage != Stage.OUT;
            if (over && spirit.stage == Stage.OUT) {
                Spirits.set(true, spirit.payload.id(), false);
            }
            return over;
        });
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        SPIRITS.clear();
        Spirits.clear(true);
    }
}
