package com.efkrdnz.magical.machine;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** What hoppers and pipes may do with the machinery: fill a kiln from any side. */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class MachineEvents {
    private MachineEvents() {
    }

    @SubscribeEvent
    public static void onCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MagicalBlockEntities.MANA_KILN.get(), (kiln, side) -> kiln.handler());
    }
}
