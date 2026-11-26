package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.examples.ExampleShelf;
import com.efkrdnz.magical.network.InscriptionExamplesPayload;
import com.efkrdnz.magical.registry.MagicalCreativeTabs;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.CreativeModeTab;

/** Takes the examples the server sent, and builds the creative tab of them again so it shows them. */
public final class ClientExamples {
    private ClientExamples() {
    }

    public static void accept(InscriptionExamplesPayload payload) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (int i = 0; i < payload.keys().size(); i++) {
            texts.put(payload.keys().get(i), payload.texts().get(i));
        }
        ExampleShelf.setClient(texts);
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        // The creative screen only rebuilds a tab when its parameters change, and a reload changes none.
        MagicalCreativeTabs.INSCRIPTION_EXAMPLES.get().buildContents(new CreativeModeTab.ItemDisplayParameters(
                player.connection.enabledFeatures(), player.canUseGameMasterBlocks() && minecraft.options.operatorItemsTab().get(),
                player.level().registryAccess()));
    }
}
