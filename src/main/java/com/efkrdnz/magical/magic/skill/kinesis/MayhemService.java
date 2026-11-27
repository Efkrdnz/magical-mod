package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.InstantKill;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.kinesis.chaos.ChaosMeter;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.network.ChaosMeterPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Brawl with the Authority of Chaos. There is no stance of it: the Brawl stance gathers Chaos ({@link ChaosMeter}) with
 * every blow that lands, and with the meter full, both buttons held down together is Mayhem. In Mayhem every blow that
 * meets something it may kill ({@link #mayKill}) kills it, there and then, and the blow is the finisher - a chop, a punch
 * that takes the head or a bite out of the body, four fingers through it, two palms, two fists - and the blows come
 * quicker. The meter burns down while it lasts, a kill feeds it, and both held again, or an empty meter, ends it.
 *
 * <p>Nothing of it is saved: Chaos is gathered again after a logout, and a death or another world puts Mayhem out.</p>
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class MayhemService {
    /** Ticks both buttons are held down before it is Mayhem, or not. */
    static final int HOLD = 12;
    /** And no further apart than this they were pressed. */
    static final int TOGETHER = 6;
    /** Of what a blow's clock is, in Mayhem. */
    static final double TEMPO = 0.7D;
    private static final int SYNC_EVERY = 5;
    private static final int MOTES_EVERY = 3;
    private static final DustParticleOptions EMBER = new DustParticleOptions(0x9E0F1F, 1.1F);

    private static final Map<UUID, MayhemService> WIELDERS = new HashMap<>();

    private ChaosMeter meter = ChaosMeter.EMPTY;
    private long leftDown = -1L;
    private long rightDown = -1L;
    /** This hold has already done what it does. */
    private boolean isSpent;
    private long nextRage;
    private float toldChaos = -1.0F;
    private boolean toldRage;
    private boolean toldBond;
    private boolean wasFull;

    private MayhemService() {}

    // ---- what others ask ----

    /** Whether this wielder has the meter: the hands, at the rung that can touch it, and the Authority of Chaos. */
    public static boolean bonded(ServerPlayer player) {
        return KinesisService.bonds(player.getData(MagicalAttachments.MAGIC_STATE)).has(HandBond.CHAOS);
    }

    public static boolean raging(ServerPlayer player) {
        MayhemService one = WIELDERS.get(player.getUUID());
        return one != null && one.meter.raging();
    }

    public static ChaosMeter meter(ServerPlayer player) {
        MayhemService one = WIELDERS.get(player.getUUID());
        return one == null ? ChaosMeter.EMPTY : one.meter;
    }

    /** Whether a blow in Mayhem kills this outright: what may die in a finisher, and what a kill of the hands may touch. */
    public static boolean mayKill(ServerPlayer player, LivingEntity body) {
        return raging(player) && body.isAlive() && !FinishService.has(body) && FinishService.mayFinish(body) && InstantKill.allows(player, body);
    }

    /** What Mayhem makes of a blow's clock. */
    static double tempo(ServerPlayer player) {
        return raging(player) ? TEMPO / Math.max(0.25D, stats(player).speed()) : 1.0D;
    }

    // ---- what fills it ----

    /** A blow of Brawl landed on so many. */
    static void struck(ServerPlayer player, Strike strike, int bodies) {
        if (bodies > 0 && bonded(player)) {
            of(player).meter = of(player).meter.struck(strike, bodies);
        }
    }

    /** Something died of the hands in Brawl. */
    static void killed(ServerPlayer player) {
        if (bonded(player)) {
            of(player).meter = of(player).meter.killed();
        }
    }

    private static MayhemService of(ServerPlayer player) {
        return WIELDERS.computeIfAbsent(player.getUUID(), id -> new MayhemService());
    }

    // ---- the buttons ----

    /** Every button of the ready hands goes by here first; it only listens. */
    static void heard(ServerPlayer player, KinesisGesture gesture) {
        long now = ReadyHands.now(player);
        MayhemService one = WIELDERS.get(player.getUUID());
        switch (gesture) {
            case LEFT, RIGHT -> {
                if (!ReadyHands.standing(player, HandStance.BRAWL) || !bonded(player)) {
                    return;
                }
                one = of(player);
                if (gesture == KinesisGesture.LEFT) {
                    one.leftDown = now;
                } else {
                    one.rightDown = now;
                }
            }
            case LEFT_UP, RIGHT_UP -> {
                if (one == null) {
                    return;
                }
                if (gesture == KinesisGesture.LEFT_UP) {
                    one.leftDown = -1L;
                } else {
                    one.rightDown = -1L;
                }
                if (one.leftDown < 0L && one.rightDown < 0L) {
                    one.isSpent = false;
                }
            }
            default -> { }
        }
    }

    /** Both held long enough, pressed close enough together: true once a hold. */
    private boolean held(long now) {
        if (isSpent || leftDown < 0L || rightDown < 0L || Math.abs(leftDown - rightDown) > TOGETHER) {
            return false;
        }
        return now - Math.max(leftDown, rightDown) >= HOLD;
    }

    // ---- in and out ----

    private void rage(ServerPlayer player, long now) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (!meter.isFull()) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.mayhem.gathering", (int) Math.floor(meter.chaos())), true);
            return;
        }
        if (now < nextRage) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.mayhem.cooling", (int) ((nextRage - now + 19L) / 20L)), true);
            return;
        }
        if (!MagicSinService.spendManaForSkill(player, state, stats(player).manaCost())) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return;
        }
        state.sync(player);
        meter = meter.rage();
        player.displayClientMessage(Component.translatable("message.magical.kinesis.mayhem.on").withStyle(ChatFormatting.DARK_RED), true);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.9F, 1.35F);
        level.sendParticles(EMBER, player.getX(), player.getY() + player.getBbHeight() * 0.6D, player.getZ(), 40, 0.6D, 0.5D, 0.6D, 0.05D);
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0D, player.getZ(), 30, 0.8D, 0.6D, 0.8D, 0.02D);
    }

    /** Out of it, for any reason: what is left of the meter stays, the clock starts. */
    private void quench(ServerPlayer player, long now, boolean isSaid) {
        if (!meter.raging()) {
            return;
        }
        meter = meter.quench();
        nextRage = now + stats(player).cooldownTicks();
        if (isSaid && player.isAlive()) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.mayhem.off"), true);
            player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7F, 0.8F);
        }
    }

    // ---- the tick ----

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tick(event.getServer());
    }

    static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, MayhemService> entry : Map.copyOf(WIELDERS).entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                WIELDERS.remove(entry.getKey());
                continue;
            }
            entry.getValue().tick(player);
        }
    }

    private void tick(ServerPlayer player) {
        long now = ReadyHands.now(player);
        boolean isBonded = bonded(player);
        boolean isBrawling = ReadyHands.standing(player, HandStance.BRAWL);
        if (meter.raging() && (!isBonded || !isBrawling || !player.isAlive())) {
            quench(player, now, true);
        }
        if (isBonded && isBrawling && held(now)) {
            isSpent = true;
            if (meter.raging()) {
                quench(player, now, true);
            } else {
                rage(player, now);
            }
        }
        boolean wasRaging = meter.raging();
        meter = meter.tick(Math.max(1, stats(player).durationTicks()));
        if (wasRaging && !meter.raging()) {
            nextRage = now + stats(player).cooldownTicks();
            player.displayClientMessage(Component.translatable("message.magical.kinesis.mayhem.spent"), true);
            player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7F, 0.6F);
        }
        if (isBonded && meter.isFull() && !wasFull && !meter.raging()) {
            player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.6F, 1.5F);
            player.displayClientMessage(Component.translatable("message.magical.kinesis.mayhem.full"), true);
        }
        wasFull = meter.isFull();
        if (meter.raging() && player.tickCount % MOTES_EVERY == 0 && ReadyHands.out(player)) {
            motes(player);
        }
        tell(player, isBonded, false);
    }

    /** Embers off both hands while it lasts. */
    private static void motes(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (boolean right : new boolean[] {true, false}) {
            Vec3 palm = ReadyPose.palm(player.position(), player.getBbHeight(), player.getYRot(), right);
            level.sendParticles(EMBER, palm.x, palm.y, palm.z, 2, 0.12D, 0.12D, 0.12D, 0.01D);
        }
        if (player.getRandom().nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 0.2D, player.getZ(), 1, 0.3D, 0.05D, 0.3D, 0.01D);
        }
    }

    private void tell(ServerPlayer player, boolean isBonded, boolean always) {
        float chaos = (float) meter.chaos();
        boolean flipped = isBonded != toldBond || meter.raging() != toldRage;
        boolean moved = Math.abs(chaos - toldChaos) >= 1.0F || chaos == 0.0F && toldChaos != 0.0F || meter.isFull() && toldChaos < (float) ChaosMeter.FULL;
        if (!always && !flipped && !(moved && player.tickCount % SYNC_EVERY == 0)) {
            return;
        }
        toldChaos = chaos;
        toldRage = meter.raging();
        toldBond = isBonded;
        PacketDistributor.sendToPlayer(player, new ChaosMeterPayload(chaos, meter.raging(), isBonded));
    }

    // ---- the debug command ----

    /** Sets the meter, for captures; {@code rage} puts the wielder in Mayhem at once, with no price. */
    public static void set(ServerPlayer player, double chaos, boolean rage) {
        MayhemService one = of(player);
        ChaosMeter set = new ChaosMeter(chaos, 0, false);
        one.meter = rage ? new ChaosMeter(ChaosMeter.FULL, 0, false).rage() : set;
        one.nextRage = 0L;
        one.tell(player, bonded(player), true);
    }

    // ---- the end of it ----

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WIELDERS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MayhemService one = WIELDERS.get(player.getUUID());
            if (one != null) {
                one.quench(player, ReadyHands.now(player), true);
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MayhemService one = WIELDERS.remove(player.getUUID());
            if (one != null) {
                PacketDistributor.sendToPlayer(player, new ChaosMeterPayload(0.0F, false, bonded(player)));
            }
        }
    }

    static void clear() {
        WIELDERS.clear();
    }

    private static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.BRAWL_MAYHEM.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.BRAWL_MAYHEM.id()));
    }

    /** The hands that a blow of Mayhem of this kind wants: both for palms and fists, else the one that struck. */
    static int handsFor(int striking, Grip grip) {
        return grip == Grip.CLAP || grip == Grip.CRUSH ? HandPair.BOTH : striking;
    }
}
