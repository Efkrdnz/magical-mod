package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.finish.HandShape;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A hand: a palm facing -z with four jointed fingers up (+y), a jointed thumb and a wrist that fades
 * out, in sixteenths of a block. The left one is the same hand built the other way round, not a
 * mirrored draw, so both keep their faces outward. The texture is drawn by
 * {@code scripts/kinesis-hand-art.py} on the same layout.
 */
final class GhostHandModel {
    private static final int TEXTURE = 64;

    private final ModelPart root;
    private final ModelPart[] near = new ModelPart[4];
    private final ModelPart[] tip = new ModelPart[4];
    private final ModelPart thumb;
    private final ModelPart thumbTip;
    private final float side;

    /** {@code left} puts the thumb on +x instead of -x. */
    GhostHandModel(boolean left) {
        side = left ? -1.0F : 1.0F;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition base = mesh.getRoot();
        base.addOrReplaceChild("palm", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.5F, -1.5F, 8, 9, 3), PartPose.ZERO);
        base.addOrReplaceChild("wrist", CubeListBuilder.create().texOffs(0, 12).addBox(-3.0F, -8.5F, -1.5F, 6, 4, 3), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            PartDefinition first = base.addOrReplaceChild("near" + i,
                    CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, 0.0F, -1.0F, 2, HandShape.NEAR_LENGTH[i], 2),
                    PartPose.offset(HandShape.FINGER_X[i] * side, HandShape.KNUCKLE_Y, 0.0F));
            first.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(34, 0).addBox(-1.0F, 0.0F, -1.0F, 2, HandShape.TIP_LENGTH[i], 2),
                    PartPose.offset(0.0F, HandShape.NEAR_LENGTH[i], 0.0F));
        }
        PartDefinition out = base.addOrReplaceChild("thumb",
                CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, 0.0F, -1.0F, 2, HandShape.THUMB_NEAR, 2),
                PartPose.offset(HandShape.THUMB_X * side, HandShape.THUMB_Y, HandShape.THUMB_Z));
        out.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(34, 0).addBox(-1.0F, 0.0F, -1.0F, 2, HandShape.THUMB_TIP, 2),
                PartPose.offset(0.0F, HandShape.THUMB_NEAR, 0.0F));
        root = LayerDefinition.create(mesh, TEXTURE, TEXTURE).bakeRoot();
        for (int i = 0; i < 4; i++) {
            near[i] = root.getChild("near" + i);
            tip[i] = near[i].getChild("tip");
        }
        thumb = root.getChild("thumb");
        thumbTip = thumb.getChild("tip");
    }

    /** {@code curl} 0 is an open hand, 1 a fist; {@code age} gives the fingers a slow life of their own. */
    ModelPart pose(float curl, float age) {
        return pose(Fingers.curl(curl), age, curl);
    }

    /** Finger by finger. */
    ModelPart pose(Fingers fingers, float age) {
        return pose(fingers, age, fingers.closed());
    }

    ModelPart pose(Fingers fingers, float age, float closed) {
        for (int i = 0; i < 4; i++) {
            float sway = Mth.sin(age * 0.11F + i * 1.3F) * 0.05F * (1.0F - closed);
            near[i].xRot = -fingers.near(i) + sway;
            tip[i].xRot = -fingers.tip(i) + sway;
            near[i].zRot = -HandShape.FINGER_X[i] * side * HandShape.SPREAD * (1.0F - closed);
        }
        thumb.zRot = fingers.thumbOut() * side;
        thumb.xRot = -fingers.thumb();
        thumbTip.xRot = -fingers.thumbTip();
        return root;
    }
}
