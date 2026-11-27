package com.efkrdnz.magical.client.model.beast;

import net.minecraft.client.animation.KeyframeAnimations;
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
import org.joml.Vector3f;

/**
 * Ashmane Lion, a floor beast. Made in Blockbench 5.2.2 (Modded Entity, Box UV, 256x128 texture)
 * and ported to Minecraft 1.21.4 Mojang mappings: an {@link EntityModel} over a render state.
 *
 * <p>Ranks 1-5 share this one model. Every group whose name ends in a rank number
 * ({@code tail_flame_2}, {@code claws_front_left_3}, {@code crest_4}, {@code halo_5}) shows from
 * that rank up; {@link #showRank} does the toggling. The mane is the lion's gauge (it grows as the
 * lion burns things and is spent by roaring): {@link #showMane} shows one collar per level.
 * Size per rank comes from the {@code scale} attribute, not from the model. The Apex wears its
 * own texture ({@link #texture}).
 */
public class AshmaneLionModel extends EntityModel<AshmaneLionRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = 
			new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("magical", "ashmane_lion"), "main");
	public static final ResourceLocation TEXTURE = tex("ashmane_lion");
	public static final ResourceLocation TEXTURE_APEX = tex("ashmane_lion_apex");
	public static final ResourceLocation GLOW = tex("ashmane_lion_glow");
	public static final ResourceLocation GLOW_APEX = tex("ashmane_lion_apex_glow");
	/** The highest mane gauge {@link AshmaneLionRenderState#mane} can hold. */
	public static final int MANE_MAX = 3;
	private final Vector3f flameCache = new Vector3f();
	private final ModelPart rootPart;
	private final ModelPart body;
	private final ModelPart tail;
	private final ModelPart tail_mid;
	private final ModelPart tail_tip;
	private final ModelPart tail_flame_2;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart mane_short;
	private final ModelPart mane_mid;
	private final ModelPart mane_long;
	private final ModelPart mane_drape;
	private final ModelPart crest_4;
	private final ModelPart halo_5;
	private final ModelPart leg_front_left;
	private final ModelPart leg_front_left_lower;
	private final ModelPart paw_front_left;
	private final ModelPart claws_front_left_3;
	private final ModelPart leg_hind_left;
	private final ModelPart leg_hind_left_lower;
	private final ModelPart paw_hind_left;
	private final ModelPart claws_hind_left_3;
	private final ModelPart leg_front_right;
	private final ModelPart leg_front_right_lower;
	private final ModelPart paw_front_right;
	private final ModelPart claws_front_right_3;
	private final ModelPart leg_hind_right;
	private final ModelPart leg_hind_right_lower;
	private final ModelPart paw_hind_right;
	private final ModelPart claws_hind_right_3;

	public AshmaneLionModel(ModelPart root) {
		super(root);
		this.rootPart = root.getChild("root");
		this.body = this.rootPart.getChild("body");
		this.tail = this.body.getChild("tail");
		this.tail_mid = this.tail.getChild("tail_mid");
		this.tail_tip = this.tail_mid.getChild("tail_tip");
		this.tail_flame_2 = this.tail_tip.getChild("tail_flame_2");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.mane_short = this.head.getChild("mane_short");
		this.mane_mid = this.head.getChild("mane_mid");
		this.mane_long = this.head.getChild("mane_long");
		this.mane_drape = this.mane_long.getChild("mane_drape");
		this.crest_4 = this.head.getChild("crest_4");
		this.halo_5 = this.head.getChild("halo_5");
		this.leg_front_left = this.body.getChild("leg_front_left");
		this.leg_front_left_lower = this.leg_front_left.getChild("leg_front_left_lower");
		this.paw_front_left = this.leg_front_left_lower.getChild("paw_front_left");
		this.claws_front_left_3 = this.paw_front_left.getChild("claws_front_left_3");
		this.leg_hind_left = this.body.getChild("leg_hind_left");
		this.leg_hind_left_lower = this.leg_hind_left.getChild("leg_hind_left_lower");
		this.paw_hind_left = this.leg_hind_left_lower.getChild("paw_hind_left");
		this.claws_hind_left_3 = this.paw_hind_left.getChild("claws_hind_left_3");
		this.leg_front_right = this.body.getChild("leg_front_right");
		this.leg_front_right_lower = this.leg_front_right.getChild("leg_front_right_lower");
		this.paw_front_right = this.leg_front_right_lower.getChild("paw_front_right");
		this.claws_front_right_3 = this.paw_front_right.getChild("claws_front_right_3");
		this.leg_hind_right = this.body.getChild("leg_hind_right");
		this.leg_hind_right_lower = this.leg_hind_right.getChild("leg_hind_right_lower");
		this.paw_hind_right = this.leg_hind_right_lower.getChild("paw_hind_right");
		this.claws_hind_right_3 = this.paw_hind_right.getChild("claws_hind_right_3");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(98, 0).addBox(-5.5F, -7.0F, -18.0F, 11.0F, 11.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(-5.0F, -6.0F, -9.0F, 10.0F, 9.5F, 10.5F, new CubeDeformation(0.0F))
		.texOffs(40, 25).addBox(-5.0F, -6.5F, 1.0F, 10.0F, 10.0F, 8.5F, new CubeDeformation(0.0F))
		.texOffs(150, 25).addBox(-4.0F, 3.0F, -10.0F, 8.0F, 1.5F, 13.0F, new CubeDeformation(0.0F))
		.texOffs(106, 45).addBox(-4.5F, 0.5F, -19.5F, 9.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -15.0F, 6.0F));

		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(176, 45).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 9.0F, -0.9599F, 0.0F, 0.0F));

		PartDefinition tail_mid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create().texOffs(194, 45).addBox(-0.9F, -0.9F, 0.0F, 1.8F, 1.8F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, 0.4363F, 0.0F, 0.0F));

		PartDefinition tail_tip = tail_mid.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(160, 60).addBox(-1.75F, -1.75F, -0.5F, 3.5F, 3.5F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, 0.3491F, 0.0F, 0.0F));

		PartDefinition tail_flame_2 = tail_tip.addOrReplaceChild("tail_flame_2", CubeListBuilder.create().texOffs(198, 60).addBox(-2.5F, -6.5F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(58, 45).addBox(0.0F, -6.5F, -2.5F, 0.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(78, 25).addBox(-5.0F, -4.5F, -6.5F, 10.0F, 10.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, -17.0F, 0.1047F, 0.0F, 0.0F));

		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(192, 25).addBox(-4.5F, -4.5F, -7.0F, 9.0F, 8.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(72, 69).addBox(-4.75F, -4.0F, -7.6F, 9.5F, 1.5F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(132, 45).addBox(-3.0F, -1.0F, -11.5F, 6.0F, 4.5F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(104, 69).addBox(-1.6F, -1.4F, -12.2F, 3.2F, 1.8F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(58, 69).addBox(-2.5F, 3.0F, -8.0F, 5.0F, 2.5F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(96, 69).addBox(-2.4F, 3.3F, -11.3F, 0.9F, 2.1F, 0.9F, new CubeDeformation(0.0F))
		.texOffs(100, 69).addBox(1.5F, 3.3F, -11.3F, 0.9F, 2.1F, 0.9F, new CubeDeformation(0.0F))
		.texOffs(230, 69).addBox(-1.1F, 3.4F, -11.4F, 2.2F, 0.7F, 0.6F, new CubeDeformation(0.0F))
		.texOffs(114, 25).addBox(-6.5F, -5.5F, -4.5F, 13.0F, 13.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0698F, 0.0F, 0.0F));

		PartDefinition ear_right_r1 = head.addOrReplaceChild("ear_right_r1", CubeListBuilder.create().texOffs(120, 69).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.1F, -4.2F, -5.9F, 0.1396F, 0.0F, 0.2443F));

		PartDefinition ear_left_r1 = head.addOrReplaceChild("ear_left_r1", CubeListBuilder.create().texOffs(114, 69).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.1F, -4.2F, -5.9F, 0.1396F, 0.0F, -0.2443F));

		PartDefinition bridge_r1 = head.addOrReplaceChild("bridge_r1", CubeListBuilder.create().texOffs(182, 60).addBox(-1.5F, -1.1F, -4.5F, 3.0F, 1.1F, 4.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.6F, -6.5F, 0.1047F, 0.0F, 0.0F));

		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(154, 45).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 2.5F, 5.5F, new CubeDeformation(0.0F))
		.texOffs(42, 69).addBox(-1.6F, 0.3F, -4.0F, 3.2F, 0.6F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(222, 69).addBox(-2.0F, -1.2F, -4.8F, 0.8F, 1.6F, 0.8F, new CubeDeformation(0.0F))
		.texOffs(226, 69).addBox(1.2F, -1.2F, -4.8F, 0.8F, 1.6F, 0.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.5F, -6.0F, 0.2094F, 0.0F, 0.0F));

		PartDefinition mane_short = head.addOrReplaceChild("mane_short", CubeListBuilder.create().texOffs(182, 0).addBox(-7.5F, -6.5F, -2.75F, 15.0F, 14.0F, 5.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.5F, -1.75F));

		PartDefinition mane_mid = head.addOrReplaceChild("mane_mid", CubeListBuilder.create().texOffs(52, 0).addBox(-9.0F, -8.0F, -2.5F, 18.0F, 17.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.5F, -0.5F));

		PartDefinition mane_long = head.addOrReplaceChild("mane_long", CubeListBuilder.create().texOffs(0, 0).addBox(-10.5F, -9.5F, -2.5F, 21.0F, 20.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.5F, 1.0F));

		PartDefinition mane_drape = mane_long.addOrReplaceChild("mane_drape", CubeListBuilder.create().texOffs(0, 25).addBox(-8.0F, -8.0F, -2.0F, 16.0F, 16.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.5F, 4.5F));

		PartDefinition crest_4 = head.addOrReplaceChild("crest_4", CubeListBuilder.create().texOffs(60, 60).addBox(1.5F, -5.2F, -1.4F, 0.0F, 5.5F, 2.4F, new CubeDeformation(0.0F))
		.texOffs(30, 69).addBox(0.3F, -5.2F, -0.2F, 2.4F, 5.5F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(100, 45).addBox(0.0F, -7.2F, -1.4F, 0.0F, 7.5F, 2.4F, new CubeDeformation(0.0F))
		.texOffs(176, 60).addBox(-1.2F, -7.2F, -0.2F, 2.4F, 7.5F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(66, 60).addBox(-1.5F, -5.2F, -1.4F, 0.0F, 5.5F, 2.4F, new CubeDeformation(0.0F))
		.texOffs(36, 69).addBox(-2.7F, -5.2F, -0.2F, 2.4F, 5.5F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.5F, -6.0F));

		PartDefinition halo_5 = head.addOrReplaceChild("halo_5", CubeListBuilder.create(), PartPose.offset(0.0F, 0.5F, 3.8F));

		PartDefinition halo_flame_n_r1 = halo_5.addOrReplaceChild("halo_flame_n_r1", CubeListBuilder.create().texOffs(20, 69).addBox(-2.5F, -7.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-11.3F, 4.05F, 0.0F, 0.0F, 0.0F, 4.3684F));

		PartDefinition halo_flame_m_r1 = halo_5.addOrReplaceChild("halo_flame_m_r1", CubeListBuilder.create().texOffs(50, 60).addBox(-2.5F, -9.0F, 0.0F, 5.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.42F, 8.55F, 0.0F, 0.0F, 0.0F, 3.9195F));

		PartDefinition halo_flame_l_r1 = halo_5.addOrReplaceChild("halo_flame_l_r1", CubeListBuilder.create().texOffs(10, 69).addBox(-2.5F, -7.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.88F, 11.36F, 0.0F, 0.0F, 0.0F, 3.4708F));

		PartDefinition halo_flame_k_r1 = halo_5.addOrReplaceChild("halo_flame_k_r1", CubeListBuilder.create().texOffs(40, 60).addBox(-2.5F, -9.0F, 0.0F, 5.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.43F, 11.91F, 0.0F, 0.0F, 0.0F, 3.0219F));

		PartDefinition halo_flame_j_r1 = halo_5.addOrReplaceChild("halo_flame_j_r1", CubeListBuilder.create().texOffs(0, 69).addBox(-2.5F, -7.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.46F, 10.11F, 0.0F, 0.0F, 0.0F, 2.5731F));

		PartDefinition halo_flame_i_r1 = halo_5.addOrReplaceChild("halo_flame_i_r1", CubeListBuilder.create().texOffs(30, 60).addBox(-2.5F, -9.0F, 0.0F, 5.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.21F, 6.31F, 0.0F, 0.0F, 0.0F, 2.1242F));

		PartDefinition halo_flame_h_r1 = halo_5.addOrReplaceChild("halo_flame_h_r1", CubeListBuilder.create().texOffs(238, 60).addBox(-2.5F, -7.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.93F, 1.25F, 0.0F, 0.0F, 0.0F, 1.6755F));

		PartDefinition halo_flame_g_r1 = halo_5.addOrReplaceChild("halo_flame_g_r1", CubeListBuilder.create().texOffs(20, 60).addBox(-2.5F, -9.0F, 0.0F, 5.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.3F, -4.05F, 0.0F, 0.0F, 0.0F, 1.2268F));

		PartDefinition halo_flame_f_r1 = halo_5.addOrReplaceChild("halo_flame_f_r1", CubeListBuilder.create().texOffs(228, 60).addBox(-2.5F, -7.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.42F, -8.55F, 0.0F, 0.0F, 0.0F, 0.7779F));

		PartDefinition halo_flame_e_r1 = halo_5.addOrReplaceChild("halo_flame_e_r1", CubeListBuilder.create().texOffs(10, 60).addBox(-2.5F, -9.0F, 0.0F, 5.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.88F, -11.36F, 0.0F, 0.0F, 0.0F, 0.3292F));

		PartDefinition halo_flame_d_r1 = halo_5.addOrReplaceChild("halo_flame_d_r1", CubeListBuilder.create().texOffs(218, 60).addBox(-2.5F, -7.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.43F, -11.91F, 0.0F, 0.0F, 0.0F, -0.1197F));

		PartDefinition halo_flame_c_r1 = halo_5.addOrReplaceChild("halo_flame_c_r1", CubeListBuilder.create().texOffs(0, 60).addBox(-2.5F, -9.0F, 0.0F, 5.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.46F, -10.11F, 0.0F, 0.0F, 0.0F, -0.5685F));

		PartDefinition halo_flame_b_r1 = halo_5.addOrReplaceChild("halo_flame_b_r1", CubeListBuilder.create().texOffs(208, 60).addBox(-2.5F, -7.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.21F, -6.31F, 0.0F, 0.0F, 0.0F, -1.0174F));

		PartDefinition halo_flame_a_r1 = halo_5.addOrReplaceChild("halo_flame_a_r1", CubeListBuilder.create().texOffs(244, 45).addBox(-2.5F, -9.0F, 0.0F, 5.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-11.93F, -1.25F, 0.0F, 0.0F, 0.0F, -1.4661F));

		PartDefinition leg_front_left = body.addOrReplaceChild("leg_front_left", CubeListBuilder.create().texOffs(22, 45).addBox(-2.0F, -2.0F, -2.25F, 4.0F, 9.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(-3.5F, 2.0F, -13.0F));

		PartDefinition leg_front_left_lower = leg_front_left.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create().texOffs(212, 45).addBox(-1.75F, -0.5F, -2.0F, 3.5F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));

		PartDefinition paw_front_left = leg_front_left_lower.addOrReplaceChild("paw_front_left", CubeListBuilder.create().texOffs(72, 60).addBox(-2.1F, -0.5F, -3.2F, 4.2F, 2.0F, 5.2F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.5F, 0.0F));

		PartDefinition claws_front_left_3 = paw_front_left.addOrReplaceChild("claws_front_left_3", CubeListBuilder.create().texOffs(126, 69).addBox(1.1F, -0.5F, -1.6F, 0.8F, 1.0F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(132, 69).addBox(0.05F, -0.5F, -1.6F, 0.8F, 1.0F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(138, 69).addBox(-1.0F, -0.5F, -1.6F, 0.8F, 1.0F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(144, 69).addBox(-2.05F, -0.5F, -1.6F, 0.8F, 1.0F, 1.8F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 1.0F, -3.2F));

		PartDefinition leg_hind_left = body.addOrReplaceChild("leg_hind_left", CubeListBuilder.create().texOffs(224, 25).addBox(-2.25F, -1.0F, -3.0F, 4.5F, 9.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.5F, 0.0F, 4.5F));

		PartDefinition leg_hind_left_lower = leg_hind_left.addOrReplaceChild("leg_hind_left_lower", CubeListBuilder.create().texOffs(68, 45).addBox(-1.75F, -0.5F, -1.5F, 3.5F, 6.5F, 3.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.5F, -1.0F, 0.2094F, 0.0F, 0.0F));

		PartDefinition paw_hind_left = leg_hind_left_lower.addOrReplaceChild("paw_hind_left", CubeListBuilder.create().texOffs(94, 60).addBox(-2.1F, -0.5F, -2.7F, 4.2F, 2.0F, 5.2F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, -0.2094F, 0.0F, 0.0F));

		PartDefinition claws_hind_left_3 = paw_hind_left.addOrReplaceChild("claws_hind_left_3", CubeListBuilder.create().texOffs(150, 69).addBox(1.1F, -0.5F, -1.4F, 0.8F, 1.0F, 1.6F, new CubeDeformation(0.0F))
		.texOffs(156, 69).addBox(0.05F, -0.5F, -1.4F, 0.8F, 1.0F, 1.6F, new CubeDeformation(0.0F))
		.texOffs(162, 69).addBox(-1.0F, -0.5F, -1.4F, 0.8F, 1.0F, 1.6F, new CubeDeformation(0.0F))
		.texOffs(168, 69).addBox(-2.05F, -0.5F, -1.4F, 0.8F, 1.0F, 1.6F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 1.0F, -2.7F));

		PartDefinition leg_front_right = body.addOrReplaceChild("leg_front_right", CubeListBuilder.create().texOffs(40, 45).addBox(-2.0F, -2.0F, -2.25F, 4.0F, 9.0F, 4.5F, new CubeDeformation(0.0F)), PartPose.offset(3.5F, 2.0F, -13.0F));

		PartDefinition leg_front_right_lower = leg_front_right.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create().texOffs(228, 45).addBox(-1.75F, -0.5F, -2.0F, 3.5F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));

		PartDefinition paw_front_right = leg_front_right_lower.addOrReplaceChild("paw_front_right", CubeListBuilder.create().texOffs(116, 60).addBox(-2.1F, -0.5F, -3.2F, 4.2F, 2.0F, 5.2F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.5F, 0.0F));

		PartDefinition claws_front_right_3 = paw_front_right.addOrReplaceChild("claws_front_right_3", CubeListBuilder.create().texOffs(174, 69).addBox(-1.9F, -0.5F, -1.6F, 0.8F, 1.0F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(180, 69).addBox(-0.85F, -0.5F, -1.6F, 0.8F, 1.0F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(186, 69).addBox(0.2F, -0.5F, -1.6F, 0.8F, 1.0F, 1.8F, new CubeDeformation(0.0F))
		.texOffs(192, 69).addBox(1.25F, -0.5F, -1.6F, 0.8F, 1.0F, 1.8F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 1.0F, -3.2F));

		PartDefinition leg_hind_right = body.addOrReplaceChild("leg_hind_right", CubeListBuilder.create().texOffs(0, 45).addBox(-2.25F, -1.0F, -3.0F, 4.5F, 9.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(3.5F, 0.0F, 4.5F));

		PartDefinition leg_hind_right_lower = leg_hind_right.addOrReplaceChild("leg_hind_right_lower", CubeListBuilder.create().texOffs(84, 45).addBox(-1.75F, -0.5F, -1.5F, 3.5F, 6.5F, 3.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.5F, -1.0F, 0.2094F, 0.0F, 0.0F));

		PartDefinition paw_hind_right = leg_hind_right_lower.addOrReplaceChild("paw_hind_right", CubeListBuilder.create().texOffs(138, 60).addBox(-2.1F, -0.5F, -2.7F, 4.2F, 2.0F, 5.2F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, -0.2094F, 0.0F, 0.0F));

		PartDefinition claws_hind_right_3 = paw_hind_right.addOrReplaceChild("claws_hind_right_3", CubeListBuilder.create().texOffs(198, 69).addBox(-1.9F, -0.5F, -1.4F, 0.8F, 1.0F, 1.6F, new CubeDeformation(0.0F))
		.texOffs(204, 69).addBox(-0.85F, -0.5F, -1.4F, 0.8F, 1.0F, 1.6F, new CubeDeformation(0.0F))
		.texOffs(210, 69).addBox(0.2F, -0.5F, -1.4F, 0.8F, 1.0F, 1.6F, new CubeDeformation(0.0F))
		.texOffs(216, 69).addBox(1.25F, -0.5F, -1.4F, 0.8F, 1.0F, 1.6F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 1.0F, -2.7F));

		return LayerDefinition.create(meshdefinition, 256, 128);
	}

	/** The texture for a rank: the Apex wears a white mane. */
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
	public void setupAnim(AshmaneLionRenderState state) {
		super.setupAnim(state);
		showRank(state.rank);
		showMane(state.mane);
		this.neck.yRot += state.yRot * Mth.DEG_TO_RAD * 0.4F;
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.6F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD;
		// The flame layer runs all the time, under everything else, on the entity's own clock.
		KeyframeAnimations.animate(this, AshmaneLionAnimations.flames, (long) (state.ageInTicks * 50.0F), 1.0F, this.flameCache);
		// Stalking and running are gaits of their own; the plain walk only plays when neither is on.
		if (!state.stalk.isStarted() && !state.run.isStarted()) {
			this.animateWalk(AshmaneLionAnimations.walk, state.walkAnimationPos * state.pace, state.walkAnimationSpeed, 2.0F, 2.5F);
		}
		// A Yearling's gaits run quicker and a Grizzled one's slower (BeastAge.pace).
		this.animate(state.idle, AshmaneLionAnimations.idle, state.ageInTicks, state.pace);
		this.animate(state.stalk, AshmaneLionAnimations.stalk, state.ageInTicks, state.pace);
		this.animate(state.run, AshmaneLionAnimations.run, state.ageInTicks, state.pace);
		this.animate(state.swipeLeft, AshmaneLionAnimations.swipe_left, state.ageInTicks);
		this.animate(state.swipeRight, AshmaneLionAnimations.swipe_right, state.ageInTicks);
		this.animate(state.spitEmber, AshmaneLionAnimations.spit_ember, state.ageInTicks);
		this.animate(state.roar, AshmaneLionAnimations.roar, state.ageInTicks);
		this.animate(state.leapWindup, AshmaneLionAnimations.leap_windup, state.ageInTicks);
		this.animate(state.leap, AshmaneLionAnimations.leap, state.ageInTicks);
		this.animate(state.answerFire, AshmaneLionAnimations.answer_fire, state.ageInTicks);
		this.animate(state.doused, AshmaneLionAnimations.doused, state.ageInTicks);
		this.animate(state.sunRoar, AshmaneLionAnimations.sun_roar, state.ageInTicks);
		this.animate(state.hurt, AshmaneLionAnimations.hurt, state.ageInTicks);
		this.animate(state.death, AshmaneLionAnimations.death, state.ageInTicks);
	}

	/** A part whose name ends in a rank number shows from that rank up; everything else always shows. */
	private void showRank(int rank) {
		this.tail_flame_2.visible = rank >= 2;
		this.crest_4.visible = rank >= 4;
		this.halo_5.visible = rank >= 5;
		this.claws_front_left_3.visible = rank >= 3;
		this.claws_hind_left_3.visible = rank >= 3;
		this.claws_front_right_3.visible = rank >= 3;
		this.claws_hind_right_3.visible = rank >= 3;
	}

	/**
	 * The mane is the gauge: 0 is the bare core ruff, and each level adds one collar, longest last.
	 * {@code mane_drape} hangs from {@code mane_long}, so it comes and goes with it.
	 */
	private void showMane(int mane) {
		this.mane_short.visible = mane >= 1;
		this.mane_mid.visible = mane >= 2;
		this.mane_long.visible = mane >= 3;
	}
}
