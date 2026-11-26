package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.forge.ForgeMaterials;
import com.efkrdnz.magical.forge.WeaponClass;
import com.efkrdnz.magical.forge.chain.ForgeMaterial;
import com.efkrdnz.magical.inscription.core.MaterialRow;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.item.StaffItem;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Repairable;
import net.neoforged.neoforge.common.Tags;

/** Which grid an item gives an engraver, and what its material can carry. */
public final class Plates {
    private Plates() {
    }

    /** The plate of this item, or null when nothing can be cut into it. */
    public static PlateKind of(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxStackSize() != 1 || stack.getCount() != 1) {
            return null;
        }
        Optional<WeaponClass> weapon = ForgeMaterials.weaponClass(stack);
        if (weapon.isPresent()) {
            return weapon.get() == WeaponClass.AXE ? PlateKind.HEAD : PlateKind.BLADE;
        }
        Item item = stack.getItem();
        PlateKind blank = blank(item);
        if (blank != null) {
            return blank;
        }
        if (item instanceof SwordItem) {
            return PlateKind.BLADE;
        }
        if (item instanceof AxeItem || item instanceof MaceItem || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS)
                || stack.is(ItemTags.HOES)) {
            return PlateKind.HEAD;
        }
        if (item instanceof BowItem || item instanceof CrossbowItem || item instanceof TridentItem || item instanceof StaffItem) {
            return PlateKind.SHAFT;
        }
        if (item instanceof ShieldItem || stack.is(Tags.Items.TOOLS_SHIELD)) {
            return PlateKind.BOSS;
        }
        return worn(stack);
    }

    /** What was made to be cut into and nothing else. */
    private static PlateKind blank(Item item) {
        if (item instanceof InscribedShellItem) {
            return PlateKind.SHELL;
        }
        if (item instanceof InscribedSlabItem) {
            return PlateKind.SLAB;
        }
        if (item instanceof MachineCoreItem) {
            return PlateKind.CORE;
        }
        return item instanceof InscribedCharmItem ? PlateKind.CHARM : null;
    }

    private static PlateKind worn(ItemStack stack) {
        if (stack.is(ItemTags.HEAD_ARMOR)) {
            return PlateKind.HELM;
        }
        if (stack.is(ItemTags.CHEST_ARMOR)) {
            return PlateKind.CHEST;
        }
        if (stack.is(ItemTags.LEG_ARMOR)) {
            return PlateKind.LEGS;
        }
        return stack.is(ItemTags.FOOT_ARMOR) ? PlateKind.BOOTS : null;
    }

    public static MaterialRow material(ItemStack stack) {
        PlateKind blank = blank(stack.getItem());
        if (blank != null) {
            return switch (blank) {
                case SHELL -> MaterialRow.SHELL;
                case SLAB -> MaterialRow.SLAB;
                case CORE -> MaterialRow.CORE;
                default -> MaterialRow.CHARM;
            };
        }
        ForgeMaterial forged = ForgeMaterials.detect(stack);
        MaterialRow row = switch (forged) {
            case STONE -> MaterialRow.STONE;
            case IRON -> MaterialRow.IRON;
            case GOLD -> MaterialRow.GOLD;
            case DIAMOND -> MaterialRow.DIAMOND;
            case NETHERITE -> MaterialRow.NETHERITE;
            default -> MaterialRow.PLAIN;
        };
        if (ForgeMaterials.catalogue(stack).isPresent()) {
            return MaterialRow.NETHERITE;
        }
        return row == MaterialRow.PLAIN ? repaired(stack) : row;
    }

    /** Armour is made of what mends it. */
    private static MaterialRow repaired(ItemStack stack) {
        Repairable repairable = stack.get(DataComponents.REPAIRABLE);
        TagKey<Item> with = repairable == null ? null : repairable.items().unwrapKey().orElse(null);
        if (ItemTags.REPAIRS_NETHERITE_ARMOR.equals(with)) {
            return MaterialRow.NETHERITE;
        }
        if (ItemTags.REPAIRS_DIAMOND_ARMOR.equals(with)) {
            return MaterialRow.DIAMOND;
        }
        if (ItemTags.REPAIRS_GOLD_ARMOR.equals(with)) {
            return MaterialRow.GOLD;
        }
        boolean iron = ItemTags.REPAIRS_IRON_ARMOR.equals(with) || ItemTags.REPAIRS_CHAIN_ARMOR.equals(with);
        return iron ? MaterialRow.IRON : MaterialRow.PLAIN;
    }
}
