package com.efkrdnz.magical.client.resound;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.kinesis.ClientReadyHands;
import com.efkrdnz.magical.entity.resound.ThunderclapEntity;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.sound.Burst;
import com.efkrdnz.magical.magic.kinesis.sound.SoundGesture;
import com.efkrdnz.magical.magic.kinesis.sound.ThunderFront;
import com.efkrdnz.magical.network.ResoundHandPayload;
import com.efkrdnz.magical.network.ResoundShowPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What a client knows of the hands of Sound: what each is doing, and the sounds that are to be seen. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientResound {
    private static final int MOST = 96;
    private static final int FRONT_FADES = 6;
    private static final int RAY_TICKS = 8;
    /** Nothing it drags is thrown on the lens. */
    private static final double NEAR_LENS = 6.0D;

    /** One hand at it. */
    public static final class Act {
        public final SoundGesture gesture;
        public final int total;
        public final boolean plays;
        /** Was held up before this already. */
        public final boolean raised;
        public final float charge;
        private int age;

        private Act(ResoundHandPayload payload, boolean raised) {
            this.gesture = SoundGesture.byOrdinal(payload.gesture());
            this.total = Math.max(1, payload.total());
            this.plays = payload.plays();
            this.charge = payload.charge();
            this.raised = raised;
        }

        public float age(float partial) {
            return age + partial;
        }

        private boolean isOver() {
            return !plays && age >= total;
        }
    }

    /** One sound. */
    public static final class Show {
        public final ResoundShowPayload payload;
        public final Burst burst;
        private int age;

        private Show(ResoundShowPayload payload) {
            this.payload = payload;
            this.burst = new Burst(payload.from(), payload.reach(), Math.max(0.05F, payload.speed()));
        }

        public float age(float partial) {
            return age + partial;
        }

        public int life() {
            return switch (payload.kind()) {
                case SHELL -> burst.life();
                case FRONT -> burst.ticks() + FRONT_FADES;
                case RAY -> RAY_TICKS;
            };
        }
    }

    private static final Map<Integer, Act> LEFT = new HashMap<>();
    private static final Map<Integer, Act> RIGHT = new HashMap<>();
    private static final List<Show> SHOWS = new ArrayList<>();
    private static ClientLevel seen;

    private ClientResound() {}

    public static void receive(ResoundHandPayload payload) {
        for (int side : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
            if ((payload.hands() & side) == 0) {
                continue;
            }
            Map<Integer, Act> hands = side == HandPair.LEFT ? LEFT : RIGHT;
            Act before = hands.get(payload.wielder());
            boolean isUp = before != null && before.plays;
            if (SoundGesture.byOrdinal(payload.gesture()) == SoundGesture.NONE && before == null) {
                continue;
            }
            hands.put(payload.wielder(), new Act(payload, isUp));
        }
    }

    public static void receive(ResoundShowPayload payload) {
        if (SHOWS.size() >= MOST) {
            SHOWS.remove(0);
        }
        SHOWS.add(new Show(payload));
    }

    /** What this hand is doing; null for one at its post. */
    public static Act act(int wielder, int side) {
        return (side == HandPair.LEFT ? LEFT : RIGHT).get(wielder);
    }

    /** Whoever has a sound between their palms. */
    static List<Integer> ringing() {
        return LEFT.entrySet().stream().filter(entry -> entry.getValue().gesture == SoundGesture.RING).map(Map.Entry::getKey).toList();
    }

    public static List<Show> shows() {
        return SHOWS;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != seen) {
            seen = minecraft.level;
            LEFT.clear();
            RIGHT.clear();
            SHOWS.clear();
        }
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        for (Map<Integer, Act> hands : List.of(LEFT, RIGHT)) {
            hands.values().forEach(act -> act.age++);
            hands.entrySet().removeIf(entry -> entry.getValue().isOver() || minecraft.level.getEntity(entry.getKey()) == null || !ClientReadyHands.isOut(entry.getKey()));
        }
        SHOWS.removeIf(show -> ++show.age >= show.life());
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof ThunderclapEntity thunder) {
                lee(minecraft.level, thunder);
            }
        }
    }

    /** What the front drags behind it: cloud off its rim, and the dust of the ground it passes over. */
    private static void lee(ClientLevel level, ThunderclapEntity thunder) {
        ThunderFront front = thunder.front();
        double at = front.reached(thunder.tickCount);
        if (at <= 0.0D || at >= front.length()) {
            return;
        }
        RandomSource random = level.random;
        Vec3 lens = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double radius = front.radius(at);
        int rim = 4 + (int) (34 * thunder.charge());
        for (int i = 0; i < rim; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double along = at - random.nextDouble() * front.step();
            Vec3 out = front.right().scale(Math.cos(angle)).add(front.up().scale(Math.sin(angle)));
            Vec3 place = front.from().add(front.way().scale(along)).add(out.scale(radius * (0.92D + 0.08D * random.nextDouble())));
            if (place.distanceToSqr(lens) < NEAR_LENS * NEAR_LENS) {
                continue;
            }
            Vec3 drift = front.way().scale(0.25D + 0.5D * thunder.charge()).add(out.scale(0.12D));
            level.addParticle(ParticleTypes.CLOUD, true, true, place.x, place.y, place.z, drift.x, drift.y, drift.z);
        }
        int dust = 2 + (int) (26 * thunder.charge());
        for (int i = 0; i < dust; i++) {
            double side = (random.nextDouble() * 2.0D - 1.0D) * radius;
            Vec3 over = front.from().add(front.way().scale(at - random.nextDouble() * front.step())).add(front.right().scale(side));
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(over.x), (int) Math.floor(over.z));
            if (Math.abs(top - over.y) > Math.sqrt(Math.max(0.0D, radius * radius - side * side)) + 1.0D) {
                continue;
            }
            BlockState ground = level.getBlockState(BlockPos.containing(over.x, top - 1, over.z));
            if (!ground.isAir()) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), true, true, over.x, top + 0.1D, over.z,
                        front.way().x * 0.4D, 0.25D + 0.4D * random.nextDouble(), front.way().z * 0.4D);
            }
        }
    }
}
