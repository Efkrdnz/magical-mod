package com.efkrdnz.magical.magic.menu;

import com.efkrdnz.magical.registry.MagicalMenus;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Carries the server's dimensions to the fold screen: the ones a fold may reach, and the sealed
 * ones it shows locked. The client cannot read the server's config, so the server sends both.
 */
public final class SpaceWalkerMenu extends AbstractContainerMenu {
    private final List<String> openDimensions;
    private final List<String> sealedDimensions;

    public SpaceWalkerMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, inventory, data.readList(FriendlyByteBuf::readUtf), data.readList(FriendlyByteBuf::readUtf));
    }

    public SpaceWalkerMenu(int containerId, Inventory inventory, List<String> openDimensions, List<String> sealedDimensions) {
        super(MagicalMenus.SPACE_WALKER.get(), containerId);
        this.openDimensions = List.copyOf(openDimensions);
        this.sealedDimensions = List.copyOf(sealedDimensions);
    }

    public static void write(RegistryFriendlyByteBuf buf, List<String> openDimensions, List<String> sealedDimensions) {
        buf.writeCollection(openDimensions, FriendlyByteBuf::writeUtf);
        buf.writeCollection(sealedDimensions, FriendlyByteBuf::writeUtf);
    }

    public List<String> openDimensions() {
        return openDimensions;
    }

    public List<String> sealedDimensions() {
        return sealedDimensions;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
