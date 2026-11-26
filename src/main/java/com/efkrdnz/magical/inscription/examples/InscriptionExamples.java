package com.efkrdnz.magical.inscription.examples;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.inscription.core.DesignText;
import com.efkrdnz.magical.network.InscriptionExamplesPayload;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Reads {@code data/<namespace>/inscription_designs/*.json} on every reload, so a data pack can add an
 * example or replace one of ours, and hands every player the list on joining and after {@code /reload}.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class InscriptionExamples extends SimplePreparableReloadListener<Map<String, String>> {
    private static final FileToIdConverter FILES = FileToIdConverter.json("inscription_designs");
    private static final ResourceLocation KEY = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "inscription_examples");

    @SubscribeEvent
    public static void onReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(KEY, new InscriptionExamples());
    }

    @SubscribeEvent
    public static void onSync(OnDatapackSyncEvent event) {
        InscriptionExamplesPayload payload = InscriptionExamplesPayload.of(ExampleShelf.server());
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }

    @Override
    protected Map<String, String> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, Resource> file : FILES.listMatchingResources(manager).entrySet()) {
            ResourceLocation id = FILES.fileToId(file.getKey());
            try (Reader reader = file.getValue().openAsReader()) {
                StringBuilder text = new StringBuilder();
                char[] buffer = new char[4096];
                int read;
                while (text.length() <= DesignText.MAX_CHARS && (read = reader.read(buffer)) >= 0) {
                    text.append(buffer, 0, read);
                }
                texts.put(key(id), text.toString());
            } catch (IOException e) {
                MagicalMod.LOGGER.warn("Could not read the inscription example {}", id, e);
            }
        }
        return texts;
    }

    @Override
    protected void apply(Map<String, String> texts, ResourceManager manager, ProfilerFiller profiler) {
        ExampleShelf.setServer(texts);
        int skipped = texts.size() - ExampleShelf.server().size();
        if (skipped > 0) {
            MagicalMod.LOGGER.warn("{} inscription example(s) could not be read and were left out", skipped);
        }
    }

    /** Ours are called by their file; another pack's by namespace and file, since a command word has no colon. */
    static String key(ResourceLocation id) {
        String path = id.getPath().replace('/', '.');
        return id.getNamespace().equals(MagicalMod.MODID) ? path : id.getNamespace() + "." + path;
    }
}
