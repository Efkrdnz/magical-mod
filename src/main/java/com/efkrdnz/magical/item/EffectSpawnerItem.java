package com.efkrdnz.magical.item;

import com.efkrdnz.magical.entity.TowerAuraEntity;
import com.efkrdnz.magical.entity.UnstableCoreEntity;
import com.efkrdnz.magical.network.OpenEffectSpawnerPayload;
import com.efkrdnz.magical.network.PlaceEffectPayload;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Places one of the drawn effects ({@link EffectSpawnKind}) - the Unstable Core, the Tower Aura - on
 * the clicked face. Right-clicking opens a small screen for the entity's NBT properties first; its
 * Place sends them back, the server checks and clamps them, spawns the effect and the spawner
 * remembers them for next time. Creative with cheats only, as a command block is: these anchors
 * are invisible and unpickable, so they are a builder's tool, not loot.
 */
public final class EffectSpawnerItem extends Item {
    /** How far past the block-interaction range a Place may land, for a player who stepped back. */
    private static final double PLACE_SLACK = 4.0D;

    private final EffectSpawnKind kind;

    public EffectSpawnerItem(EffectSpawnKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public EffectSpawnKind kind() {
        return kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (!player.canUseGameMasterBlocks()) {
            player.displayClientMessage(Component.translatable("message.magical.effect_spawner.creative_only"), true);
            return InteractionResult.FAIL;
        }
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        PacketDistributor.sendToPlayer(player, new OpenEffectSpawnerPayload(kind.ordinal(), pos, saved(context.getItemInHand())));
        return InteractionResult.SUCCESS;
    }

    private float[] saved(ItemStack stack) {
        return kind.read(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.magical.effect_spawner.desc").withStyle(ChatFormatting.GRAY));
        float[] values = saved(stack);
        for (int i = 0; i < values.length; i++) {
            lines.add(Component.translatable(kind.fields().get(i).langKey())
                    .append(": " + format(values[i])).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static String format(float value) {
        return value == Math.rint(value) ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.2f", value);
    }

    /** The screen's Place, on the server: refused unless creative with cheats and within reach. */
    public static void place(ServerPlayer player, PlaceEffectPayload payload) {
        EffectSpawnKind kind = EffectSpawnKind.byOrdinal(payload.kind());
        if (kind == null) {
            return;
        }
        if (!player.canUseGameMasterBlocks()) {
            player.displayClientMessage(Component.translatable("message.magical.effect_spawner.creative_only"), true);
            return;
        }
        BlockPos pos = payload.pos();
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos) || !player.canInteractWithBlock(pos, PLACE_SLACK)) {
            return;
        }
        float[] values = kind.sanitize(payload.values());
        Entity effect = switch (kind) {
            case UNSTABLE_CORE -> UnstableCoreEntity.create(level, pos.getX() + 0.5D, pos.getY() + values[1], pos.getZ() + 0.5D, values[0]);
            case TOWER_AURA -> TowerAuraEntity.create(level, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, values[0], values[2], values[1]);
        };
        level.addFreshEntity(effect);
        remember(player, kind, values);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("message.magical.effect_spawner.placed",
                Component.translatable("entity.magical." + kind.path())), true);
    }

    /** The values go onto the spawner in hand, so its screen opens on them next time. */
    private static void remember(ServerPlayer player, EffectSpawnKind kind, float[] values) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof EffectSpawnerItem spawner && spawner.kind() == kind) {
                CustomData.set(DataComponents.CUSTOM_DATA, stack, kind.write(values));
                return;
            }
        }
    }
}
