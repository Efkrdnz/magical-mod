package com.efkrdnz.magical.entity.steel;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.steel.Cut;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService;
import com.efkrdnz.magical.magic.sword.SwordImpacts;
import com.efkrdnz.magical.magic.sword.rack.SwordArms;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A pole thrown out of a hand of Swordhand, out and back, or the arrow of a bow in one. Never saved, and never an item. */
public final class HurledWeaponEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(HurledWeaponEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Vector3f> WAY = SynchedEntityData.defineId(HurledWeaponEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(HurledWeaponEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(HurledWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(HurledWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(HurledWeaponEntity.class, EntityDataSerializers.INT);

    public static final int THROWN = 0;
    public static final int HOMING = 1;
    public static final int ARROW = 2;
    public static final int STUCK = 3;

    private static final double CAUGHT = 2.2D;
    private static final int LOST = 160;
    private static final int STAYS = 30;
    private static final double WIDE = 0.45D;

    private final Set<UUID> hit = new HashSet<>();
    private double gone;
    private double amount;
    private double knock;
    private int pierces;
    private boolean burns;
    private int stuckFor;

    public HurledWeaponEntity(EntityType<? extends HurledWeaponEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Out of the hand on that side. */
    public static HurledWeaponEntity hurl(ServerPlayer owner, int side, ItemStack arm, MagicSkillResolvedStats stats, int rung) {
        HurledWeaponEntity thrown = of(owner, arm, THROWN, Swordhand.blade(rung, stats.size()));
        thrown.entityData.set(SIDE, side);
        thrown.amount = stats.damage() * Swordhand.worth(rung, Cut.HURL, WeaponKind.POLE);
        thrown.knock = (0.2D + stats.knockback()) * KinesisLadder.force(rung);
        thrown.pierces = Integer.MAX_VALUE;
        return thrown.put();
    }

    /** Off the string of a bow, drawn so far. */
    public static HurledWeaponEntity loose(ServerPlayer owner, ItemStack bow, WeaponKind kind, double drawn, MagicSkillResolvedStats stats, int rung) {
        HurledWeaponEntity arrow = of(owner, new ItemStack(Items.ARROW), ARROW, 0.8D * Swordhand.blade(rung, stats.size()));
        double tuned = stats.damage() / Math.max(0.1D, MagicContent.SWORDHAND_CUT.baseDamage());
        arrow.amount = Swordhand.arrow(rung, drawn, level(owner, bow, Enchantments.POWER)) * tuned;
        arrow.knock = (0.2D + stats.knockback()) * KinesisLadder.force(rung) * (0.3D + drawn);
        arrow.pierces = kind == WeaponKind.CROSSBOW ? Integer.MAX_VALUE : Swordhand.PIERCES;
        arrow.burns = level(owner, bow, Enchantments.FLAME) > 0;
        return arrow.put();
    }

    private static int level(ServerPlayer owner, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        Holder<Enchantment> holder = owner.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }

    private static HurledWeaponEntity of(ServerPlayer owner, ItemStack stack, int state, double length) {
        HurledWeaponEntity thrown = new HurledWeaponEntity(MagicalEntities.HURLED_WEAPON.get(), owner.serverLevel());
        Vec3 look = owner.getLookAngle();
        thrown.setPos(owner.getEyePosition().add(look.scale(1.2D)).subtract(0.0D, 0.15D, 0.0D));
        thrown.entityData.set(STACK, stack.copyWithCount(1));
        thrown.entityData.set(WAY, look.toVector3f());
        thrown.entityData.set(LENGTH, (float) length);
        thrown.entityData.set(STATE, state);
        thrown.entityData.set(OWNER, owner.getId());
        return thrown;
    }

    private HurledWeaponEntity put() {
        level().addFreshEntity(this);
        return this;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STACK, ItemStack.EMPTY);
        builder.define(WAY, new Vector3f(0.0F, 0.0F, 1.0F));
        builder.define(LENGTH, 4.0F);
        builder.define(STATE, THROWN);
        builder.define(SIDE, HandPair.RIGHT);
        builder.define(OWNER, -1);
    }

    public ItemStack stack() {
        return entityData.get(STACK);
    }

    /** The way its point is. */
    public Vec3 way() {
        return new Vec3(entityData.get(WAY));
    }

    public float length() {
        return entityData.get(LENGTH);
    }

    public int state() {
        return entityData.get(STATE);
    }

    public int ownerId() {
        return entityData.get(OWNER);
    }

    @Override
    public void tick() {
        super.tick();
        if (state() == STUCK) {
            if (!level().isClientSide && ++stuckFor > STAYS) {
                discard();
            }
            return;
        }
        Entity owner = level().getEntity(ownerId());
        Vec3 from = position();
        if (!(level() instanceof ServerLevel level)) {
            setPos(owner != null || state() == ARROW ? onward(from, owner) : from);
            return;
        }
        if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.level() != level || tickCount > LOST) {
            discard();
            return;
        }
        Vec3 to = onward(from, player);
        if (state() == HOMING) {
            setPos(to);
            strike(level, player, from, to);
            if (to.distanceTo(hand(player)) < CAUGHT) {
                discard();
            }
            return;
        }
        out(level, player, from, to);
    }

    private Vec3 onward(Vec3 from, Entity owner) {
        if (state() == ARROW) {
            return from.add(way().scale(Swordhand.SHOT_SPEED));
        }
        if (state() == THROWN) {
            return from.add(way().scale(Swordhand.HURL_SPEED));
        }
        Vec3 home = hand(owner).subtract(from);
        double far = home.length();
        return far <= Swordhand.HURL_SPEED ? from.add(home) : from.add(home.scale(Swordhand.HURL_SPEED / far));
    }

    private Vec3 hand(Entity owner) {
        return ReadyPose.palm(owner.position(), owner.getBbHeight(), owner.getYRot(), entityData.get(SIDE) != HandPair.LEFT);
    }

    private void out(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        Vec3 clear = TowerGuard.clip(level, from, to);
        boolean isEnded = clear != to;
        BlockHitResult wall = level.clip(new ClipContext(from, clear, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean isWalled = wall.getType() != HitResult.Type.MISS;
        Vec3 end = isWalled ? wall.getLocation() : clear;
        setPos(end);
        gone += end.distanceTo(from);
        boolean isSpent = strike(level, player, from, end);
        if (isWalled) {
            SwordImpacts.clang(level, end, Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i()), level.getBlockState(wall.getBlockPos()), SwordArms.accent(stack()));
        }
        if (state() == THROWN) {
            if (isWalled || isEnded || gone >= Swordhand.HURLED) {
                recall();
            }
        } else if (isWalled) {
            entityData.set(STATE, STUCK);
        } else if (isSpent || isEnded || gone >= Swordhand.SHOT) {
            discard();
        }
    }

    /** Back to the hand it came from, from wherever it has got to. */
    public void recall() {
        if (state() == THROWN) {
            hit.clear();
            entityData.set(STATE, HOMING);
        }
    }

    /** True when it has gone through as many as it can. */
    private boolean strike(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        List<LivingEntity> met = KinesisService.enemies(player, new AABB(from, to).inflate(WIDE + 1.0D), body -> !hit.contains(body.getUUID())
                && (body.getBoundingBox().inflate(WIDE).contains(from) || body.getBoundingBox().inflate(WIDE).clip(from, to).isPresent()));
        met.sort(Comparator.comparingDouble(body -> body.distanceToSqr(from)));
        Vec3 along = to.subtract(from).lengthSqr() < 1.0E-6D ? way() : to.subtract(from).normalize();
        for (LivingEntity body : met) {
            hit.add(body.getUUID());
            body.invulnerableTime = 0;
            boolean isArrow = state() == ARROW;
            SwordArms.strike(level, player, body, isArrow ? List.of() : SwordArms.one(stack()), 1, player.damageSources().indirectMagic(this, player),
                    amount, MagicContent.SWORDHAND_CUT.id());
            if (burns) {
                body.igniteForSeconds(5.0F);
            }
            SwordImpacts.cut(level, body.getBoundingBox().getCenter(), along, burns ? SwordArms.FIRE_ACCENT : SwordArms.accent(stack()));
            KinesisService.impel(body, along.scale(knock).add(0.0D, 0.12D, 0.0D));
            SwordhandService.struck(player);
            if (hit.size() >= pierces) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
