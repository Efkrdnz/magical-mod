package com.efkrdnz.magical.client.model.beast;

import net.minecraft.client.model.EntityModel;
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
 * Rimeplume Owl, a floor beast. Made in Blockbench 5.2.2 (Modded Entity, Box UV, 256x128 texture)
 * and ported to Minecraft 1.21.4 Mojang mappings: an {@link EntityModel} over a render state.
 *
 * <p>Ranks 1-5 share this one model. Every group whose name ends in a rank number
 * ({@code ice_quills_left_2}, {@code ice_spines_3}, {@code false_eye_left_4}, {@code crown_5})
 * shows from that rank up; {@link #showRank} does the toggling. The owl's gauge is which way its
 * head is turned: {@link RimeplumeOwlRenderState#gaze} turns the head alone, up to
 * {@link #MAX_GAZE} either way. Size per rank comes from the {@code scale} attribute, not from the
 * model. The Apex wears its own texture ({@link #texture}).
 */
public class RimeplumeOwlModel extends EntityModel<RimeplumeOwlRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = 
			new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("magical", "rimeplume_owl"), "main");
	public static final ResourceLocation TEXTURE = tex("rimeplume_owl");
	public static final ResourceLocation TEXTURE_APEX = tex("rimeplume_owl_apex");
	public static final ResourceLocation GLOW = tex("rimeplume_owl_glow");
	public static final ResourceLocation GLOW_APEX = tex("rimeplume_owl_apex_glow");
	/** How far the head may turn from the body, either way, in degrees. A real owl manages about 135. */
	public static final float MAX_GAZE = 135.0F;
	private final ModelPart rootPart;
	private final ModelPart body;
	private final ModelPart tail;
	private final ModelPart ice_tail_2;
	private final ModelPart ice_spines_3;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart lid_left;
	private final ModelPart lid_right;
	private final ModelPart ice_horns_3;
	private final ModelPart crown_5;
	private final ModelPart wing_left;
	private final ModelPart false_eye_left_4;
	private final ModelPart wing_left_outer;
	private final ModelPart ice_quills_left_2;
	private final ModelPart wing_right;
	private final ModelPart false_eye_right_4;
	private final ModelPart wing_right_outer;
	private final ModelPart ice_quills_right_2;
	private final ModelPart leg_left;
	private final ModelPart foot_left;
	private final ModelPart leg_right;
	private final ModelPart foot_right;

	public RimeplumeOwlModel(ModelPart root) {
		super(root);
		this.rootPart = root.getChild("root");
		this.body = this.rootPart.getChild("body");
		this.tail = this.body.getChild("tail");
		this.ice_tail_2 = this.tail.getChild("ice_tail_2");
		this.ice_spines_3 = this.body.getChild("ice_spines_3");
		this.head = this.body.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.lid_left = this.head.getChild("lid_left");
		this.lid_right = this.head.getChild("lid_right");
		this.ice_horns_3 = this.head.getChild("ice_horns_3");
		this.crown_5 = this.head.getChild("crown_5");
		this.wing_left = this.body.getChild("wing_left");
		this.false_eye_left_4 = this.wing_left.getChild("false_eye_left_4");
		this.wing_left_outer = this.wing_left.getChild("wing_left_outer");
		this.ice_quills_left_2 = this.wing_left_outer.getChild("ice_quills_left_2");
		this.wing_right = this.body.getChild("wing_right");
		this.false_eye_right_4 = this.wing_right.getChild("false_eye_right_4");
		this.wing_right_outer = this.wing_right.getChild("wing_right_outer");
		this.ice_quills_right_2 = this.wing_right_outer.getChild("ice_quills_right_2");
		this.leg_left = this.rootPart.getChild("leg_left");
		this.foot_left = this.leg_left.getChild("foot_left");
		this.leg_right = this.rootPart.getChild("leg_right");
		this.foot_right = this.leg_right.getChild("foot_right");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(110, 28).addBox(-6.0F, -3.0F, -5.0F, 12.0F, 6.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(-7.0F, -13.0F, -7.0F, 14.0F, 11.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(50, 48).addBox(-6.5F, -12.0F, -8.4F, 13.0F, 12.0F, 1.5F, new CubeDeformation(0.0F))
		.texOffs(0, 48).addBox(-7.5F, -14.5F, -5.0F, 15.0F, 3.5F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(220, 48).addBox(-5.5F, -16.5F, -9.5F, 11.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 2.0F, 0.4887F, 0.0F, 0.0F));

		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(48, 62).addBox(-1.1F, -0.3F, 0.0F, 2.2F, 0.6F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 5.5F, -1.1868F, 0.0F, 0.0F));

		PartDefinition tail_e_r1 = tail.addOrReplaceChild("tail_e_r1", CubeListBuilder.create().texOffs(24, 75).addBox(-1.1F, -0.3F, 0.0F, 2.2F, 0.6F, 8.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.2094F, 0.0F));

		PartDefinition tail_d_r1 = tail.addOrReplaceChild("tail_d_r1", CubeListBuilder.create().texOffs(138, 62).addBox(-1.1F, -0.3F, 0.0F, 2.2F, 0.6F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.1047F, 0.0F));

		PartDefinition tail_b_r1 = tail.addOrReplaceChild("tail_b_r1", CubeListBuilder.create().texOffs(112, 62).addBox(-1.1F, -0.3F, 0.0F, 2.2F, 0.6F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.1047F, 0.0F));

		PartDefinition tail_a_r1 = tail.addOrReplaceChild("tail_a_r1", CubeListBuilder.create().texOffs(0, 75).addBox(-1.1F, -0.3F, 0.0F, 2.2F, 0.6F, 8.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.2094F, 0.0F));

		PartDefinition ice_tail_2 = tail.addOrReplaceChild("ice_tail_2", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition ice_tail_b_r1 = ice_tail_2.addOrReplaceChild("ice_tail_b_r1", CubeListBuilder.create().texOffs(44, 85).addBox(-0.4F, -0.4F, 9.0F, 0.8F, 0.8F, 4.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.1047F, 0.0F));

		PartDefinition ice_tail_a_r1 = ice_tail_2.addOrReplaceChild("ice_tail_a_r1", CubeListBuilder.create().texOffs(32, 85).addBox(-0.4F, -0.4F, 9.0F, 0.8F, 0.8F, 4.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.1047F, 0.0F));

		PartDefinition ice_spines_3 = body.addOrReplaceChild("ice_spines_3", CubeListBuilder.create(), PartPose.offset(0.0F, -14.5F, 0.0F));

		PartDefinition ice_spine_d_r1 = ice_spines_3.addOrReplaceChild("ice_spine_d_r1", CubeListBuilder.create().texOffs(128, 85).addBox(-0.7F, -3.2F, -0.7F, 1.4F, 3.2F, 1.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, 4.8F, -0.4887F, -0.7854F, 0.0F));

		PartDefinition ice_spine_c_r1 = ice_spines_3.addOrReplaceChild("ice_spine_c_r1", CubeListBuilder.create().texOffs(220, 75).addBox(-0.7F, -5.0F, -0.7F, 1.4F, 5.0F, 1.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, 2.5F, -0.4887F, -0.7854F, 0.0F));

		PartDefinition ice_spine_b_r1 = ice_spines_3.addOrReplaceChild("ice_spine_b_r1", CubeListBuilder.create().texOffs(68, 75).addBox(-0.7F, -7.5F, -0.7F, 1.4F, 7.5F, 1.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, -0.5F, -0.4887F, -0.7854F, 0.0F));

		PartDefinition ice_spine_a_r1 = ice_spines_3.addOrReplaceChild("ice_spine_a_r1", CubeListBuilder.create().texOffs(176, 75).addBox(-0.7F, -5.5F, -0.7F, 1.4F, 5.5F, 1.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, -4.0F, -0.4887F, -0.7854F, 0.0F));

		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 28).addBox(-6.5F, -8.5F, -8.5F, 13.0F, 10.0F, 9.5F, new CubeDeformation(0.0F))
		.texOffs(140, 75).addBox(-5.5F, -9.5F, -7.0F, 11.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(216, 62).addBox(-6.0F, -7.5F, -9.4F, 12.0F, 8.7F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(144, 85).addBox(-5.0F, 0.6F, -9.1F, 10.0F, 3.0F, 1.2F, new CubeDeformation(0.0F))
		.texOffs(208, 75).addBox(-1.1F, -1.6F, -11.1F, 2.2F, 4.0F, 2.2F, new CubeDeformation(0.0F))
		.texOffs(228, 85).addBox(-1.0F, 2.1F, -11.8F, 2.0F, 2.4F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, -7.5F, -0.4538F, 0.0F, 0.0F));

		PartDefinition tuft_tip_right_r1 = head.addOrReplaceChild("tuft_tip_right_r1", CubeListBuilder.create().texOffs(242, 85).addBox(-0.7F, -11.3F, -0.6F, 1.4F, 3.6F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(58, 75).addBox(-1.3F, -8.0F, -0.8F, 2.6F, 8.0F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.7F, -8.0F, -5.9F, 0.4189F, 0.0F, 0.5236F));

		PartDefinition tuft_tip_left_r1 = head.addOrReplaceChild("tuft_tip_left_r1", CubeListBuilder.create().texOffs(236, 85).addBox(-0.7F, -11.3F, -0.6F, 1.4F, 3.6F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(48, 75).addBox(-1.3F, -8.0F, -0.8F, 2.6F, 8.0F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.7F, -8.0F, -5.9F, 0.4189F, 0.0F, -0.5236F));

		PartDefinition ruff_right_r1 = head.addOrReplaceChild("ruff_right_r1", CubeListBuilder.create().texOffs(168, 28).addBox(-0.4F, -6.0F, -2.1F, 0.8F, 12.0F, 4.2F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.4F, -2.5F, -6.8F, 0.0F, -0.384F, 0.1571F));

		PartDefinition ruff_left_r1 = head.addOrReplaceChild("ruff_left_r1", CubeListBuilder.create().texOffs(156, 28).addBox(-0.4F, -6.0F, -2.1F, 0.8F, 12.0F, 4.2F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.4F, -2.5F, -6.8F, 0.0F, 0.384F, -0.1571F));

		PartDefinition eye_right_r1 = head.addOrReplaceChild("eye_right_r1", CubeListBuilder.create().texOffs(106, 91).addBox(0.0F, -1.0F, -0.25F, 4.4F, 2.0F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, -3.7F, -9.55F, 0.0F, 0.0F, -0.2094F));

		PartDefinition eye_left_r1 = head.addOrReplaceChild("eye_left_r1", CubeListBuilder.create().texOffs(94, 91).addBox(-4.4F, -1.0F, -0.25F, 4.4F, 2.0F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, -3.7F, -9.55F, 0.0F, 0.0F, 0.2094F));

		PartDefinition brow_right_r1 = head.addOrReplaceChild("brow_right_r1", CubeListBuilder.create().texOffs(188, 85).addBox(0.0F, -0.9F, -1.4F, 6.8F, 1.8F, 2.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.2F, -6.0F, -9.0F, 0.0F, 0.0F, -0.2618F));

		PartDefinition brow_left_r1 = head.addOrReplaceChild("brow_left_r1", CubeListBuilder.create().texOffs(168, 85).addBox(-6.8F, -0.9F, -1.4F, 6.8F, 1.8F, 2.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.2F, -6.0F, -9.0F, 0.0F, 0.0F, 0.2618F));

		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 91).addBox(-1.1F, 0.3F, -1.7F, 2.2F, 1.2F, 1.9F, new CubeDeformation(0.0F))
		.texOffs(118, 91).addBox(-0.9F, 0.0F, -1.4F, 1.8F, 0.4F, 1.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 2.0F, -9.1F));

		PartDefinition lid_left = head.addOrReplaceChild("lid_left", CubeListBuilder.create().texOffs(126, 91).addBox(-2.3F, -0.2F, -0.2F, 4.6F, 0.5F, 0.3F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.2F, -4.7F, -9.9F, 0.0F, 0.0F, 0.2094F));

		PartDefinition lid_right = head.addOrReplaceChild("lid_right", CubeListBuilder.create().texOffs(138, 91).addBox(-2.3F, -0.2F, -0.2F, 4.6F, 0.5F, 0.3F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.2F, -4.7F, -9.9F, 0.0F, 0.0F, -0.2094F));

		PartDefinition ice_horns_3 = head.addOrReplaceChild("ice_horns_3", CubeListBuilder.create(), PartPose.offset(0.0F, -8.0F, -5.9F));

		PartDefinition ice_horn_right_r1 = ice_horns_3.addOrReplaceChild("ice_horn_right_r1", CubeListBuilder.create().texOffs(188, 75).addBox(-0.5F, -14.0F, -0.8F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.7F, 0.0F, 0.0F, 0.4189F, 0.0F, 0.5236F));

		PartDefinition ice_horn_left_r1 = ice_horns_3.addOrReplaceChild("ice_horn_left_r1", CubeListBuilder.create().texOffs(184, 75).addBox(-0.5F, -14.0F, -0.8F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.7F, 0.0F, 0.0F, 0.4189F, 0.0F, -0.5236F));

		PartDefinition crown_5 = head.addOrReplaceChild("crown_5", CubeListBuilder.create().texOffs(40, 62).addBox(-0.9F, -17.0F, -0.9F, 1.8F, 10.5F, 1.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 1.0F, 0.4189F, 0.0F, 0.0F));

		PartDefinition crown_shard_g_r1 = crown_5.addOrReplaceChild("crown_shard_g_r1", CubeListBuilder.create().texOffs(132, 75).addBox(-0.9F, -6.5F, -0.9F, 1.8F, 6.5F, 1.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.84F, -2.85F, 0.0F, 0.0F, 0.0F, 1.117F));

		PartDefinition crown_shard_f_r1 = crown_5.addOrReplaceChild("crown_shard_f_r1", CubeListBuilder.create().texOffs(208, 62).addBox(-0.9F, -9.0F, -0.9F, 1.8F, 9.0F, 1.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.18F, -4.98F, 0.0F, 0.0F, 0.0F, 0.6981F));

		PartDefinition crown_shard_e_r1 = crown_5.addOrReplaceChild("crown_shard_e_r1", CubeListBuilder.create().texOffs(124, 75).addBox(-0.9F, -7.0F, -0.9F, 1.8F, 7.0F, 1.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.01F, -6.18F, 0.0F, 0.0F, 0.0F, 0.3142F));

		PartDefinition crown_shard_c_r1 = crown_5.addOrReplaceChild("crown_shard_c_r1", CubeListBuilder.create().texOffs(116, 75).addBox(-0.9F, -7.0F, -0.9F, 1.8F, 7.0F, 1.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.01F, -6.18F, 0.0F, 0.0F, 0.0F, -0.3142F));

		PartDefinition crown_shard_b_r1 = crown_5.addOrReplaceChild("crown_shard_b_r1", CubeListBuilder.create().texOffs(200, 62).addBox(-0.9F, -9.0F, -0.9F, 1.8F, 9.0F, 1.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.18F, -4.98F, 0.0F, 0.0F, 0.0F, -0.6981F));

		PartDefinition crown_shard_a_r1 = crown_5.addOrReplaceChild("crown_shard_a_r1", CubeListBuilder.create().texOffs(108, 75).addBox(-0.9F, -6.5F, -0.9F, 1.8F, 6.5F, 1.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.84F, -2.85F, 0.0F, 0.0F, 0.0F, -1.117F));

		PartDefinition wing_left = body.addOrReplaceChild("wing_left", CubeListBuilder.create().texOffs(0, 0).addBox(-1.2F, 0.0F, -6.5F, 2.2F, 16.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(46, 28).addBox(-1.5F, -0.5F, -7.0F, 2.8F, 5.5F, 13.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -12.5F, -2.0F, 0.0F, -1.0472F, 2.1817F));

		PartDefinition secondary_left_e_r1 = wing_left.addOrReplaceChild("secondary_left_e_r1", CubeListBuilder.create().texOffs(154, 48).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.1F, 15.3F, 5.0F, 0.4538F, 0.0F, 0.0F));

		PartDefinition secondary_left_d_r1 = wing_left.addOrReplaceChild("secondary_left_d_r1", CubeListBuilder.create().texOffs(180, 28).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 10.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.1F, 12.0F, 5.0F, 0.3665F, 0.0F, 0.0F));

		PartDefinition secondary_left_c_r1 = wing_left.addOrReplaceChild("secondary_left_c_r1", CubeListBuilder.create().texOffs(132, 48).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.1F, 8.5F, 5.0F, 0.2793F, 0.0F, 0.0F));

		PartDefinition secondary_left_b_r1 = wing_left.addOrReplaceChild("secondary_left_b_r1", CubeListBuilder.create().texOffs(0, 62).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.1F, 5.0F, 5.0F, 0.192F, 0.0F, 0.0F));

		PartDefinition secondary_left_a_r1 = wing_left.addOrReplaceChild("secondary_left_a_r1", CubeListBuilder.create().texOffs(76, 62).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 7.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.1F, 1.5F, 5.0F, 0.1047F, 0.0F, 0.0F));

		PartDefinition false_eye_left_4 = wing_left.addOrReplaceChild("false_eye_left_4", CubeListBuilder.create().texOffs(164, 62).addBox(-0.15F, -1.4F, -3.6F, 0.3F, 3.0F, 7.2F, new CubeDeformation(0.0F)), PartPose.offset(-1.3F, 9.5F, 0.0F));

		PartDefinition wing_left_outer = wing_left.addOrReplaceChild("wing_left_outer", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.1F, 15.9F, -3.0F, -0.7854F, 0.0F, 0.0F));

		PartDefinition primary_left_g_r1 = wing_left_outer.addOrReplaceChild("primary_left_g_r1", CubeListBuilder.create().texOffs(200, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 18.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, -0.5585F, 0.0F, 0.0F));

		PartDefinition primary_left_f_r1 = wing_left_outer.addOrReplaceChild("primary_left_f_r1", CubeListBuilder.create().texOffs(116, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 21.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, -0.4363F, 0.0F, 0.0F));

		PartDefinition primary_left_e_r1 = wing_left_outer.addOrReplaceChild("primary_left_e_r1", CubeListBuilder.create().texOffs(84, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 23.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 5.8F, -0.3142F, 0.0F, 0.0F));

		PartDefinition primary_left_d_r1 = wing_left_outer.addOrReplaceChild("primary_left_d_r1", CubeListBuilder.create().texOffs(60, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 24.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, -0.192F, 0.0F, 0.0F));

		PartDefinition primary_left_c_r1 = wing_left_outer.addOrReplaceChild("primary_left_c_r1", CubeListBuilder.create().texOffs(76, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 23.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 1.4F, -0.0698F, 0.0F, 0.0F));

		PartDefinition primary_left_b_r1 = wing_left_outer.addOrReplaceChild("primary_left_b_r1", CubeListBuilder.create().texOffs(108, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 21.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.8F, 0.0524F, 0.0F, 0.0F));

		PartDefinition primary_left_a_r1 = wing_left_outer.addOrReplaceChild("primary_left_a_r1", CubeListBuilder.create().texOffs(192, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 18.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition ice_quills_left_2 = wing_left_outer.addOrReplaceChild("ice_quills_left_2", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition ice_quill_left_e_r1 = ice_quills_left_2.addOrReplaceChild("ice_quill_left_e_r1", CubeListBuilder.create().texOffs(232, 75).addBox(-0.35F, 22.5F, -0.35F, 0.7F, 5.5F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 5.8F, -0.3142F, 0.0F, 0.0F));

		PartDefinition ice_quill_left_d_r1 = ice_quills_left_2.addOrReplaceChild("ice_quill_left_d_r1", CubeListBuilder.create().texOffs(196, 75).addBox(-0.35F, 23.5F, -0.35F, 0.7F, 6.5F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, -0.192F, 0.0F, 0.0F));

		PartDefinition ice_quill_left_c_r1 = ice_quills_left_2.addOrReplaceChild("ice_quill_left_c_r1", CubeListBuilder.create().texOffs(192, 75).addBox(-0.35F, 22.5F, -0.35F, 0.7F, 7.0F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 1.4F, -0.0698F, 0.0F, 0.0F));

		PartDefinition ice_quill_left_b_r1 = ice_quills_left_2.addOrReplaceChild("ice_quill_left_b_r1", CubeListBuilder.create().texOffs(228, 75).addBox(-0.35F, 20.5F, -0.35F, 0.7F, 6.0F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.8F, 0.0524F, 0.0F, 0.0F));

		PartDefinition ice_quill_left_a_r1 = ice_quills_left_2.addOrReplaceChild("ice_quill_left_a_r1", CubeListBuilder.create().texOffs(136, 85).addBox(-0.35F, 17.5F, -0.35F, 0.7F, 5.0F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition wing_right = body.addOrReplaceChild("wing_right", CubeListBuilder.create().texOffs(30, 0).addBox(-1.0F, 0.0F, -6.5F, 2.2F, 16.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(78, 28).addBox(-1.3F, -0.5F, -7.0F, 2.8F, 5.5F, 13.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -12.5F, -2.0F, 0.0F, 1.0472F, -2.1817F));

		PartDefinition secondary_right_e_r1 = wing_right.addOrReplaceChild("secondary_right_e_r1", CubeListBuilder.create().texOffs(198, 48).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.1F, 15.3F, 5.0F, 0.4538F, 0.0F, 0.0F));

		PartDefinition secondary_right_d_r1 = wing_right.addOrReplaceChild("secondary_right_d_r1", CubeListBuilder.create().texOffs(204, 28).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 10.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.1F, 12.0F, 5.0F, 0.3665F, 0.0F, 0.0F));

		PartDefinition secondary_right_c_r1 = wing_right.addOrReplaceChild("secondary_right_c_r1", CubeListBuilder.create().texOffs(176, 48).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.1F, 8.5F, 5.0F, 0.2793F, 0.0F, 0.0F));

		PartDefinition secondary_right_b_r1 = wing_right.addOrReplaceChild("secondary_right_b_r1", CubeListBuilder.create().texOffs(20, 62).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.1F, 5.0F, 5.0F, 0.192F, 0.0F, 0.0F));

		PartDefinition secondary_right_a_r1 = wing_right.addOrReplaceChild("secondary_right_a_r1", CubeListBuilder.create().texOffs(94, 62).addBox(-0.35F, 0.0F, 0.0F, 0.7F, 3.2F, 7.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.1F, 1.5F, 5.0F, 0.1047F, 0.0F, 0.0F));

		PartDefinition false_eye_right_4 = wing_right.addOrReplaceChild("false_eye_right_4", CubeListBuilder.create().texOffs(182, 62).addBox(-0.15F, -1.4F, -3.6F, 0.3F, 3.0F, 7.2F, new CubeDeformation(0.0F)), PartPose.offset(1.3F, 9.5F, 0.0F));

		PartDefinition wing_right_outer = wing_right.addOrReplaceChild("wing_right_outer", CubeListBuilder.create(), PartPose.offsetAndRotation(0.1F, 15.9F, -3.0F, -0.7854F, 0.0F, 0.0F));

		PartDefinition primary_right_g_r1 = wing_right_outer.addOrReplaceChild("primary_right_g_r1", CubeListBuilder.create().texOffs(216, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 18.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, -0.5585F, 0.0F, 0.0F));

		PartDefinition primary_right_f_r1 = wing_right_outer.addOrReplaceChild("primary_right_f_r1", CubeListBuilder.create().texOffs(132, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 21.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, -0.4363F, 0.0F, 0.0F));

		PartDefinition primary_right_e_r1 = wing_right_outer.addOrReplaceChild("primary_right_e_r1", CubeListBuilder.create().texOffs(100, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 23.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 5.8F, -0.3142F, 0.0F, 0.0F));

		PartDefinition primary_right_d_r1 = wing_right_outer.addOrReplaceChild("primary_right_d_r1", CubeListBuilder.create().texOffs(68, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 24.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, -0.192F, 0.0F, 0.0F));

		PartDefinition primary_right_c_r1 = wing_right_outer.addOrReplaceChild("primary_right_c_r1", CubeListBuilder.create().texOffs(92, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 23.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 1.4F, -0.0698F, 0.0F, 0.0F));

		PartDefinition primary_right_b_r1 = wing_right_outer.addOrReplaceChild("primary_right_b_r1", CubeListBuilder.create().texOffs(124, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 21.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.8F, 0.0524F, 0.0F, 0.0F));

		PartDefinition primary_right_a_r1 = wing_right_outer.addOrReplaceChild("primary_right_a_r1", CubeListBuilder.create().texOffs(208, 0).addBox(-0.3F, 0.0F, -1.3F, 0.6F, 18.0F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition ice_quills_right_2 = wing_right_outer.addOrReplaceChild("ice_quills_right_2", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition ice_quill_right_e_r1 = ice_quills_right_2.addOrReplaceChild("ice_quill_right_e_r1", CubeListBuilder.create().texOffs(240, 75).addBox(-0.35F, 22.5F, -0.35F, 0.7F, 5.5F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 5.8F, -0.3142F, 0.0F, 0.0F));

		PartDefinition ice_quill_right_d_r1 = ice_quills_right_2.addOrReplaceChild("ice_quill_right_d_r1", CubeListBuilder.create().texOffs(204, 75).addBox(-0.35F, 23.5F, -0.35F, 0.7F, 6.5F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, -0.192F, 0.0F, 0.0F));

		PartDefinition ice_quill_right_c_r1 = ice_quills_right_2.addOrReplaceChild("ice_quill_right_c_r1", CubeListBuilder.create().texOffs(200, 75).addBox(-0.35F, 22.5F, -0.35F, 0.7F, 7.0F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 1.4F, -0.0698F, 0.0F, 0.0F));

		PartDefinition ice_quill_right_b_r1 = ice_quills_right_2.addOrReplaceChild("ice_quill_right_b_r1", CubeListBuilder.create().texOffs(236, 75).addBox(-0.35F, 20.5F, -0.35F, 0.7F, 6.0F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.8F, 0.0524F, 0.0F, 0.0F));

		PartDefinition ice_quill_right_a_r1 = ice_quills_right_2.addOrReplaceChild("ice_quill_right_a_r1", CubeListBuilder.create().texOffs(140, 85).addBox(-0.35F, 17.5F, -0.35F, 0.7F, 5.0F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition leg_left = root.addOrReplaceChild("leg_left", CubeListBuilder.create().texOffs(80, 48).addBox(-2.6F, -1.5F, -3.5F, 5.2F, 7.0F, 6.5F, new CubeDeformation(0.0F))
		.texOffs(76, 75).addBox(-1.8F, 4.5F, -2.6F, 3.6F, 4.5F, 3.6F, new CubeDeformation(0.0F)), PartPose.offset(-3.6F, -11.0F, 2.0F));

		PartDefinition foot_left = leg_left.addOrReplaceChild("foot_left", CubeListBuilder.create().texOffs(0, 85).addBox(-2.0F, -0.2F, -2.8F, 4.0F, 1.8F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(56, 85).addBox(0.9F, 0.7F, -6.2F, 1.2F, 1.3F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(10, 91).addBox(1.0F, 0.3F, -7.9F, 1.0F, 1.7F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(16, 91).addBox(1.15F, 0.9F, -9.1F, 0.7F, 1.1F, 1.3F, new CubeDeformation(0.0F))
		.texOffs(68, 85).addBox(-0.65F, 0.7F, -6.2F, 1.2F, 1.3F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(22, 91).addBox(-0.55F, 0.3F, -7.9F, 1.0F, 1.7F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(28, 91).addBox(-0.4F, 0.9F, -9.1F, 0.7F, 1.1F, 1.3F, new CubeDeformation(0.0F))
		.texOffs(80, 85).addBox(-2.2F, 0.7F, -6.2F, 1.2F, 1.3F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(34, 91).addBox(-2.1F, 0.3F, -7.9F, 1.0F, 1.7F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(40, 91).addBox(-1.95F, 0.9F, -9.1F, 0.7F, 1.1F, 1.3F, new CubeDeformation(0.0F))
		.texOffs(208, 85).addBox(-0.65F, 0.7F, 1.2F, 1.2F, 1.3F, 2.6F, new CubeDeformation(0.0F))
		.texOffs(46, 91).addBox(-0.55F, 0.5F, 3.7F, 1.0F, 1.5F, 1.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 9.0F, -1.0F));

		PartDefinition leg_right = root.addOrReplaceChild("leg_right", CubeListBuilder.create().texOffs(106, 48).addBox(-2.6F, -1.5F, -3.5F, 5.2F, 7.0F, 6.5F, new CubeDeformation(0.0F))
		.texOffs(92, 75).addBox(-1.8F, 4.5F, -2.6F, 3.6F, 4.5F, 3.6F, new CubeDeformation(0.0F)), PartPose.offset(3.6F, -11.0F, 2.0F));

		PartDefinition foot_right = leg_right.addOrReplaceChild("foot_right", CubeListBuilder.create().texOffs(16, 85).addBox(-2.0F, -0.2F, -2.8F, 4.0F, 1.8F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(92, 85).addBox(-2.1F, 0.7F, -6.2F, 1.2F, 1.3F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(52, 91).addBox(-2.0F, 0.3F, -7.9F, 1.0F, 1.7F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(58, 91).addBox(-1.85F, 0.9F, -9.1F, 0.7F, 1.1F, 1.3F, new CubeDeformation(0.0F))
		.texOffs(104, 85).addBox(-0.55F, 0.7F, -6.2F, 1.2F, 1.3F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(64, 91).addBox(-0.45F, 0.3F, -7.9F, 1.0F, 1.7F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(70, 91).addBox(-0.3F, 0.9F, -9.1F, 0.7F, 1.1F, 1.3F, new CubeDeformation(0.0F))
		.texOffs(116, 85).addBox(1.0F, 0.7F, -6.2F, 1.2F, 1.3F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(76, 91).addBox(1.1F, 0.3F, -7.9F, 1.0F, 1.7F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(82, 91).addBox(1.25F, 0.9F, -9.1F, 0.7F, 1.1F, 1.3F, new CubeDeformation(0.0F))
		.texOffs(218, 85).addBox(-0.55F, 0.7F, 1.2F, 1.2F, 1.3F, 2.6F, new CubeDeformation(0.0F))
		.texOffs(88, 91).addBox(-0.45F, 0.5F, 3.7F, 1.0F, 1.5F, 1.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 9.0F, -1.0F));

		return LayerDefinition.create(meshdefinition, 256, 128);
	}

	/** The texture for a rank: the Apex is a whiteout, white on white with only its eyes showing. */
	public static ResourceLocation texture(int rank) {
		return rank >= 5 ? TEXTURE_APEX : TEXTURE;
	}

	/** The glow texture for a rank, drawn full bright over the body with {@code RenderType.eyes}. */
	public static ResourceLocation glow(int rank) {
		return rank >= 5 ? GLOW_APEX : GLOW;
	}

	private static ResourceLocation tex(String name) {
		return ResourceLocation.fromNamespaceAndPath("magical", "textures/entity/beast/" + name + ".png");
	}

	@Override
	public void setupAnim(RimeplumeOwlRenderState state) {
		super.setupAnim(state);
		showRank(state.rank);
		// The head is the gauge: it turns on its own, as far as an owl's can, and the body stays put.
		this.head.yRot += Mth.clamp(state.gaze, -MAX_GAZE, MAX_GAZE) * Mth.DEG_TO_RAD;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.6F;
		// Flying and gliding are gaits of their own; the walk only plays on the ground.
		if (!state.fly.isStarted() && !state.glide.isStarted()) {
			this.animateWalk(RimeplumeOwlAnimations.walk, state.walkAnimationPos * state.pace, state.walkAnimationSpeed, 2.0F, 2.5F);
		}
		this.animate(state.idle, RimeplumeOwlAnimations.idle, state.ageInTicks, state.pace);
		this.animate(state.fly, RimeplumeOwlAnimations.fly, state.ageInTicks, state.pace);
		this.animate(state.glide, RimeplumeOwlAnimations.glide, state.ageInTicks, state.pace);
		this.animate(state.stare, RimeplumeOwlAnimations.gaze, state.ageInTicks);
		this.animate(state.swoop, RimeplumeOwlAnimations.swoop, state.ageInTicks);
		this.animate(state.quillVolley, RimeplumeOwlAnimations.quill_volley, state.ageInTicks);
		this.animate(state.headSnap, RimeplumeOwlAnimations.head_snap, state.ageInTicks);
		this.animate(state.wingEyes, RimeplumeOwlAnimations.wing_eyes, state.ageInTicks);
		this.animate(state.screech, RimeplumeOwlAnimations.screech, state.ageInTicks);
		this.animate(state.rake, RimeplumeOwlAnimations.rake, state.ageInTicks);
		this.animate(state.takeoff, RimeplumeOwlAnimations.takeoff, state.ageInTicks);
		this.animate(state.land, RimeplumeOwlAnimations.land, state.ageInTicks);
		this.animate(state.deadStillness, RimeplumeOwlAnimations.dead_stillness, state.ageInTicks);
		this.animate(state.hurt, RimeplumeOwlAnimations.hurt, state.ageInTicks);
		this.animate(state.death, RimeplumeOwlAnimations.death, state.ageInTicks);
	}

	/** A part whose name ends in a rank number shows from that rank up; everything else always shows. */
	private void showRank(int rank) {
		this.ice_tail_2.visible = rank >= 2;
		this.ice_spines_3.visible = rank >= 3;
		this.ice_horns_3.visible = rank >= 3;
		this.crown_5.visible = rank >= 5;
		this.false_eye_left_4.visible = rank >= 4;
		this.ice_quills_left_2.visible = rank >= 2;
		this.false_eye_right_4.visible = rank >= 4;
		this.ice_quills_right_2.visible = rank >= 2;
	}
}
