package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.forge.weapon.MagicalWeapons;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.registry.MagicalItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;

/** Where the plate of an item that is a shape and not a picture lies, in its own model. Written by hand, one a shape. */
record WrittenPlate(PlatePlacement placement, PlateFrame frame) {
    private static final float PX = 1.0F / 16.0F;

    /** Vanilla's shield stands upright about its middle, its face two sixteenths before it. */
    private static final WrittenPlate SHIELD = new WrittenPlate(
            PlatePlacement.written(PlateKind.BOSS, 11.4F / 13.0F * PX, 0.0F, 0.0F, 1.0F, 0.0F, cell -> true),
            PlateFrame.upright(0.0F, 0.0F, 0.0F, 2.0F * PX, false));

    /** Vanilla's trident hangs from its tip, its pole one sixteenth thick: only the middle row of a shaft is on it. */
    private static final WrittenPlate TRIDENT = new WrittenPlate(
            PlatePlacement.written(PlateKind.SHAFT, 0.95F * PX, 0.0F, -14.5F * PX, 0.0F, -1.0F, cell -> PlateKind.SHAFT.y(cell) == 2),
            new PlateFrame(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.5F * PX, true));

    /** Duskfall's blade, from its heel to its point. */
    private static final WrittenPlate DUSKFALL = new WrittenPlate(
            PlatePlacement.written(PlateKind.BLADE, 0.53F * PX, 8.25F * PX, 1.0F - 24.0F * PX, 0.0F, -1.0F,
                    cell -> onDuskfall(PlateKind.BLADE.x(cell), PlateKind.BLADE.y(cell))),
            PlateFrame.upright(0.0F, 1.0F, 0.5F, 0.75F * PX, true));

    /** Its blade is not as wide everywhere: the rows along its edges are on it only where it is. */
    private static boolean onDuskfall(int x, int y) {
        return switch (y) {
            case 0 -> x >= 18;
            case 4 -> x <= 9 || x >= 12;
            default -> true;
        };
    }

    /** The plate of this stack's shape, or null for one nobody has written. */
    static WrittenPlate of(ItemStack stack, PlateKind plate) {
        if (plate == PlateKind.BOSS && stack.getItem() instanceof ShieldItem) {
            return SHIELD;
        }
        if (plate == PlateKind.SHAFT && stack.getItem() instanceof TridentItem) {
            return TRIDENT;
        }
        boolean duskfall = plate == PlateKind.BLADE && stack.is(MagicalItems.weapon(MagicalWeapons.DUSKFALL.id()).get());
        return duskfall ? DUSKFALL : null;
    }
}
