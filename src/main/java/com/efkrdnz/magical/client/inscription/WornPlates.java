package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.ChargeCodec;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** What is cut into armour, on the front of whoever wears it: over the armour, and moving with the part it is on. */
public final class WornPlates<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    private static final float PX = 1.0F / 16.0F;
    /** How far vanilla's armour stands off a body, and its leggings. */
    private static final float OUTER = 1.0F;
    private static final float INNER = 0.5F;
    /** How far a leg's own middle is from the body's. */
    private static final float LEG = 1.9F;

    /** A piece's plate on one part of the body. */
    private record Laid(PlatePlacement placement, PlateFrame frame) {
        static Laid of(PlateKind plate, float cell, float midX, float midY, float front, IntPredicate on) {
            return new Laid(PlatePlacement.written(plate, cell * PX, midX * PX, midY * PX, 1.0F, 0.0F, on), PlateFrame.worn(front * PX));
        }
    }

    private static final Laid HELM = Laid.of(PlateKind.HELM, 0.50F, 0.0F, -6.9F, 4.0F + OUTER, cell -> true);
    private static final Laid CHEST = Laid.of(PlateKind.CHEST, 0.46F, 0.0F, 4.6F, 2.0F + OUTER, cell -> true);
    private static final Laid LEGS_RIGHT = Laid.of(PlateKind.LEGS, 0.58F, LEG, 4.4F, 2.0F + INNER, cell -> PlateKind.LEGS.x(cell) <= 5);
    private static final Laid LEGS_LEFT = Laid.of(PlateKind.LEGS, 0.58F, -LEG, 4.4F, 2.0F + INNER, cell -> PlateKind.LEGS.x(cell) > 5);
    private static final Laid BOOTS_RIGHT = Laid.of(PlateKind.BOOTS, 0.62F, LEG, 9.6F, 2.0F + OUTER, cell -> PlateKind.BOOTS.x(cell) <= 6);
    private static final Laid BOOTS_LEFT = Laid.of(PlateKind.BOOTS, 0.62F, -LEG, 9.6F, 2.0F + OUTER, cell -> PlateKind.BOOTS.x(cell) > 6);

    public WornPlates(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    /** On everybody whose armour is drawn on a body like a player's. */
    public static void add(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            addTo(event.getSkin(skin));
        }
        for (EntityType<?> type : event.getEntityTypes()) {
            addTo(event.getRenderer(type));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addTo(EntityRenderer<?, ?> renderer) {
        if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) {
            living.addLayer(new WornPlates(living));
        }
    }

    @Override
    public void render(PoseStack poses, MultiBufferSource buffers, int light, S state, float yaw, float pitch) {
        if (!(state instanceof HumanoidRenderState body) || !(getParentModel() instanceof HumanoidModel<?> model)) {
            return;
        }
        piece(poses, buffers, light, body.headEquipment, PlateKind.HELM, List.of(model.head), List.of(HELM));
        piece(poses, buffers, light, body.chestEquipment, PlateKind.CHEST, List.of(model.body), List.of(CHEST));
        piece(poses, buffers, light, body.legsEquipment, PlateKind.LEGS, List.of(model.rightLeg, model.leftLeg), List.of(LEGS_RIGHT, LEGS_LEFT));
        piece(poses, buffers, light, body.feetEquipment, PlateKind.BOOTS, List.of(model.rightLeg, model.leftLeg), List.of(BOOTS_RIGHT, BOOTS_LEFT));
    }

    private static void piece(PoseStack poses, MultiBufferSource buffers, int light, ItemStack stack, PlateKind plate, List<ModelPart> parts,
            List<Laid> laid) {
        Inscription inscription = stack.isEmpty() ? null : Inscription.of(stack);
        if (inscription == null || inscription.design().plate() != plate || inscription.design().isEmpty()) {
            return;
        }
        Charge charge = ChargeCodec.of(stack);
        for (int i = 0; i < parts.size(); i++) {
            poses.pushPose();
            parts.get(i).translateAndRotate(poses);
            PlateMesh mesh = InscriptionLayer.laid(inscription, charge, laid.get(i).placement());
            PlateLight.draw(mesh, laid.get(i).frame(), inscription, charge, PlateLight.FINE, poses, buffers, light);
            poses.popPose();
        }
    }
}
