package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.ChargeCodec;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.mixin.ItemStackRenderStateAccessor;
import com.efkrdnz.magical.mixin.LayerRenderStateAccessor;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Adds what is cut into an item to how it is drawn. A flat picture wears it, and a shape whose plate is written. */
public final class InscriptionLayer {
    private static final int KEPT = 64;
    private static final float THIN = 1.0F / 16.0F;

    /** {@code on} is the picture or the shape it is laid on. */
    private record Key(UUID id, Set<Integer> scorched, Object on) {
    }

    /** What is drawn: the lines, what is in the item, and whether any of it is alight. */
    record Drawn(PlateMesh mesh, PlateFrame frame, Inscription inscription, Charge charge) {
    }

    private static final Map<BakedModel, SpriteContents> PICTURES = new WeakHashMap<>();
    private static final Set<BakedModel> SOLID = java.util.Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<Key, PlateMesh> MESHES = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, PlateMesh> eldest) {
            return size() > KEPT;
        }
    };

    private InscriptionLayer() {
    }

    public static void add(ItemStackRenderState state, ItemStack stack) {
        Inscription inscription = state.isEmpty() ? null : Inscription.of(stack);
        if (inscription == null || inscription.design().isEmpty()) {
            return;
        }
        BakedModel model = ((LayerRenderStateAccessor) ((ItemStackRenderStateAccessor) state).magical$layers()[0]).magical$model();
        SpriteContents picture = model == null ? null : picture(model);
        WrittenPlate written = picture != null || model == null ? null : WrittenPlate.of(stack, inscription.design().plate());
        if (picture == null && written == null) {
            return;
        }
        Charge charge = ChargeCodec.of(stack);
        PlateMesh mesh = MESHES.computeIfAbsent(new Key(inscription.id(), charge.scorched(), picture == null ? written : picture),
                key -> picture == null ? mesh(inscription, charge, written.placement()) : mesh(inscription, charge, picture));
        if (mesh.placement() != null) {
            PlateFrame frame = picture == null ? written.frame() : PlateFrame.PICTURE;
            state.newLayer().setupSpecialModel(InscriptionLayerRenderer.INSTANCE, new Drawn(mesh, frame, inscription, charge), model);
        }
    }

    static PlateMesh mesh(Inscription inscription, Charge charge, PlatePlacement placement) {
        return new PlateMesh(inscription.circuit(charge.scorched()), inscription.design(), inscription.drawing().flourish(), placement);
    }

    /** What is cut into something laid in this place, made once. */
    static PlateMesh laid(Inscription inscription, Charge charge, PlatePlacement placement) {
        return MESHES.computeIfAbsent(new Key(inscription.id(), charge.scorched(), placement), key -> mesh(inscription, charge, placement));
    }

    private static PlateMesh mesh(Inscription inscription, Charge charge, SpriteContents picture) {
        int width = picture.width();
        int height = picture.height();
        boolean[] drawn = new boolean[width * height];
        for (int i = 0; i < drawn.length; i++) {
            drawn[i] = !picture.isTransparent(0, i % width, i / width);
        }
        return mesh(inscription, charge, PlatePlacement.on(inscription.design().plate(), drawn, width, height));
    }

    /** The picture this model is a flat cut-out of, or null for one that is a shape. */
    private static SpriteContents picture(BakedModel model) {
        SpriteContents known = PICTURES.get(model);
        if (known != null || SOLID.contains(model)) {
            return known;
        }
        SpriteContents found = flat(model.getQuads(null, null, RandomSource.create(42L), ModelData.EMPTY, null));
        if (found == null) {
            SOLID.add(model);
        } else {
            PICTURES.put(model, found);
        }
        return found;
    }

    private static SpriteContents flat(List<BakedQuad> quads) {
        TextureAtlasSprite front = null;
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            for (int i = 0; i < 4; i++) {
                if (Math.abs(Float.intBitsToFloat(vertices[i * stride + 2]) - 0.5F) > THIN) {
                    return null;
                }
            }
            front = front == null && quad.getDirection() == Direction.SOUTH ? quad.getSprite() : front;
        }
        return front == null ? null : front.contents();
    }
}
