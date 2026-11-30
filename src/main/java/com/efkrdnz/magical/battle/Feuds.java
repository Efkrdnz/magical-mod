package com.efkrdnz.magical.battle;

import com.efkrdnz.magical.MagicalMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The fights the {@link BattleWandItem} starts: which creature each operator has chosen, and which
 * creature is set on which. Never saved - a fight is a thing to watch now, not a feud a world keeps.
 *
 * <p>A mob's own target goals change its mind (a zombie that sees a player wants the player, and a
 * goal that stops clears the target it set), so the target is put back every {@link #ENFORCE_EVERY}
 * ticks until one of the two is dead, gone, or in another level. Golems are each other's allies until
 * they feud ({@code GolemEntity.considersEntityAsAlly} asks {@link #feuding}).
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class Feuds {
    /** Ticks between putting a fighter's target back. */
    public static final int ENFORCE_EVERY = 5;
    /** How long a chosen creature glows, so you can see which one you picked. */
    private static final int CHOSEN_GLOW = 200;

    private static final Map<UUID, UUID> CHOSEN = new HashMap<>();
    private static final Map<UUID, UUID> FOE = new HashMap<>();

    private Feuds() {}

    /** Whether these two were set on each other. */
    public static boolean feuding(Entity a, Entity b) {
        UUID foe = FOE.get(a.getUUID());
        return foe != null && foe.equals(b.getUUID());
    }

    /** The creature an operator has chosen, if it is still in their level. */
    @Nullable
    public static LivingEntity chosen(ServerPlayer player) {
        UUID id = CHOSEN.get(player.getUUID());
        return id != null && player.serverLevel().getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    /** Left click: this one is the first fighter. */
    public static void choose(ServerPlayer player, LivingEntity first) {
        CHOSEN.put(player.getUUID(), first.getUUID());
        first.addEffect(new MobEffectInstance(MobEffects.GLOWING, CHOSEN_GLOW, 0, false, false));
        tell(player, Component.translatable("message.magical.battle_wand.chosen", first.getDisplayName()));
        player.serverLevel().playSound(null, first.getX(), first.getY(), first.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /** Right click: this one fights the chosen one. False, with the operator told why, when it cannot. */
    public static boolean pit(ServerPlayer player, LivingEntity second) {
        LivingEntity first = chosen(player);
        if (first == null) {
            tell(player, Component.translatable("message.magical.battle_wand.none_chosen").withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (first == second) {
            tell(player, Component.translatable("message.magical.battle_wand.itself").withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (!canFight(first) && !canFight(second)) {
            tell(player, Component.translatable("message.magical.battle_wand.neither", first.getDisplayName(), second.getDisplayName())
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        part(first);
        part(second);
        FOE.put(first.getUUID(), second.getUUID());
        FOE.put(second.getUUID(), first.getUUID());
        CHOSEN.remove(player.getUUID());
        first.removeEffect(MobEffects.GLOWING);
        for (LivingEntity fighter : List.of(first, second)) {
            if (fighter instanceof Mob mob) {
                mob.setPersistenceRequired();
            }
        }
        engage(first, second);
        engage(second, first);
        ServerLevel level = player.serverLevel();
        for (LivingEntity fighter : List.of(first, second)) {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, fighter.getX(), fighter.getY() + fighter.getBbHeight() + 0.3D, fighter.getZ(),
                    3, 0.3D, 0.1D, 0.3D, 0.0D);
        }
        level.playSound(null, second.getX(), second.getY(), second.getZ(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
        Component message = Component.translatable("message.magical.battle_wand.fight", first.getDisplayName(), second.getDisplayName());
        if (!canFight(first) || !canFight(second)) {
            LivingEntity unarmed = canFight(first) ? second : first;
            message = Component.translatable("message.magical.battle_wand.one_sided", first.getDisplayName(), second.getDisplayName(),
                    unarmed.getDisplayName());
        }
        tell(player, message);
        return true;
    }

    /** Sneak and use it on nothing: forget the choice. */
    public static void forget(ServerPlayer player) {
        LivingEntity first = chosen(player);
        if (first != null) {
            first.removeEffect(MobEffects.GLOWING);
        }
        if (CHOSEN.remove(player.getUUID()) != null) {
            tell(player, Component.translatable("message.magical.battle_wand.forgotten").withStyle(ChatFormatting.GRAY));
        }
    }

    /** A creature that has a way to hurt something: a mob with an attack, or a player. */
    static boolean canFight(LivingEntity body) {
        if (body instanceof Player) {
            return true;
        }
        return body instanceof Mob mob && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null;
    }

    /** A fighter set on someone new leaves its old fight, and its old foe is let go. */
    private static void part(LivingEntity body) {
        UUID old = FOE.remove(body.getUUID());
        if (old != null && body.getUUID().equals(FOE.get(old))) {
            FOE.remove(old);
        }
    }

    private static void engage(LivingEntity fighter, LivingEntity foe) {
        if (!(fighter instanceof Mob mob) || !foe.isAlive()) {
            return;
        }
        if (mob.getTarget() != foe) {
            mob.setTarget(foe);
        }
        mob.setLastHurtByMob(foe);
        if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(foe.getUUID());
            neutral.startPersistentAngerTimer();
        }
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (FOE.isEmpty() || server.getTickCount() % ENFORCE_EVERY != 0) {
            return;
        }
        List<UUID> ended = new ArrayList<>();
        for (Map.Entry<UUID, UUID> pair : FOE.entrySet()) {
            Entity fighter = find(server, pair.getKey());
            Entity foe = find(server, pair.getValue());
            if (!(fighter instanceof LivingEntity a) || !(foe instanceof LivingEntity b) || !a.isAlive() || !b.isAlive()
                    || a.level() != b.level()) {
                ended.add(pair.getKey());
                continue;
            }
            engage(a, b);
        }
        for (UUID id : ended) {
            FOE.remove(id);
        }
    }

    @Nullable
    private static Entity find(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                return entity;
            }
        }
        return null;
    }

    /**
     * {@code /magical-debug feud}: what the wand does, for a capture that cannot click - the two
     * creatures nearest the operator within 32 are chosen and set on each other.
     */
    @SubscribeEvent
    public static void onRegisterCommands(net.neoforged.neoforge.event.RegisterCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("magical-debug")
                .requires(source -> source.hasPermission(2))
                .then(net.minecraft.commands.Commands.literal("feud").executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    List<LivingEntity> near = com.efkrdnz.magical.magic.service.Bodies.of(player.serverLevel(), LivingEntity.class,
                            player.getBoundingBox().inflate(32.0D), e -> e != player && e.isAlive() && !(e instanceof Player));
                    near.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player)));
                    if (near.size() < 2) {
                        c.getSource().sendFailure(Component.literal("Two creatures within 32 are needed"));
                        return 0;
                    }
                    choose(player, near.get(0));
                    return pit(player, near.get(1)) ? 1 : 0;
                })));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CHOSEN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        CHOSEN.clear();
        FOE.clear();
    }
}
