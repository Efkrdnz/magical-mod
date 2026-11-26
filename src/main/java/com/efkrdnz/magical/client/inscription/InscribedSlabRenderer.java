package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.ChargeCodec;
import com.efkrdnz.magical.inscription.InscribedSlabBlock;
import com.efkrdnz.magical.inscription.InscribedSlabBlockEntity;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** What is cut into a slab, on its face. */
public final class InscribedSlabRenderer implements BlockEntityRenderer<InscribedSlabBlockEntity> {
    private static final float CELL = 12.6F / 15.0F / 16.0F;
    private static final float OUT = -0.5F + InscribedSlabBlock.THICK / 16.0F;
    private static final PlatePlacement PLACE = PlatePlacement.written(PlateKind.SLAB, CELL, 0.0F, 0.0F, 1.0F, 0.0F, cell -> true);

    public InscribedSlabRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(InscribedSlabBlockEntity slab, float partial, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        Inscription inscription = slab.stack().isEmpty() ? null : Inscription.of(slab.stack());
        if (inscription == null || inscription.design().plate() != PlateKind.SLAB || inscription.design().isEmpty()) {
            return;
        }
        Charge charge = ChargeCodec.of(slab.stack());
        PlateLight.draw(InscriptionLayer.laid(inscription, charge, PLACE), face(slab.facing()), inscription, charge, PlateLight.FINE, poses,
                buffers, light);
    }

    /** Upright on a wall, and on a floor or a ceiling with its top to the north. */
    private static PlateFrame face(Direction way) {
        Direction right = switch (way) {
            case NORTH -> Direction.WEST;
            case EAST -> Direction.NORTH;
            case WEST -> Direction.SOUTH;
            default -> Direction.EAST;
        };
        Direction down = switch (way) {
            case UP -> Direction.SOUTH;
            case DOWN -> Direction.NORTH;
            default -> Direction.DOWN;
        };
        return new PlateFrame(0.5F + way.getStepX() * OUT, 0.5F + way.getStepY() * OUT, 0.5F + way.getStepZ() * OUT,
                right.getStepX(), right.getStepY(), right.getStepZ(), down.getStepX(), down.getStepY(), down.getStepZ(), 0.0F, false);
    }
}
