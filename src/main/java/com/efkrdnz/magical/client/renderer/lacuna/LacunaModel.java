package com.efkrdnz.magical.client.renderer.lacuna;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Lacuna's body: a humanoid in a hood with a robe hung from its waist that covers its legs. It
 * floats, so its legs hang still and its robe sways; casting, it lifts both arms out and up; at rest
 * its hands are held a little away from its sides.
 */
public final class LacunaModel extends HumanoidModel<LacunaRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "lacuna"), "main");

    private final ModelPart robe;

    public LacunaModel(ModelPart root) {
        super(root);
        this.robe = root.getChild("body").getChild("robe");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition body = mesh.getRoot().getChild("body");
        body.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(0, 32).addBox(-4.5F, 0.0F, -2.5F, 9.0F, 13.0F, 5.0F),
                PartPose.offset(0.0F, 11.5F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LacunaRenderState state) {
        super.setupAnim(state);
        float t = state.ageInTicks;
        rightLeg.xRot = 0.08F;
        leftLeg.xRot = 0.08F;
        rightLeg.yRot = 0.0F;
        leftLeg.yRot = 0.0F;
        robe.xRot = Mth.sin(t * 0.07F) * 0.05F;
        if (state.casting) {
            float reach = -2.5F + Mth.sin(t * 0.4F) * 0.08F;
            rightArm.xRot = reach;
            leftArm.xRot = reach;
            rightArm.zRot = 0.45F;
            leftArm.zRot = -0.45F;
            rightArm.yRot = 0.0F;
            leftArm.yRot = 0.0F;
        } else {
            rightArm.xRot = -0.15F + Mth.sin(t * 0.06F) * 0.06F;
            leftArm.xRot = -0.15F - Mth.sin(t * 0.06F) * 0.06F;
            rightArm.zRot = 0.22F;
            leftArm.zRot = -0.22F;
        }
    }
}
