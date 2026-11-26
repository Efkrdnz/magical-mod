package com.efkrdnz.magical.client.item;

import com.efkrdnz.magical.item.VerseItem;
import com.efkrdnz.magical.magic.incantation.VerseContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * {@code magical:verse_type}: the type of the verse a verse item carries, in lowercase
 * ({@code projectile}, {@code modifier}, ...), so {@code items/verse.json} picks a tablet per type.
 * Null for a Blank Verse, which falls back.
 */
public record VerseTypeProperty() implements SelectItemModelProperty<String> {

    public static final SelectItemModelProperty.Type<VerseTypeProperty, String> TYPE =
            SelectItemModelProperty.Type.create(MapCodec.unit(new VerseTypeProperty()), Codec.STRING);

    @Nullable
    @Override
    public String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed,
                      ItemDisplayContext displayContext) {
        ResourceLocation id = VerseItem.verseOf(stack);
        return id == null ? null : VerseContent.CATALOGUE.get(id).type().name().toLowerCase(Locale.ROOT);
    }

    @Override
    public SelectItemModelProperty.Type<VerseTypeProperty, String> type() {
        return TYPE;
    }
}
