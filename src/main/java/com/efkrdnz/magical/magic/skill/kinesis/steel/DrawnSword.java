package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.steel.BlockSword;
import com.efkrdnz.magical.magic.kinesis.steel.DrawnTrait;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a sword that was drawn out of something is: of which creature, or of which blocks. Carried on the stack that
 * stands for it, which is never anybody's item.
 *
 * @param entity the creature's id in its level while it lived, so that its own skin is known; -1 for ground
 * @param states of the blocks, in the order of the places of {@link BlockSword}
 */
public record DrawnSword(DrawnTrait trait, ResourceLocation type, int entity, List<Integer> states) {
    public static final Codec<DrawnSword> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.xmap(DrawnTrait::byOrdinal, DrawnTrait::ordinal).fieldOf("trait").forGetter(DrawnSword::trait),
            ResourceLocation.CODEC.fieldOf("type").forGetter(DrawnSword::type),
            Codec.INT.optionalFieldOf("entity", -1).forGetter(DrawnSword::entity),
            Codec.INT.listOf().optionalFieldOf("states", List.of()).forGetter(DrawnSword::states)).apply(instance, DrawnSword::new));
    public static final StreamCodec<ByteBuf, DrawnSword> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(DrawnTrait::byOrdinal, DrawnTrait::ordinal), DrawnSword::trait,
            ResourceLocation.STREAM_CODEC, DrawnSword::type,
            ByteBufCodecs.VAR_INT, DrawnSword::entity,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(1024)), DrawnSword::states, DrawnSword::new);

    private static final ResourceLocation HIT = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "drawn_sword");
    private static final String NAMED = "item.magical.drawn_sword";

    public DrawnSword {
        states = List.copyOf(states);
    }

    /** Null for a stack that is not one. */
    public static DrawnSword of(ItemStack stack) {
        return stack.get(MagicalDataComponents.DRAWN_SWORD.get());
    }

    public static boolean isGround(ItemStack stack) {
        DrawnSword sword = of(stack);
        return sword != null && sword.trait == DrawnTrait.GROUND;
    }

    public BlockSword blocks() {
        return BlockSword.of(Math.max(BlockSword.LEAST, states.size()));
    }

    public static ItemStack out(LivingEntity body) {
        DrawnSword sword = new DrawnSword(DrawnTraits.of(body), BuiltInRegistries.ENTITY_TYPE.getKey(body.getType()), body.getId(), List.of());
        return made(sword, DrawnTrait.hit(body.getMaxHealth()), Component.translatable(NAMED, body.getDisplayName()));
    }

    static ItemStack of(List<BlockState> states, Component of) {
        DrawnSword sword = new DrawnSword(DrawnTrait.GROUND, ResourceLocation.withDefaultNamespace("air"), -1, states.stream().map(Block::getId).toList());
        return made(sword, BlockSword.of(states.size()).hit(), Component.translatable(NAMED, of));
    }

    private static ItemStack made(DrawnSword sword, double hit, Component name) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        stack.set(MagicalDataComponents.DRAWN_SWORD.get(), sword);
        stack.set(DataComponents.ITEM_NAME, name);
        // The bare hand is one of it.
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(HIT, hit - 1.0D, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build());
        return stack;
    }
}
