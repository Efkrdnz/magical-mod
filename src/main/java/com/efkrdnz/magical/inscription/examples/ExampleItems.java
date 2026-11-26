package com.efkrdnz.magical.inscription.examples;

import com.efkrdnz.magical.inscription.ChargeCodec;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.DesignFile;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.magic.incantation.StaffTier;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.efkrdnz.magical.registry.MagicalItems;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What an example is cut into when nobody hands it an item, and the cutting itself. */
public final class ExampleItems {
    /** Who an example's inscription says cut it. */
    public static final String ENGRAVER = "Example";

    private ExampleItems() {
    }

    /** A netherite blade, head, staff or piece of armour, a plain shield, or a blank. */
    public static ItemStack defaultStack(PlateKind plate) {
        return switch (plate) {
            case BLADE -> new ItemStack(Items.NETHERITE_SWORD);
            case HEAD -> new ItemStack(Items.NETHERITE_AXE);
            case SHAFT -> new ItemStack(MagicalItems.staff(StaffTier.NETHERITE).get());
            case BOSS -> new ItemStack(Items.SHIELD);
            case HELM -> new ItemStack(Items.NETHERITE_HELMET);
            case CHEST -> new ItemStack(Items.NETHERITE_CHESTPLATE);
            case LEGS -> new ItemStack(Items.NETHERITE_LEGGINGS);
            case BOOTS -> new ItemStack(Items.NETHERITE_BOOTS);
            case SHELL -> new ItemStack(MagicalItems.INSCRIBED_SHELL.get());
            case SLAB -> new ItemStack(MagicalItems.INSCRIBED_SLAB.get());
            case CHARM -> new ItemStack(MagicalItems.INSCRIBED_CHARM.get());
            case CORE -> new ItemStack(MagicalItems.MACHINE_CORE.get());
        };
    }

    /** The example cut into its default item. */
    public static ItemStack cut(DesignFile.Entry entry) {
        return cut(defaultStack(entry.plate()), entry, ENGRAVER, stableId(entry));
    }

    /**
     * Cuts the example into this stack, unpaid and with no verses taken, and fills its slots, as the
     * preset command does. The same example always has the same id, so two copies of a tab's item stack.
     */
    public static ItemStack cut(ItemStack stack, DesignFile.Entry entry, String engraver, UUID id) {
        stack.set(MagicalDataComponents.INSCRIPTION.get(), new Inscription(id, engraver, entry.drawing()));
        ChargeCodec.set(stack, Charge.EMPTY.filled(Inscription.of(stack).circuit()));
        return stack;
    }

    public static UUID stableId(DesignFile.Entry entry) {
        return UUID.nameUUIDFromBytes(("magical:inscription_example/" + entry.key()).getBytes(StandardCharsets.UTF_8));
    }
}
