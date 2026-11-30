package com.efkrdnz.magical.client.model.golem;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.model.geo.GeoFormatException;
import com.efkrdnz.magical.client.model.geo.GeoModel;
import com.efkrdnz.magical.client.model.geo.GeoModelBaker;
import com.efkrdnz.magical.client.model.geo.GeoModelParser;
import com.efkrdnz.magical.magic.MagicAttribute;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * The golem's body, rebuilt on every resource reload, so a Blockbench export dropped into the folder
 * shows up at the next F3+T.
 *
 * <p>{@code assets/magical/models/entity/golem/golem.geo.json} is every golem's model, {@code
 * textures/entity/golem/golem.png} its texture (greyscale: the renderer tints it in the attribute's
 * colour) and {@code golem_glow.png} the layer drawn full bright (the runes, the eyes, the core;
 * transparent elsewhere). An attribute may have its own body: {@code golem_fire.geo.json} with {@code
 * golem_fire.png} and {@code golem_fire_glow.png} is used for Fire golems and the shared one for the
 * rest. A file the parser refuses is logged with the reason and left out.
 */
public final class GolemModels extends SimplePreparableReloadListener<Map<String, GeoModel>> {
    public static final ResourceLocation KEY = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "golem_models");
    public static final String SHARED = "golem";
    /** The titans' own body, if the artist makes one; they wear the common golem's otherwise. */
    public static final String TITAN = "golem_titan";
    private static final String FOLDER = "models/entity/golem";
    private static final String SUFFIX = ".geo.json";

    /** A baked body and its two textures; {@code glow} is null when the export has none. */
    public record Entry(GeoModelBaker.Baked baked, ResourceLocation texture, ResourceLocation glow) {
    }

    private static final Map<String, Entry> ENTRIES = new HashMap<>();
    private static boolean missingLogged;

    @Override
    protected Map<String, GeoModel> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<String, GeoModel> models = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> found : resourceManager.listResources(FOLDER,
                location -> MagicalMod.MODID.equals(location.getNamespace()) && location.getPath().endsWith(SUFFIX)).entrySet()) {
            String path = found.getKey().getPath();
            String name = path.substring(FOLDER.length() + 1, path.length() - SUFFIX.length());
            try (Reader reader = found.getValue().openAsReader()) {
                models.put(name, GeoModelParser.parse(readAll(reader)));
            } catch (IOException | RuntimeException e) {
                MagicalMod.LOGGER.warn("Golem model {} skipped: {}", found.getKey(), e.getMessage());
            }
        }
        return models;
    }

    @Override
    protected void apply(Map<String, GeoModel> models, ResourceManager resourceManager, ProfilerFiller profiler) {
        ENTRIES.clear();
        missingLogged = false;
        for (Map.Entry<String, GeoModel> model : models.entrySet()) {
            String name = model.getKey();
            ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/golem/" + name + ".png");
            ResourceLocation glow = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/golem/" + name + "_glow.png");
            try {
                ENTRIES.put(name, new Entry(GeoModelBaker.bake(model.getValue()), texture,
                        resourceManager.getResource(glow).isPresent() ? glow : null));
            } catch (GeoFormatException e) {
                MagicalMod.LOGGER.warn("Golem model {} skipped: {}", name, e.getMessage());
            }
        }
        MagicalMod.LOGGER.info("Golem models: {} loaded ({})", ENTRIES.size(), ENTRIES.keySet());
    }

    /** The attribute's own body if it has one, else the shared one; null (logged once) when neither loaded. */
    public static Entry get(MagicAttribute attribute) {
        Entry own = ENTRIES.get(SHARED + "_" + attribute.name().toLowerCase(Locale.ROOT));
        if (own != null) {
            return own;
        }
        Entry shared = ENTRIES.get(SHARED);
        if (shared == null && !missingLogged) {
            missingLogged = true;
            MagicalMod.LOGGER.warn("No golem model: expected assets/magical/{}/{}{}", FOLDER, SHARED, SUFFIX);
        }
        return shared;
    }

    /** A titan's body: {@code golem_titan} when there is one, else what a golem of its first attribute wears. */
    public static Entry titan(MagicAttribute attribute) {
        Entry titan = ENTRIES.get(TITAN);
        return titan != null ? titan : get(attribute);
    }

    private static String readAll(Reader reader) throws IOException {
        StringBuilder out = new StringBuilder();
        char[] buffer = new char[4096];
        int read;
        while ((read = reader.read(buffer)) >= 0) {
            out.append(buffer, 0, read);
        }
        return out.toString();
    }
}
