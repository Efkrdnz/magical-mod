package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Carry;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Where on somebody an item runs, in the order the key looks for one: the hands, the charms of the hotbar,
 * what is worn from the head down. Saved nowhere and sent by its ordinal.
 */
public enum Place {
    MAIN(EquipmentSlot.MAINHAND, -1),
    OFF(EquipmentSlot.OFFHAND, -1),
    BAR_1(null, 0),
    BAR_2(null, 1),
    BAR_3(null, 2),
    BAR_4(null, 3),
    BAR_5(null, 4),
    BAR_6(null, 5),
    BAR_7(null, 6),
    BAR_8(null, 7),
    BAR_9(null, 8),
    HEAD(EquipmentSlot.HEAD, -1),
    CHEST(EquipmentSlot.CHEST, -1),
    LEGS(EquipmentSlot.LEGS, -1),
    FEET(EquipmentSlot.FEET, -1);

    private static final Place[] ALL = values();

    private final EquipmentSlot slot;
    private final int bar;

    Place(EquipmentSlot slot, int bar) {
        this.slot = slot;
        this.bar = bar;
    }

    public ItemStack stack(LivingEntity holder) {
        if (slot != null) {
            return holder.getItemBySlot(slot);
        }
        return holder instanceof Player player ? player.getInventory().getItem(bar) : ItemStack.EMPTY;
    }

    public boolean isHand() {
        return this == MAIN || this == OFF;
    }

    /** Whether a thing kept in this way runs here. A charm in the main hand is in the hotbar already. */
    public boolean runs(Carry carry) {
        return switch (carry) {
            case HAND, SHELL -> isHand();
            case WORN -> slot != null && !isHand();
            case CHARM -> bar >= 0 || this == OFF;
            case SLAB, MACHINE -> false;
        };
    }

    /** What is cut into the stack here, or null when it does not run here. */
    public Inscription running(LivingEntity holder) {
        Inscription inscription = Inscription.of(stack(holder));
        return inscription != null && runs(inscription.design().plate().carry()) ? inscription : null;
    }

    /** Where what it casts comes out: the hand, or the plate of what is worn. */
    public Vec3 at(LivingEntity holder) {
        return isHand() ? out(holder, 0.95D, 0.42D, 0.34D) : before(holder, 0.75D);
    }

    /** Where what it throws off is seen: at the end of the item, clear of its holder's own eyes. */
    public Vec3 end(LivingEntity holder) {
        return isHand() ? out(holder, 1.35D, 0.55D, 0.45D) : before(holder, this == HEAD ? 1.3D : 0.9D);
    }

    private Vec3 out(LivingEntity holder, double forward, double aside, double down) {
        float yaw = holder.getYRot() * Mth.DEG_TO_RAD;
        boolean right = (this == MAIN) == (holder.getMainArm() == HumanoidArm.RIGHT);
        Vec3 across = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw)).scale(right ? aside : -aside);
        return holder.getEyePosition().add(holder.getLookAngle().scale(forward)).add(across).add(0.0D, -down, 0.0D);
    }

    /** In front of where it is worn. */
    private Vec3 before(LivingEntity holder, double forward) {
        double up = switch (this) {
            case HEAD -> 0.92D;
            case LEGS -> 0.42D;
            case FEET -> 0.12D;
            default -> 0.68D;
        };
        float yaw = holder.yBodyRot * Mth.DEG_TO_RAD;
        return holder.position().add(-Mth.sin(yaw) * forward, holder.getBbHeight() * up, Mth.cos(yaw) * forward);
    }

    public static Place of(int ordinal) {
        return ordinal >= 0 && ordinal < ALL.length ? ALL[ordinal] : MAIN;
    }

    public static Place[] all() {
        return ALL;
    }
}
