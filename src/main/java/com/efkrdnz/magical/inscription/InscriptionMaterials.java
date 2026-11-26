package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.inscription.core.Cost;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.registry.MagicalItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The dust, stones and crystals an engraving takes from somebody's pack and gives back to it. */
public final class InscriptionMaterials {
    private InscriptionMaterials() {
    }

    /** Whether engraving costs anything: the config says so and this is not somebody in creative. */
    public static boolean apply(Player player) {
        return MagicalConfig.INSCRIPTION_COSTS.get() && !player.getAbilities().instabuild;
    }

    /** What cutting {@code after} over what is cut now takes or gives; nothing is ever taken when costs are off. */
    public static Cost bill(Inscription before, Design after, boolean costs) {
        Design was = before == null ? null : before.design();
        boolean paid = before != null && before.paid();
        if (costs) {
            return Cost.recut(was, paid, after);
        }
        Cost back = Cost.recut(was, paid, Design.empty(after.plate()));
        return new Cost(0, back.stones(), back.crystals());
    }

    public static int count(Inventory inventory, Item item) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            count += stack.is(item) ? stack.getCount() : 0;
        }
        return count;
    }

    /** Whether the pack holds all that is taken. */
    public static boolean has(Inventory inventory, Cost cost) {
        Cost wanted = cost.taken();
        if (count(inventory, MagicalItems.ETCHING_DUST.get()) < wanted.dust()
                || count(inventory, MagicalItems.CASTER_STONE.get()) < wanted.stones()) {
            return false;
        }
        for (int level = 1; level <= SlotLevels.MAX; level++) {
            if (count(inventory, MagicalItems.slotCrystal(level).get()) < wanted.crystals(level)) {
                return false;
            }
        }
        return true;
    }

    /** Takes what is taken and gives back what is given back. Call {@link #has} first. */
    public static void settle(ServerPlayer player, Cost cost) {
        move(player, MagicalItems.ETCHING_DUST.get(), cost.dust());
        move(player, MagicalItems.CASTER_STONE.get(), cost.stones());
        for (int level = 1; level <= SlotLevels.MAX; level++) {
            move(player, MagicalItems.slotCrystal(level).get(), cost.crystals(level));
        }
    }

    private static void move(ServerPlayer player, Item item, int count) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize() && count > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int take = Math.min(count, stack.getCount());
                stack.shrink(take);
                count -= take;
            }
        }
        for (int left = -count; left > 0; ) {
            int size = Math.min(left, item.getDefaultMaxStackSize());
            ItemStack back = new ItemStack(item, size);
            inventory.add(back);
            if (!back.isEmpty()) {
                player.drop(back, false);
            }
            left -= size;
        }
    }
}
