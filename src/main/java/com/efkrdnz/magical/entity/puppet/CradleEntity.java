package com.efkrdnz.magical.entity.puppet;

import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.kinesis.GuardRule.Answer;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.puppet.CradleWeb;
import com.efkrdnz.magical.magic.kinesis.puppet.Wire;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.GuardService;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordCuts;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Cat's Cradle: a web of wire shoved along the aim from between a puppeteer's hands, which snaps when it gets there.
 * Every point of every line goes on until it meets something harder than glass, and stays there, so a web through a
 * doorway goes through it in pieces. What it goes through is cut once ({@link FinishService#dicing}); where it is is
 * {@link CradleWeb}, which the client asks too.
 */
public final class CradleEntity extends Entity {
    private static final EntityDataAccessor<Vector3f> WAY = SynchedEntityData.defineId(CradleEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> BORN = SynchedEntityData.defineId(CradleEntity.class, EntityDataSerializers.INT);
    /** Per point of every line, the tick it caught on something as a letter, or a dot while it goes on. */
    private static final EntityDataAccessor<String> STOPS = SynchedEntityData.defineId(CradleEntity.class, EntityDataSerializers.STRING);
    private static final int POINTS = CradleWeb.LINES * 2 * CradleWeb.POINTS;
    private static final char GOES = '.';
    private static final int STEPS = 4;
    /** At most this much of the world goes, and so many bodies are in nine pieces; past that they are in two. */
    public static final int FRAIL_CAP = 600;
    public static final int DICED = 3;
    private static final float FRAIL = 0.5F;
    private static final int REST = 40;
    private static final int REST_BOTH = 100;
    private static final int SCARS = 1200;

    private UUID owner;
    private CradleWeb web;
    private final Set<UUID> struck = new HashSet<>();
    private final Set<UUID> met = new HashSet<>();
    private int diced;
    private ApexTerrain terrain;
    private float damage = 25.0F;
    private char[] stops;

    public CradleEntity(EntityType<? extends CradleEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Out of this wielder's hands, along their aim. */
    public static CradleEntity cast(ServerPlayer player, MagicSkillResolvedStats stats) {
        ServerLevel level = player.serverLevel();
        CradleWeb web = CradleWeb.of(player.getEyePosition(), player.getLookAngle());
        CradleEntity cradle = new CradleEntity(MagicalEntities.CRADLE.get(), level);
        cradle.owner = player.getUUID();
        cradle.damage = (float) stats.damage();
        cradle.setPos(web.from());
        cradle.entityData.set(WAY, web.forward().toVector3f());
        cradle.entityData.set(BORN, (int) level.getGameTime());
        cradle.terrain = new ApexTerrain(level, player, ApexService.terrainModeFor(player), FRAIL_CAP);
        return level.addFreshEntity(cradle) ? cradle : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WAY, new Vector3f(0.0F, 0.0F, 1.0F));
        builder.define(BORN, 0);
        builder.define(STOPS, String.valueOf(GOES).repeat(POINTS));
    }

    // ---- where it is, for both sides ----

    public CradleWeb web() {
        if (web == null || !web.from().equals(position())) {
            web = CradleWeb.at(position(), new Vec3(entityData.get(WAY)));
        }
        return web;
    }

    /** Ticks since it left the hands. */
    public double age(float partial) {
        return level().getGameTime() - entityData.get(BORN) + partial;
    }

    /** The tick a point caught on something, or -1 while it goes on. */
    public int stop(int line, int point) {
        int index = line * CradleWeb.POINTS + point;
        char c = stops != null ? stops[index] : entityData.get(STOPS).charAt(index);
        return c == GOES ? -1 : c - 'a';
    }

    /** Where a point of a line is at a tick. */
    public Vec3 point(int line, int point, double tick) {
        int stop = stop(line, point);
        return web().point(line, point, stop < 0 ? tick : Math.min(tick, stop));
    }

    public boolean isSnapped(float partial) {
        return age(partial) >= CradleWeb.TICKS;
    }

    // ---- the tick ----

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        int age = (int) Math.round(age(0.0F));
        ServerPlayer wielder = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (wielder == null || wielder.level() != level || age > CradleWeb.TICKS + CradleWeb.SNAPPED || terrain == null) {
            finish();
            return;
        }
        if (age < 1 || age > CradleWeb.TICKS) {
            return;
        }
        if (stops == null) {
            stops = entityData.get(STOPS).toCharArray();
        }
        boolean caught = catches(level, age);
        for (int s = 1; s <= STEPS; s++) {
            bodies(wielder, age - 1 + s / (double) STEPS);
        }
        shots(level, wielder, age);
        if (caught) {
            entityData.set(STOPS, new String(stops));
        }
        if (age == CradleWeb.TICKS) {
            Vec3 at = web().centre(age);
            level.playSound(null, at.x, at.y, at.z, MagicalSounds.PUPPET_SNAP.get(), SoundSource.PLAYERS, 1.4F, 0.7F);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 24, CradleWeb.WIDTH * 0.3D, CradleWeb.HEIGHT * 0.3D, 0.2D, 0.1D);
        }
    }

    /** Every point that meets something it cannot go through stays where it was; true if any did. */
    private boolean catches(ServerLevel level, int age) {
        boolean any = false;
        for (int line = 0; line < CradleWeb.LINES * 2; line++) {
            for (int point = 0; point < CradleWeb.POINTS; point++) {
                int index = line * CradleWeb.POINTS + point;
                if (stops[index] != GOES) {
                    continue;
                }
                Vec3 from = web().point(line, point, age - 1);
                Vec3 to = web().point(line, point, age);
                int samples = Math.max(1, (int) Math.ceil(from.distanceTo(to) / 0.4D));
                for (int i = 1; i <= samples; i++) {
                    BlockPos pos = BlockPos.containing(from.lerp(to, i / (double) samples));
                    if (!level.isLoaded(pos) || isHard(level, pos)) {
                        stops[index] = (char) ('a' + age - 1);
                        any = true;
                        break;
                    }
                }
            }
        }
        return any;
    }

    /** Harder than glass: frail things are cut out of its way, while there is room for them. */
    private boolean isHard(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getCollisionShape(level, pos).isEmpty() && !state.getFluidState().isEmpty()) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness >= 0.0F && hardness <= FRAIL || state.is(Blocks.COBWEB)) {
            if (terrain.canSpend() && terrain.carve(pos)) {
                level.levelEvent(2001, pos, Block.getId(state));
                return false;
            }
            // No room left to cut it, or not ours to cut: a pane still stands in its way, a flower never did.
            return !state.getCollisionShape(level, pos).isEmpty() || state.is(Blocks.COBWEB);
        }
        return !state.getCollisionShape(level, pos).isEmpty();
    }

    private void bodies(ServerPlayer wielder, double tick) {
        Vec3 centre = web().centre(tick);
        AABB round = new AABB(centre, centre).inflate(CradleWeb.WIDTH * 0.6D).expandTowards(web().forward().scale(3.0D));
        for (LivingEntity body : KinesisService.enemies(wielder, round, body -> !struck.contains(body.getUUID()) && !FinishService.has(body))) {
            AABB box = body.getBoundingBox();
            for (int line = 0; line < CradleWeb.LINES * 2; line++) {
                if (meets(line, box, tick)) {
                    struck.add(body.getUUID());
                    cut(wielder, body, line);
                    break;
                }
            }
        }
    }

    private boolean meets(int line, AABB box, double tick) {
        for (int point = 0; point + 1 < CradleWeb.POINTS; point++) {
            Vec3 a = point(line, point, tick);
            Vec3 b = point(line, point + 1, tick);
            if (box.contains(a) || box.contains(b) || box.clip(a, b).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private void cut(ServerPlayer wielder, LivingEntity body, int line) {
        Vec3 at = body.getBoundingBox().getCenter();
        DamageSource source = wielder.damageSources().indirectMagic(wielder, wielder);
        Runnable deal = () -> {
            body.invulnerableTime = 0;
            MagicDamageService.hurt(body, source, damage, MagicContent.PUPPET_CRADLE.id());
        };
        if (diced < DICED) {
            FinishService.dicing(wielder, body, new Wire.Crossing(at, web().forward(), web().forward(), 1.0D), deal);
            if (FinishService.has(body) || !body.isAlive()) {
                // Only what it killed counts against the three it dices.
                diced++;
            }
        } else {
            // One line of it: one across sweeps a level plane, one up and down a standing one.
            Vec3 normal = line < CradleWeb.LINES ? web().up() : web().right();
            FinishService.severing(wielder, body, new Wire.Crossing(at, normal, web().forward(), 1.0D), deal);
        }
        level().playSound(null, at.x, at.y, at.z, MagicalSounds.PUPPET_WIRE.get(), SoundSource.PLAYERS, 1.2F, 0.8F + 0.3F * random.nextFloat());
    }

    /** A shot in it is two halves of one, and a spell is met as Guard would meet it. */
    private void shots(ServerLevel level, ServerPlayer wielder, int age) {
        Vec3 centre = web().centre(age);
        AABB round = new AABB(centre, centre).inflate(CradleWeb.WIDTH * 0.6D);
        for (Entity entity : Bodies.around(level, wielder, round, entity -> entity instanceof Projectile || entity instanceof CounterableSkillThreat)) {
            if (met.contains(entity.getUUID())) {
                continue;
            }
            Vec3 step = GuardService.step(entity);
            AABB box = entity.getBoundingBox().inflate(0.3D);
            AABB next = step == null ? box : box.move(step);
            boolean in = false;
            for (int line = 0; line < CradleWeb.LINES * 2 && !in; line++) {
                in = meets(line, box, age) || meets(line, next, age);
            }
            if (!in) {
                continue;
            }
            met.add(entity.getUUID());
            if (entity instanceof CounterableSkillThreat threat) {
                meet(wielder, threat);
            } else if (entity instanceof Projectile shot && step != null && GuardService.mayCatch(wielder, shot)) {
                SwordCuts.halves(level, ItemStack.EMPTY, shot, step);
            }
        }
    }

    private void meet(ServerPlayer wielder, CounterableSkillThreat threat) {
        if (!GuardService.mayMeet(wielder, threat)) {
            return;
        }
        Answer answer = GuardService.answer(wielder, threat.counterPower());
        if (answer == Answer.NONE) {
            return;
        }
        Vec3 at = threat.counterEntity().getBoundingBox().getCenter();
        PrimordialService.quell(threat.counterEntity());
        ReadyHands.spend(wielder, HandPair.BOTH, answer == Answer.BRACE ? REST_BOTH : REST, false);
        level().playSound(null, at.x, at.y, at.z, MagicalSounds.PUPPET_SNAP.get(), SoundSource.PLAYERS, 1.0F, 1.3F);
    }

    private void finish() {
        close();
        discard();
    }

    /** What it took of the world is given back, if it was only lent. */
    private void close() {
        if (terrain != null) {
            terrain.finish(SCARS, null);
            terrain = null;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            close();
        }
        super.remove(reason);
    }

    // ---- what it is not ----

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
}
