package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.forge.ForgeMaterials;
import com.efkrdnz.magical.forge.WeaponClass;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.kinesis.steel.DrawnTrait;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;

/** The kind of fighting an item is for: its own archetype, then its class, so that other mods' weapons answer too. */
public final class SwordWeapons {
    private SwordWeapons() {}

    public static WeaponKind kind(ItemStack stack) {
        if (DrawnSword.isGround(stack)) {
            return WeaponKind.GROUND;
        }
        WeaponClass archetype = ForgeMaterials.weaponClass(stack).orElse(null);
        if (archetype != null) {
            return switch (archetype) {
                case AXE -> WeaponKind.AXE;
                case GREATSWORD, SCYTHE -> WeaponKind.GREAT;
                case SPEAR -> WeaponKind.POLE;
                case DAGGER, CLAWS -> WeaponKind.TWIN;
                default -> WeaponKind.SWORD;
            };
        }
        return switch (stack.getItem()) {
            case MaceItem mace -> WeaponKind.MACE;
            case TridentItem trident -> WeaponKind.POLE;
            case CrossbowItem crossbow -> WeaponKind.CROSSBOW;
            case ProjectileWeaponItem bow -> WeaponKind.BOW;
            case AxeItem axe -> WeaponKind.AXE;
            default -> WeaponKind.SWORD;
        };
    }

    /** How long this one is in a hand of that rung. */
    public static double blade(ItemStack stack, int rung, double size) {
        DrawnSword drawn = DrawnSword.of(stack);
        return drawn != null && drawn.trait() == DrawnTrait.GROUND ? drawn.blocks().blade() : Swordhand.blade(rung, size);
    }
}
