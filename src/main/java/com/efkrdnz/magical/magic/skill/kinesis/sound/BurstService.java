package com.efkrdnz.magical.magic.skill.kinesis.sound;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.sound.Burst;
import com.efkrdnz.magical.magic.kinesis.sound.Crossing;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.network.ResoundShowPayload;
import com.efkrdnz.magical.network.ResoundShowPayload.Kind;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Every shell of sound that is running out, and the rings they make where two of one wielder's hands cross. */
public final class BurstService {
    /** Notes in the air at once, of one wielder; the oldest are dropped. */
    private static final int MOST = 24;
    private static final double SEEN = 128.0D;

    /** What a shell is made with. */
    public record Sound(int hand, Vec3 at, double reach, float damage, double shove, float crossing, int note, int rgb, MagicSkillDefinition skill) {}

    private static final class Live {
        final UUID owner;
        final ServerLevel level;
        final Sound sound;
        final Burst burst;
        final Set<UUID> met = new HashSet<>();
        final Map<Live, Double> crossed = new HashMap<>();
        final Map<Live, Set<UUID>> met4 = new HashMap<>();
        int age;

        Live(ServerPlayer owner, Sound sound) {
            this.owner = owner.getUUID();
            this.level = owner.serverLevel();
            this.sound = sound;
            this.burst = new Burst(sound.at(), sound.reach(), Burst.SPEED);
        }
    }

    private static final List<Live> LIVE = new ArrayList<>();

    private BurstService() {}

    public static void loose(ServerPlayer owner, Sound sound) {
        long theirs = LIVE.stream().filter(live -> live.owner.equals(owner.getUUID())).count();
        if (theirs >= MOST) {
            LIVE.remove(LIVE.stream().filter(live -> live.owner.equals(owner.getUUID())).findFirst().orElseThrow());
        }
        LIVE.add(new Live(owner, sound));
        show(owner.serverLevel(), new ResoundShowPayload(Kind.SHELL, owner.getId(), sound.hand(), sound.at(), Vec3.ZERO, (float) sound.reach(), 0.0F,
                (float) Burst.SPEED, sound.note(), sound.rgb()));
        notes(owner.serverLevel(), sound.at(), sound.rgb(), 4);
    }

    static void show(ServerLevel level, ResoundShowPayload payload) {
        Vec3 at = payload.from();
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, SEEN + payload.reach(), payload);
    }

    static void notes(ServerLevel level, Vec3 at, int rgb, int count) {
        TintedParticleOptions options = new TintedParticleOptions(MagicalParticles.NOTE.get(), rgb, 1.1F);
        for (int i = 0; i < count; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            level.sendParticles(options, at.x, at.y, at.z, 0, Math.cos(angle) * 0.16D, 0.08D + 0.1D * level.random.nextDouble(), Math.sin(angle) * 0.16D, 1.0D);
        }
    }

    public static void forget(UUID owner) {
        LIVE.removeIf(live -> live.owner.equals(owner));
    }

    public static void clear() {
        LIVE.clear();
    }

    public static int live() {
        return LIVE.size();
    }

    public static void tick(MinecraftServer server) {
        if (LIVE.isEmpty()) {
            return;
        }
        for (Live live : List.copyOf(LIVE)) {
            ServerPlayer owner = server.getPlayerList().getPlayer(live.owner);
            if (owner == null || owner.level() != live.level || !owner.isAlive()) {
                LIVE.remove(live);
                continue;
            }
            double before = live.burst.radius(live.age);
            live.age++;
            double now = live.burst.radius(live.age);
            if (now > before) {
                run(owner, live, before, now);
            }
        }
        for (int i = 0; i < LIVE.size(); i++) {
            for (int j = i + 1; j < LIVE.size(); j++) {
                cross(server, LIVE.get(i), LIVE.get(j));
            }
        }
        LIVE.removeIf(live -> {
            if (live.age < live.burst.life()) {
                return false;
            }
            LIVE.forEach(other -> {
                other.crossed.remove(live);
                other.met4.remove(live);
            });
            return true;
        });
    }

    private static void run(ServerPlayer owner, Live live, double before, double now) {
        Vec3 at = live.burst.at();
        for (LivingEntity body : KinesisService.enemies(owner, new AABB(at, at).inflate(now),
                found -> !live.met.contains(found.getUUID()) && live.burst.meets(found.getBoundingBox(), before, now))) {
            if (!heard(live.level, at, body)) {
                continue;
            }
            live.met.add(body.getUUID());
            ResoundService.learn(owner);
            body.invulnerableTime = 0;
            SkillTargets.hurt(live.level, owner, body, live.sound.damage() * live.burst.share(body.getBoundingBox()), live.sound.skill(), false);
            if (live.sound.shove() > 0.0D && body.isAlive() && !UnwakingCapabilities.controlled(body)) {
                Vec3 out = body.getBoundingBox().getCenter().subtract(at);
                Vec3 way = out.lengthSqr() < 0.04D ? owner.getLookAngle() : out.normalize();
                KinesisService.impel(body, body.getDeltaMovement().add(way.scale(live.sound.shove())).add(0.0D, 0.12D, 0.0D));
            }
        }
    }

    /** Nothing solid stands between. */
    static boolean heard(ServerLevel level, Vec3 at, LivingEntity body) {
        Vec3 centre = body.getBoundingBox().getCenter();
        return body.getBoundingBox().contains(at)
                || level.clip(new ClipContext(at, centre, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getType() == HitResult.Type.MISS;
    }

    private static void cross(MinecraftServer server, Live one, Live other) {
        if (one.sound.hand() == 0 || other.sound.hand() == 0 || one.sound.hand() == other.sound.hand() || one.level != other.level || !one.owner.equals(other.owner)) {
            return;
        }
        Crossing ring = Crossing.of(one.burst.at(), one.burst.radius(one.age), other.burst.at(), other.burst.radius(other.age));
        if (ring == null) {
            return;
        }
        ServerPlayer owner = server.getPlayerList().getPlayer(one.owner);
        Double before = one.crossed.put(other, ring.radius());
        if (before == null) {
            one.level.playSound(null, ring.centre().x, ring.centre().y, ring.centre().z, MagicalSounds.RESOUND_RING.get(), SoundSource.PLAYERS, 1.4F, 1.3F);
        }
        Live loud = one.sound.damage() >= other.sound.damage() ? one : other;
        Set<UUID> met = one.met4.computeIfAbsent(other, key -> new HashSet<>());
        double from = before == null ? 0.0D : before;
        for (LivingEntity body : KinesisService.enemies(owner, new AABB(ring.centre(), ring.centre()).inflate(ring.radius() + 2.0D),
                found -> !met.contains(found.getUUID()) && ring.meets(found.getBoundingBox(), from))) {
            if (!heard(one.level, one.burst.at(), body) && !heard(one.level, other.burst.at(), body)) {
                continue;
            }
            met.add(body.getUUID());
            body.invulnerableTime = 0;
            SkillTargets.hurt(one.level, owner, body, loud.sound.damage() * loud.sound.crossing(), loud.sound.skill(), false);
            notes(one.level, body.getBoundingBox().getCenter(), loud.sound.rgb(), 6);
        }
    }
}
