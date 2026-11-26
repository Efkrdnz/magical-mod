package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The game's own two bows as they look drawn, which an item nobody is using does not show. Another mod's is shown as it is. */
public final class DrawnBows {
    private static final int STEPS = 3;

    private DrawnBows() {}

    public static ItemStack of(ItemStack stack, WeaponKind kind, double drawn) {
        boolean isBow = stack.is(Items.BOW);
        if (!isBow && !stack.is(Items.CROSSBOW) || drawn < 0.05D) {
            return stack;
        }
        String name = isBow ? "bow" : "crossbow";
        String step = !isBow && drawn >= 1.0D ? "loaded" : String.valueOf(Math.min(STEPS - 1, (int) (drawn * STEPS)));
        ItemStack shown = stack.copy();
        shown.set(DataComponents.ITEM_MODEL, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "swordhand_" + name + "_" + step));
        return shown;
    }
}
