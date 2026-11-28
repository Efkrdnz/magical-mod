package com.efkrdnz.magical.client.model.beast;

import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.wolf.HornGauge;
import com.efkrdnz.magical.beast.wolf.ThunderhornRules;
import java.util.ArrayList;
import java.util.List;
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
 * Thunderhorn Wolf, a floor beast. Made in Blockbench 5.2.2 (Modded Entity, Box UV, 256x64 texture)
 * and ported to Minecraft 1.21.4 Mojang mappings: an {@link EntityModel} over a render state.
 *
 * <p>Ranks 1-5 share this one model. {@link #setupAnim} shows exactly one {@code horns_N} group,
 * {@code crystals_3} from rank 3, {@code spurs_4} (and the spur cubes parented to the legs and
 * tail) from rank 4 and {@code crown_5} (and the jaw tusks) at rank 5. Size per rank comes from the
 * {@code scale} attribute, not from the model.
 */
public class ThunderhornWolfModel extends EntityModel<ThunderhornWolfRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION =
			new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("magical", "thunderhorn_wolf"), "main");

	/** Per rank (index rank-1): each horn, each segment (root first), the segment and its tine. */
	private final List<List<List<List<ModelPart>>>> horns = List.of(new ArrayList<>(), new ArrayList<>(),
			new ArrayList<>(), new ArrayList<>(), new ArrayList<>());

	private final ModelPart rootPart;
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart ear_left;
	private final ModelPart ear_right;
	private final ModelPart horns_1;
	private final ModelPart horn_1_c_1;
	private final ModelPart horn_1_c_2;
	private final ModelPart horn_1_c_3;
	private final ModelPart horns_2;
	private final ModelPart horn_2_left_1;
	private final ModelPart horn_2_left_2;
	private final ModelPart horn_2_left_3;
	private final ModelPart horn_2_left_4;
	private final ModelPart horn_2_right_1;
	private final ModelPart horn_2_right_2;
	private final ModelPart horn_2_right_3;
	private final ModelPart horn_2_right_4;
	private final ModelPart horns_3;
	private final ModelPart horn_3_left_1;
	private final ModelPart horn_3_left_2;
	private final ModelPart horn_3_left_2_tine;
	private final ModelPart horn_3_left_3;
	private final ModelPart horn_3_left_4;
	private final ModelPart horn_3_right_1;
	private final ModelPart horn_3_right_2;
	private final ModelPart horn_3_right_2_tine;
	private final ModelPart horn_3_right_3;
	private final ModelPart horn_3_right_4;
	private final ModelPart horns_4;
	private final ModelPart horn_4_left_1;
	private final ModelPart horn_4_left_2;
	private final ModelPart horn_4_left_2_tine;
	private final ModelPart horn_4_left_3;
	private final ModelPart horn_4_left_4;
	private final ModelPart horn_4_left_4_tine;
	private final ModelPart horn_4_left_5;
	private final ModelPart horn_4_right_1;
	private final ModelPart horn_4_right_2;
	private final ModelPart horn_4_right_2_tine;
	private final ModelPart horn_4_right_3;
	private final ModelPart horn_4_right_4;
	private final ModelPart horn_4_right_4_tine;
	private final ModelPart horn_4_right_5;
	private final ModelPart horns_5;
	private final ModelPart horn_5_c_1;
	private final ModelPart horn_5_c_2;
	private final ModelPart horn_5_c_3;
	private final ModelPart horn_5_left_1;
	private final ModelPart horn_5_left_2;
	private final ModelPart horn_5_left_2_tine;
	private final ModelPart horn_5_left_3;
	private final ModelPart horn_5_left_3_tine;
	private final ModelPart horn_5_left_4;
	private final ModelPart horn_5_left_5;
	private final ModelPart horn_5_left_5_tine;
	private final ModelPart horn_5_left_6;
	private final ModelPart horn_5_right_1;
	private final ModelPart horn_5_right_2;
	private final ModelPart horn_5_right_2_tine;
	private final ModelPart horn_5_right_3;
	private final ModelPart horn_5_right_3_tine;
	private final ModelPart horn_5_right_4;
	private final ModelPart horn_5_right_5;
	private final ModelPart horn_5_right_5_tine;
	private final ModelPart horn_5_right_6;
	private final ModelPart hackles;
	private final ModelPart leg_front_left;
	private final ModelPart leg_front_left_lower;
	private final ModelPart paw_front_left;
	private final ModelPart leg_hind_left;
	private final ModelPart leg_hind_left_lower;
	private final ModelPart foot_hind_left;
	private final ModelPart paw_hind_left;
	private final ModelPart leg_front_right;
	private final ModelPart leg_front_right_lower;
	private final ModelPart paw_front_right;
	private final ModelPart leg_hind_right;
	private final ModelPart leg_hind_right_lower;
	private final ModelPart foot_hind_right;
	private final ModelPart paw_hind_right;
	private final ModelPart tail;
	private final ModelPart tail_mid;
	private final ModelPart tail_tip;
	private final ModelPart crystals_3;
	private final ModelPart spurs_4;
	private final ModelPart crown_5;

	public ThunderhornWolfModel(ModelPart root) {
		super(root);
		this.rootPart = root.getChild("root");
		this.body = this.rootPart.getChild("body");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.ear_left = this.head.getChild("ear_left");
		this.ear_right = this.head.getChild("ear_right");
		this.horns_1 = this.head.getChild("horns_1");
		this.horn_1_c_1 = this.horns_1.getChild("horn_1_c_1");
		this.horn_1_c_2 = this.horn_1_c_1.getChild("horn_1_c_2");
		this.horn_1_c_3 = this.horn_1_c_2.getChild("horn_1_c_3");
		this.horns_2 = this.head.getChild("horns_2");
		this.horn_2_left_1 = this.horns_2.getChild("horn_2_left_1");
		this.horn_2_left_2 = this.horn_2_left_1.getChild("horn_2_left_2");
		this.horn_2_left_3 = this.horn_2_left_2.getChild("horn_2_left_3");
		this.horn_2_left_4 = this.horn_2_left_3.getChild("horn_2_left_4");
		this.horn_2_right_1 = this.horns_2.getChild("horn_2_right_1");
		this.horn_2_right_2 = this.horn_2_right_1.getChild("horn_2_right_2");
		this.horn_2_right_3 = this.horn_2_right_2.getChild("horn_2_right_3");
		this.horn_2_right_4 = this.horn_2_right_3.getChild("horn_2_right_4");
		this.horns_3 = this.head.getChild("horns_3");
		this.horn_3_left_1 = this.horns_3.getChild("horn_3_left_1");
		this.horn_3_left_2 = this.horn_3_left_1.getChild("horn_3_left_2");
		this.horn_3_left_2_tine = this.horn_3_left_2.getChild("horn_3_left_2_tine");
		this.horn_3_left_3 = this.horn_3_left_2.getChild("horn_3_left_3");
		this.horn_3_left_4 = this.horn_3_left_3.getChild("horn_3_left_4");
		this.horn_3_right_1 = this.horns_3.getChild("horn_3_right_1");
		this.horn_3_right_2 = this.horn_3_right_1.getChild("horn_3_right_2");
		this.horn_3_right_2_tine = this.horn_3_right_2.getChild("horn_3_right_2_tine");
		this.horn_3_right_3 = this.horn_3_right_2.getChild("horn_3_right_3");
		this.horn_3_right_4 = this.horn_3_right_3.getChild("horn_3_right_4");
		this.horns_4 = this.head.getChild("horns_4");
		this.horn_4_left_1 = this.horns_4.getChild("horn_4_left_1");
		this.horn_4_left_2 = this.horn_4_left_1.getChild("horn_4_left_2");
		this.horn_4_left_2_tine = this.horn_4_left_2.getChild("horn_4_left_2_tine");
		this.horn_4_left_3 = this.horn_4_left_2.getChild("horn_4_left_3");
		this.horn_4_left_4 = this.horn_4_left_3.getChild("horn_4_left_4");
		this.horn_4_left_4_tine = this.horn_4_left_4.getChild("horn_4_left_4_tine");
		this.horn_4_left_5 = this.horn_4_left_4.getChild("horn_4_left_5");
		this.horn_4_right_1 = this.horns_4.getChild("horn_4_right_1");
		this.horn_4_right_2 = this.horn_4_right_1.getChild("horn_4_right_2");
		this.horn_4_right_2_tine = this.horn_4_right_2.getChild("horn_4_right_2_tine");
		this.horn_4_right_3 = this.horn_4_right_2.getChild("horn_4_right_3");
		this.horn_4_right_4 = this.horn_4_right_3.getChild("horn_4_right_4");
		this.horn_4_right_4_tine = this.horn_4_right_4.getChild("horn_4_right_4_tine");
		this.horn_4_right_5 = this.horn_4_right_4.getChild("horn_4_right_5");
		this.horns_5 = this.head.getChild("horns_5");
		this.horn_5_c_1 = this.horns_5.getChild("horn_5_c_1");
		this.horn_5_c_2 = this.horn_5_c_1.getChild("horn_5_c_2");
		this.horn_5_c_3 = this.horn_5_c_2.getChild("horn_5_c_3");
		this.horn_5_left_1 = this.horns_5.getChild("horn_5_left_1");
		this.horn_5_left_2 = this.horn_5_left_1.getChild("horn_5_left_2");
		this.horn_5_left_2_tine = this.horn_5_left_2.getChild("horn_5_left_2_tine");
		this.horn_5_left_3 = this.horn_5_left_2.getChild("horn_5_left_3");
		this.horn_5_left_3_tine = this.horn_5_left_3.getChild("horn_5_left_3_tine");
		this.horn_5_left_4 = this.horn_5_left_3.getChild("horn_5_left_4");
		this.horn_5_left_5 = this.horn_5_left_4.getChild("horn_5_left_5");
		this.horn_5_left_5_tine = this.horn_5_left_5.getChild("horn_5_left_5_tine");
		this.horn_5_left_6 = this.horn_5_left_5.getChild("horn_5_left_6");
		this.horn_5_right_1 = this.horns_5.getChild("horn_5_right_1");
		this.horn_5_right_2 = this.horn_5_right_1.getChild("horn_5_right_2");
		this.horn_5_right_2_tine = this.horn_5_right_2.getChild("horn_5_right_2_tine");
		this.horn_5_right_3 = this.horn_5_right_2.getChild("horn_5_right_3");
		this.horn_5_right_3_tine = this.horn_5_right_3.getChild("horn_5_right_3_tine");
		this.horn_5_right_4 = this.horn_5_right_3.getChild("horn_5_right_4");
		this.horn_5_right_5 = this.horn_5_right_4.getChild("horn_5_right_5");
		this.horn_5_right_5_tine = this.horn_5_right_5.getChild("horn_5_right_5_tine");
		this.horn_5_right_6 = this.horn_5_right_5.getChild("horn_5_right_6");
		this.hackles = this.body.getChild("hackles");
		this.leg_front_left = this.body.getChild("leg_front_left");
		this.leg_front_left_lower = this.leg_front_left.getChild("leg_front_left_lower");
		this.paw_front_left = this.leg_front_left_lower.getChild("paw_front_left");
		this.leg_hind_left = this.body.getChild("leg_hind_left");
		this.leg_hind_left_lower = this.leg_hind_left.getChild("leg_hind_left_lower");
		this.foot_hind_left = this.leg_hind_left_lower.getChild("foot_hind_left");
		this.paw_hind_left = this.foot_hind_left.getChild("paw_hind_left");
		this.leg_front_right = this.body.getChild("leg_front_right");
		this.leg_front_right_lower = this.leg_front_right.getChild("leg_front_right_lower");
		this.paw_front_right = this.leg_front_right_lower.getChild("paw_front_right");
		this.leg_hind_right = this.body.getChild("leg_hind_right");
		this.leg_hind_right_lower = this.leg_hind_right.getChild("leg_hind_right_lower");
		this.foot_hind_right = this.leg_hind_right_lower.getChild("foot_hind_right");
		this.paw_hind_right = this.foot_hind_right.getChild("paw_hind_right");
		this.tail = this.body.getChild("tail");
		this.tail_mid = this.tail.getChild("tail_mid");
		this.tail_tip = this.tail_mid.getChild("tail_tip");
		this.crystals_3 = this.body.getChild("crystals_3");
		this.spurs_4 = this.body.getChild("spurs_4");
		this.crown_5 = this.body.getChild("crown_5");
		ModelPart[] hornSets = {horns_1, horns_2, horns_3, horns_4, horns_5};
		for (int rank = 1; rank <= hornSets.length; rank++) {
			for (String side : new String[]{"left", "right", "c"}) {
				collectHorn(hornSets[rank - 1], rank, side);
			}
		}
	}

	/**
	 * One horn's segments, root first, with the tines grown from each. Segments nest (segment k+1 is a
	 * child of k), so the gauge hides a segment's own cubes with {@code skipDraw} rather than its
	 * {@code visible} flag, which would take every segment above it along.
	 */
	private void collectHorn(ModelPart set, int rank, String side) {
		ModelPart parent = set;
		List<List<ModelPart>> segments = new ArrayList<>();
		for (int k = 1; ; k++) {
			String name = "horn_" + rank + "_" + side + "_" + k;
			if (!parent.hasChild(name)) {
				break;
			}
			ModelPart segment = parent.getChild(name);
			List<ModelPart> parts = new ArrayList<>();
			parts.add(segment);
			if (segment.hasChild(name + "_tine")) {
				parts.add(segment.getChild(name + "_tine"));
			}
			segments.add(parts);
			parent = segment;
		}
		if (!segments.isEmpty()) {
			horns.get(rank - 1).add(segments);
		}
	}

	/**
	 * For the glow pass: only the lit levels of this rank's horns draw, from the root up; the rest of
	 * the glow (eyes, cracks, crystals) is untouched. Call {@link #unlightHorns} after the pass.
	 */
	public void lightHorns(int rank, int charges) {
		int r = Math.max(1, Math.min(5, rank));
		int levels = ThunderhornRules.hornLevels(BeastRank.of(r));
		for (List<List<ModelPart>> horn : horns.get(r - 1)) {
			int lit = HornGauge.litSegments(levels, charges, horn.size());
			for (int k = 0; k < horn.size(); k++) {
				for (ModelPart part : horn.get(k)) {
					part.skipDraw = k >= lit;
				}
			}
		}
	}

	public void unlightHorns() {
		for (List<List<List<ModelPart>>> rank : horns) {
			for (List<List<ModelPart>> horn : rank) {
				for (List<ModelPart> segment : horn) {
					for (ModelPart part : segment) {
						part.skipDraw = false;
					}
				}
			}
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -5.0F, -13.0F, 12.0F, 12.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(62, 22).addBox(-5.0F, -8.0F, -12.0F, 10.0F, 4.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(88, 0).addBox(-5.0F, -4.0F, -3.0F, 10.0F, 9.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(32, 22).addBox(-4.0F, -3.5F, 4.0F, 8.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(200, 0).addBox(-5.0F, -3.0F, 11.0F, 10.0F, 8.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -16.0F, 0.0F));

		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(122, 0).addBox(-4.5F, -2.0F, -7.0F, 9.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, -12.0F, 0.3491F, 0.0F, 0.0F));

		PartDefinition neck_spike_right_r1 = neck.addOrReplaceChild("neck_spike_right_r1", CubeListBuilder.create().texOffs(136, 45).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, -1.0F, -2.0F, -0.7854F, 0.0F, 0.4363F));

		PartDefinition neck_spike_left_r1 = neck.addOrReplaceChild("neck_spike_left_r1", CubeListBuilder.create().texOffs(128, 45).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.5F, -1.0F, -2.0F, -0.7854F, 0.0F, -0.4363F));

		PartDefinition neck_spike_3_r1 = neck.addOrReplaceChild("neck_spike_3_r1", CubeListBuilder.create().texOffs(50, 36).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 1.0F, -0.9599F, 0.0F, 0.0F));

		PartDefinition neck_spike_2_r1 = neck.addOrReplaceChild("neck_spike_2_r1", CubeListBuilder.create().texOffs(166, 36).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, -1.5F, -0.9599F, 0.0F, 0.0F));

		PartDefinition neck_spike_1_r1 = neck.addOrReplaceChild("neck_spike_1_r1", CubeListBuilder.create().texOffs(120, 45).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, -4.0F, -0.9599F, 0.0F, 0.0F));

		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 22).addBox(-4.5F, -4.0F, -7.0F, 9.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(100, 52).addBox(-5.0F, -4.0F, -8.0F, 10.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(132, 22).addBox(-3.0F, -2.0F, -15.0F, 6.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(84, 58).addBox(-1.5F, -2.5F, -15.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(8, 58).addBox(-2.8F, 2.0F, -14.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(12, 58).addBox(1.8F, 2.0F, -14.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(180, 58).addBox(-3.0F, 2.0F, -12.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(184, 58).addBox(2.0F, 2.0F, -12.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(188, 58).addBox(-3.0F, 2.0F, -10.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(192, 58).addBox(2.0F, 2.0F, -10.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(196, 58).addBox(-3.0F, 2.0F, -8.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(200, 58).addBox(2.0F, 2.0F, -8.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.0F, -6.0F, 0.0873F, 0.0F, 0.0F));

		PartDefinition cheek_spike_right_r1 = head.addOrReplaceChild("cheek_spike_right_r1", CubeListBuilder.create().texOffs(90, 52).addBox(-0.5F, -4.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, 3.0F, -3.0F, -0.6981F, 0.0F, 0.6981F));

		PartDefinition cheek_spike_left_r1 = head.addOrReplaceChild("cheek_spike_left_r1", CubeListBuilder.create().texOffs(84, 52).addBox(-0.5F, -4.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, 3.0F, -3.0F, -0.6981F, 0.0F, -0.6981F));

		PartDefinition eye_right_r1 = head.addOrReplaceChild("eye_right_r1", CubeListBuilder.create().texOffs(100, 58).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, -1.1F, -6.4F, 0.0F, 0.0F, -0.4189F));

		PartDefinition eye_left_r1 = head.addOrReplaceChild("eye_left_r1", CubeListBuilder.create().texOffs(92, 58).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.0F, -1.1F, -6.4F, 0.0F, 0.0F, 0.4189F));

		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(160, 22).addBox(-2.5F, 0.0F, -8.0F, 5.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(172, 45).addBox(-1.5F, -0.5F, -6.0F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(16, 58).addBox(-2.5F, -3.0F, -7.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(20, 58).addBox(1.5F, -3.0F, -7.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(204, 58).addBox(-2.5F, -2.0F, -5.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(208, 58).addBox(1.5F, -2.0F, -5.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(212, 58).addBox(-2.5F, -2.0F, -3.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(216, 58).addBox(1.5F, -2.0F, -3.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.0F, -6.0F, 0.4887F, 0.0F, 0.0F));

		PartDefinition tusk_right_r1 = jaw.addOrReplaceChild("tusk_right_r1", CubeListBuilder.create().texOffs(198, 36).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, 2.0F, -2.0F, 0.6109F, 0.0F, 0.2618F));

		PartDefinition tusk_left_r1 = jaw.addOrReplaceChild("tusk_left_r1", CubeListBuilder.create().texOffs(190, 36).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.5F, 2.0F, -2.0F, 0.6109F, 0.0F, -0.2618F));

		PartDefinition ear_left = head.addOrReplaceChild("ear_left", CubeListBuilder.create().texOffs(150, 36).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.5F, -4.0F, -2.0F, -0.7854F, 0.0F, -0.3491F));

		PartDefinition ear_right = head.addOrReplaceChild("ear_right", CubeListBuilder.create().texOffs(158, 36).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, -4.0F, -2.0F, -0.7854F, 0.0F, 0.3491F));

		PartDefinition horns_1 = head.addOrReplaceChild("horns_1", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, -4.0F));

		PartDefinition horn_1_c_1 = horns_1.addOrReplaceChild("horn_1_c_1", CubeListBuilder.create().texOffs(212, 45).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.5F, -0.6981F, 0.0F, 0.0F));

		PartDefinition horn_1_c_2 = horn_1_c_1.addOrReplaceChild("horn_1_c_2", CubeListBuilder.create().texOffs(134, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.4363F, 0.0F, 0.2618F));

		PartDefinition horn_1_c_3 = horn_1_c_2.addOrReplaceChild("horn_1_c_3", CubeListBuilder.create().texOffs(220, 58).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.3491F, 0.0F, -0.5236F));

		PartDefinition horns_2 = head.addOrReplaceChild("horns_2", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, -4.0F));

		PartDefinition horn_2_left_1 = horns_2.addOrReplaceChild("horn_2_left_1", CubeListBuilder.create().texOffs(224, 45).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, -1.0472F, 0.0F, -0.6109F));

		PartDefinition horn_2_left_2 = horn_2_left_1.addOrReplaceChild("horn_2_left_2", CubeListBuilder.create().texOffs(142, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.5236F, 0.0F, 0.6981F));

		PartDefinition horn_2_left_3 = horn_2_left_2.addOrReplaceChild("horn_2_left_3", CubeListBuilder.create().texOffs(150, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.4363F, 0.0F, -0.7854F));

		PartDefinition horn_2_left_4 = horn_2_left_3.addOrReplaceChild("horn_2_left_4", CubeListBuilder.create().texOffs(224, 58).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.2618F, 0.0F, 0.6981F));

		PartDefinition horn_2_right_1 = horns_2.addOrReplaceChild("horn_2_right_1", CubeListBuilder.create().texOffs(236, 45).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, -1.0472F, 0.0F, 0.6109F));

		PartDefinition horn_2_right_2 = horn_2_right_1.addOrReplaceChild("horn_2_right_2", CubeListBuilder.create().texOffs(158, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.5236F, 0.0F, -0.6981F));

		PartDefinition horn_2_right_3 = horn_2_right_2.addOrReplaceChild("horn_2_right_3", CubeListBuilder.create().texOffs(166, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.4363F, 0.0F, 0.7854F));

		PartDefinition horn_2_right_4 = horn_2_right_3.addOrReplaceChild("horn_2_right_4", CubeListBuilder.create().texOffs(228, 58).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.2618F, 0.0F, -0.6981F));

		PartDefinition horns_3 = head.addOrReplaceChild("horns_3", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, -4.0F));

		PartDefinition horn_3_left_1 = horns_3.addOrReplaceChild("horn_3_left_1", CubeListBuilder.create().texOffs(14, 45).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, -1.0472F, 0.0F, -0.6109F));

		PartDefinition horn_3_left_2 = horn_3_left_1.addOrReplaceChild("horn_3_left_2", CubeListBuilder.create().texOffs(36, 52).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.5236F, 0.0F, 0.7854F));

		PartDefinition horn_3_left_2_tine = horn_3_left_2.addOrReplaceChild("horn_3_left_2_tine", CubeListBuilder.create().texOffs(24, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, -0.1745F, 0.0F, -1.2217F));

		PartDefinition horn_3_left_3 = horn_3_left_2.addOrReplaceChild("horn_3_left_3", CubeListBuilder.create().texOffs(174, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.4363F, 0.0F, -0.8727F));

		PartDefinition horn_3_left_4 = horn_3_left_3.addOrReplaceChild("horn_3_left_4", CubeListBuilder.create().texOffs(28, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.2618F, 0.0F, 0.7854F));

		PartDefinition horn_3_right_1 = horns_3.addOrReplaceChild("horn_3_right_1", CubeListBuilder.create().texOffs(26, 45).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, -1.0472F, 0.0F, 0.6109F));

		PartDefinition horn_3_right_2 = horn_3_right_1.addOrReplaceChild("horn_3_right_2", CubeListBuilder.create().texOffs(44, 52).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.5236F, 0.0F, -0.7854F));

		PartDefinition horn_3_right_2_tine = horn_3_right_2.addOrReplaceChild("horn_3_right_2_tine", CubeListBuilder.create().texOffs(32, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, -0.1745F, 0.0F, 1.2217F));

		PartDefinition horn_3_right_3 = horn_3_right_2.addOrReplaceChild("horn_3_right_3", CubeListBuilder.create().texOffs(182, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.4363F, 0.0F, 0.8727F));

		PartDefinition horn_3_right_4 = horn_3_right_3.addOrReplaceChild("horn_3_right_4", CubeListBuilder.create().texOffs(36, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.2618F, 0.0F, -0.7854F));

		PartDefinition horns_4 = head.addOrReplaceChild("horns_4", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, -4.0F));

		PartDefinition horn_4_left_1 = horns_4.addOrReplaceChild("horn_4_left_1", CubeListBuilder.create().texOffs(38, 45).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, -1.0472F, 0.0F, -0.6109F));

		PartDefinition horn_4_left_2 = horn_4_left_1.addOrReplaceChild("horn_4_left_2", CubeListBuilder.create().texOffs(50, 45).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.5236F, 0.0F, 0.7854F));

		PartDefinition horn_4_left_2_tine = horn_4_left_2.addOrReplaceChild("horn_4_left_2_tine", CubeListBuilder.create().texOffs(40, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, -0.1745F, 0.0F, -1.2217F));

		PartDefinition horn_4_left_3 = horn_4_left_2.addOrReplaceChild("horn_4_left_3", CubeListBuilder.create().texOffs(52, 52).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.4363F, 0.0F, -0.8727F));

		PartDefinition horn_4_left_4 = horn_4_left_3.addOrReplaceChild("horn_4_left_4", CubeListBuilder.create().texOffs(190, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.2618F, 0.0F, 0.7854F));

		PartDefinition horn_4_left_4_tine = horn_4_left_4.addOrReplaceChild("horn_4_left_4_tine", CubeListBuilder.create().texOffs(232, 58).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.1745F, 0.0F, 1.2217F));

		PartDefinition horn_4_left_5 = horn_4_left_4.addOrReplaceChild("horn_4_left_5", CubeListBuilder.create().texOffs(44, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.2618F, 0.0F, -0.6981F));

		PartDefinition horn_4_right_1 = horns_4.addOrReplaceChild("horn_4_right_1", CubeListBuilder.create().texOffs(62, 45).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, -1.0472F, 0.0F, 0.6109F));

		PartDefinition horn_4_right_2 = horn_4_right_1.addOrReplaceChild("horn_4_right_2", CubeListBuilder.create().texOffs(74, 45).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.5236F, 0.0F, -0.7854F));

		PartDefinition horn_4_right_2_tine = horn_4_right_2.addOrReplaceChild("horn_4_right_2_tine", CubeListBuilder.create().texOffs(48, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, -0.1745F, 0.0F, 1.2217F));

		PartDefinition horn_4_right_3 = horn_4_right_2.addOrReplaceChild("horn_4_right_3", CubeListBuilder.create().texOffs(60, 52).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.4363F, 0.0F, 0.8727F));

		PartDefinition horn_4_right_4 = horn_4_right_3.addOrReplaceChild("horn_4_right_4", CubeListBuilder.create().texOffs(198, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.2618F, 0.0F, -0.7854F));

		PartDefinition horn_4_right_4_tine = horn_4_right_4.addOrReplaceChild("horn_4_right_4_tine", CubeListBuilder.create().texOffs(236, 58).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.1745F, 0.0F, -1.2217F));

		PartDefinition horn_4_right_5 = horn_4_right_4.addOrReplaceChild("horn_4_right_5", CubeListBuilder.create().texOffs(52, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.2618F, 0.0F, 0.6981F));

		PartDefinition horns_5 = head.addOrReplaceChild("horns_5", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, -4.0F));

		PartDefinition horn_5_c_1 = horns_5.addOrReplaceChild("horn_5_c_1", CubeListBuilder.create().texOffs(0, 52).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.5F, -0.6981F, 0.0F, 0.0F));

		PartDefinition horn_5_c_2 = horn_5_c_1.addOrReplaceChild("horn_5_c_2", CubeListBuilder.create().texOffs(206, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.4363F, 0.0F, 0.3491F));

		PartDefinition horn_5_c_3 = horn_5_c_2.addOrReplaceChild("horn_5_c_3", CubeListBuilder.create().texOffs(56, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.3491F, 0.0F, -0.6109F));

		PartDefinition horn_5_left_1 = horns_5.addOrReplaceChild("horn_5_left_1", CubeListBuilder.create().texOffs(18, 36).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, -1.0472F, 0.0F, -0.6109F));

		PartDefinition horn_5_left_2 = horn_5_left_1.addOrReplaceChild("horn_5_left_2", CubeListBuilder.create().texOffs(126, 36).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.5236F, 0.0F, 0.7854F));

		PartDefinition horn_5_left_2_tine = horn_5_left_2.addOrReplaceChild("horn_5_left_2_tine", CubeListBuilder.create().texOffs(230, 52).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, -0.1745F, 0.0F, -1.2217F));

		PartDefinition horn_5_left_3 = horn_5_left_2.addOrReplaceChild("horn_5_left_3", CubeListBuilder.create().texOffs(86, 45).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.4363F, 0.0F, -0.8727F));

		PartDefinition horn_5_left_3_tine = horn_5_left_3.addOrReplaceChild("horn_5_left_3_tine", CubeListBuilder.create().texOffs(60, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, -0.1745F, 0.0F, 1.2217F));

		PartDefinition horn_5_left_4 = horn_5_left_3.addOrReplaceChild("horn_5_left_4", CubeListBuilder.create().texOffs(68, 52).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.3491F, 0.0F, 0.7854F));

		PartDefinition horn_5_left_5 = horn_5_left_4.addOrReplaceChild("horn_5_left_5", CubeListBuilder.create().texOffs(214, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.2618F, 0.0F, -0.6981F));

		PartDefinition horn_5_left_5_tine = horn_5_left_5.addOrReplaceChild("horn_5_left_5_tine", CubeListBuilder.create().texOffs(240, 58).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.1745F, 0.0F, -1.2217F));

		PartDefinition horn_5_left_6 = horn_5_left_5.addOrReplaceChild("horn_5_left_6", CubeListBuilder.create().texOffs(64, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.1745F, 0.0F, 0.6109F));

		PartDefinition horn_5_right_1 = horns_5.addOrReplaceChild("horn_5_right_1", CubeListBuilder.create().texOffs(34, 36).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, -1.0472F, 0.0F, 0.6109F));

		PartDefinition horn_5_right_2 = horn_5_right_1.addOrReplaceChild("horn_5_right_2", CubeListBuilder.create().texOffs(138, 36).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.5236F, 0.0F, -0.7854F));

		PartDefinition horn_5_right_2_tine = horn_5_right_2.addOrReplaceChild("horn_5_right_2_tine", CubeListBuilder.create().texOffs(234, 52).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, -0.1745F, 0.0F, 1.2217F));

		PartDefinition horn_5_right_3 = horn_5_right_2.addOrReplaceChild("horn_5_right_3", CubeListBuilder.create().texOffs(98, 45).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.4363F, 0.0F, 0.8727F));

		PartDefinition horn_5_right_3_tine = horn_5_right_3.addOrReplaceChild("horn_5_right_3_tine", CubeListBuilder.create().texOffs(68, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, -0.1745F, 0.0F, -1.2217F));

		PartDefinition horn_5_right_4 = horn_5_right_3.addOrReplaceChild("horn_5_right_4", CubeListBuilder.create().texOffs(76, 52).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.3491F, 0.0F, -0.7854F));

		PartDefinition horn_5_right_5 = horn_5_right_4.addOrReplaceChild("horn_5_right_5", CubeListBuilder.create().texOffs(222, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.2618F, 0.0F, 0.6981F));

		PartDefinition horn_5_right_5_tine = horn_5_right_5.addOrReplaceChild("horn_5_right_5_tine", CubeListBuilder.create().texOffs(244, 58).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.1745F, 0.0F, 1.2217F));

		PartDefinition horn_5_right_6 = horn_5_right_5.addOrReplaceChild("horn_5_right_6", CubeListBuilder.create().texOffs(72, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.1745F, 0.0F, -0.6109F));

		PartDefinition hackles = body.addOrReplaceChild("hackles", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, -8.0F));

		PartDefinition back_spike_4_r1 = hackles.addOrReplaceChild("back_spike_4_r1", CubeListBuilder.create().texOffs(126, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 23.0F, -0.9599F, 0.0F, 0.0F));

		PartDefinition back_spike_3_r1 = hackles.addOrReplaceChild("back_spike_3_r1", CubeListBuilder.create().texOffs(20, 52).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 20.0F, -0.9599F, 0.0F, 0.0F));

		PartDefinition back_spike_2_r1 = hackles.addOrReplaceChild("back_spike_2_r1", CubeListBuilder.create().texOffs(12, 52).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 11.0F, -0.9599F, 0.0F, 0.0F));

		PartDefinition back_spike_1_r1 = hackles.addOrReplaceChild("back_spike_1_r1", CubeListBuilder.create().texOffs(160, 45).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, -0.9599F, 0.0F, 0.0F));

		PartDefinition hump_spike_right_2_r1 = hackles.addOrReplaceChild("hump_spike_right_2_r1", CubeListBuilder.create().texOffs(152, 45).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, -3.0F, 3.0F, -0.7854F, 0.0F, 0.5236F));

		PartDefinition hump_spike_left_2_r1 = hackles.addOrReplaceChild("hump_spike_left_2_r1", CubeListBuilder.create().texOffs(144, 45).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.0F, -3.0F, 3.0F, -0.7854F, 0.0F, -0.5236F));

		PartDefinition hump_spike_right_1_r1 = hackles.addOrReplaceChild("hump_spike_right_1_r1", CubeListBuilder.create().texOffs(182, 36).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, -3.0F, -1.0F, -0.7854F, 0.0F, 0.5236F));

		PartDefinition hump_spike_left_1_r1 = hackles.addOrReplaceChild("hump_spike_left_1_r1", CubeListBuilder.create().texOffs(174, 36).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.0F, -3.0F, -1.0F, -0.7854F, 0.0F, -0.5236F));

		PartDefinition hump_spike_3_r1 = hackles.addOrReplaceChild("hump_spike_3_r1", CubeListBuilder.create().texOffs(58, 36).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 4.0F, -0.8727F, 0.0F, 0.0F));

		PartDefinition hump_spike_2_r1 = hackles.addOrReplaceChild("hump_spike_2_r1", CubeListBuilder.create().texOffs(186, 22).addBox(-1.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 1.0F, -0.8727F, 0.0F, 0.0F));

		PartDefinition hump_spike_1_r1 = hackles.addOrReplaceChild("hump_spike_1_r1", CubeListBuilder.create().texOffs(246, 22).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, -2.0F, -0.8727F, 0.0F, 0.0F));

		PartDefinition leg_front_left = body.addOrReplaceChild("leg_front_left", CubeListBuilder.create().texOffs(44, 0).addBox(-2.5F, -2.0F, -3.0F, 5.0F, 13.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.5F, -4.0F, -7.0F));

		PartDefinition elbow_spur_left_r1 = leg_front_left.addOrReplaceChild("elbow_spur_left_r1", CubeListBuilder.create().texOffs(246, 52).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, 10.0F, 3.0F, -1.7453F, 0.0F, 0.0F));

		PartDefinition leg_front_left_lower = leg_front_left.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create().texOffs(100, 22).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 10.0F, 0.0F));

		PartDefinition paw_front_left = leg_front_left_lower.addOrReplaceChild("paw_front_left", CubeListBuilder.create().texOffs(82, 36).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(108, 58).addBox(1.0F, 1.0F, -7.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(114, 58).addBox(-0.5F, 1.0F, -7.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(120, 58).addBox(-2.0F, 1.0F, -7.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

		PartDefinition leg_hind_left = body.addOrReplaceChild("leg_hind_left", CubeListBuilder.create().texOffs(156, 0).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 10.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -1.0F, 14.0F, -0.2618F, 0.0F, 0.0F));

		PartDefinition thigh_spur_left_r1 = leg_hind_left.addOrReplaceChild("thigh_spur_left_r1", CubeListBuilder.create().texOffs(0, 58).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 3.0F, -1.7453F, 0.0F, 0.0F));

		PartDefinition leg_hind_left_lower = leg_hind_left.addOrReplaceChild("leg_hind_left_lower", CubeListBuilder.create().texOffs(222, 22).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.8727F, 0.0F, 0.0F));

		PartDefinition foot_hind_left = leg_hind_left_lower.addOrReplaceChild("foot_hind_left", CubeListBuilder.create().texOffs(188, 45).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, -0.7854F, 0.0F, 0.0F));

		PartDefinition paw_hind_left = foot_hind_left.addOrReplaceChild("paw_hind_left", CubeListBuilder.create().texOffs(206, 36).addBox(-2.5F, -0.5F, -3.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(126, 58).addBox(1.0F, 0.5F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(132, 58).addBox(-0.5F, 0.5F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(138, 58).addBox(-2.0F, 0.5F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition leg_front_right = body.addOrReplaceChild("leg_front_right", CubeListBuilder.create().texOffs(66, 0).addBox(-2.5F, -2.0F, -3.0F, 5.0F, 13.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(5.5F, -4.0F, -7.0F));

		PartDefinition elbow_spur_right_r1 = leg_front_right.addOrReplaceChild("elbow_spur_right_r1", CubeListBuilder.create().texOffs(250, 52).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, 10.0F, 3.0F, -1.7453F, 0.0F, 0.0F));

		PartDefinition leg_front_right_lower = leg_front_right.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create().texOffs(116, 22).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 10.0F, 0.0F));

		PartDefinition paw_front_right = leg_front_right_lower.addOrReplaceChild("paw_front_right", CubeListBuilder.create().texOffs(104, 36).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(144, 58).addBox(-2.0F, 1.0F, -7.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(150, 58).addBox(-0.5F, 1.0F, -7.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(156, 58).addBox(1.0F, 1.0F, -7.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

		PartDefinition leg_hind_right = body.addOrReplaceChild("leg_hind_right", CubeListBuilder.create().texOffs(178, 0).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 10.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -1.0F, 14.0F, -0.2618F, 0.0F, 0.0F));

		PartDefinition thigh_spur_right_r1 = leg_hind_right.addOrReplaceChild("thigh_spur_right_r1", CubeListBuilder.create().texOffs(4, 58).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 3.0F, -1.7453F, 0.0F, 0.0F));

		PartDefinition leg_hind_right_lower = leg_hind_right.addOrReplaceChild("leg_hind_right_lower", CubeListBuilder.create().texOffs(234, 22).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.8727F, 0.0F, 0.0F));

		PartDefinition foot_hind_right = leg_hind_right_lower.addOrReplaceChild("foot_hind_right", CubeListBuilder.create().texOffs(200, 45).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, -0.7854F, 0.0F, 0.0F));

		PartDefinition paw_hind_right = foot_hind_right.addOrReplaceChild("paw_hind_right", CubeListBuilder.create().texOffs(226, 36).addBox(-2.5F, -0.5F, -3.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(162, 58).addBox(-2.0F, 0.5F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(168, 58).addBox(-0.5F, 0.5F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(174, 58).addBox(1.0F, 0.5F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(202, 22).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.5F, 17.0F, -0.3491F, 0.0F, 0.0F));

		PartDefinition tail_mid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create().texOffs(0, 36).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.2618F, 0.0F, 0.0F));

		PartDefinition tail_spike_2_r1 = tail_mid.addOrReplaceChild("tail_spike_2_r1", CubeListBuilder.create().texOffs(80, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.5F, 4.0F, -0.7854F, 0.0F, 0.0F));

		PartDefinition tail_spike_1_r1 = tail_mid.addOrReplaceChild("tail_spike_1_r1", CubeListBuilder.create().texOffs(76, 58).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.5F, 1.5F, -0.7854F, 0.0F, 0.0F));

		PartDefinition tail_tip = tail_mid.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(0, 45).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.3491F, 0.0F, 0.0F));

		PartDefinition tail_blade_under_r1 = tail_tip.addOrReplaceChild("tail_blade_under_r1", CubeListBuilder.create().texOffs(28, 52).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 2.0F, -0.3491F, 0.0F, 0.0F));

		PartDefinition tail_blade_r1 = tail_tip.addOrReplaceChild("tail_blade_r1", CubeListBuilder.create().texOffs(110, 45).addBox(-0.5F, -3.0F, -1.5F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.5F, 2.0F, 0.3491F, 0.0F, 0.0F));

		PartDefinition crystals_3 = body.addOrReplaceChild("crystals_3", CubeListBuilder.create(), PartPose.offset(0.0F, -8.0F, -8.0F));

		PartDefinition crystal_4_r1 = crystals_3.addOrReplaceChild("crystal_4_r1", CubeListBuilder.create().texOffs(242, 52).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 21.5F, -0.6981F, 0.0F, 0.0F));

		PartDefinition crystal_3_r1 = crystals_3.addOrReplaceChild("crystal_3_r1", CubeListBuilder.create().texOffs(238, 52).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 0.0F, -2.5F, -0.5236F, 0.0F, 0.3491F));

		PartDefinition crystal_2_r1 = crystals_3.addOrReplaceChild("crystal_2_r1", CubeListBuilder.create().texOffs(96, 52).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 0.0F, 3.0F, -0.6981F, 0.0F, -0.2618F));

		PartDefinition crystal_1_r1 = crystals_3.addOrReplaceChild("crystal_1_r1", CubeListBuilder.create().texOffs(168, 45).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.6109F, 0.0F, 0.1745F));

		PartDefinition spurs_4 = body.addOrReplaceChild("spurs_4", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition crown_5 = body.addOrReplaceChild("crown_5", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition hump_crystal_r1 = crown_5.addOrReplaceChild("hump_crystal_r1", CubeListBuilder.create().texOffs(194, 22).addBox(-1.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, -6.0F, -0.5236F, 0.0F, 0.0F));

		PartDefinition shoulder_crystal_right_r1 = crown_5.addOrReplaceChild("shoulder_crystal_right_r1", CubeListBuilder.create().texOffs(74, 36).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.5F, -4.0F, -8.0F, -0.4363F, 0.0F, 0.6109F));

		PartDefinition shoulder_crystal_left_r1 = crown_5.addOrReplaceChild("shoulder_crystal_left_r1", CubeListBuilder.create().texOffs(66, 36).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.5F, -4.0F, -8.0F, -0.4363F, 0.0F, -0.6109F));

		return LayerDefinition.create(meshdefinition, 256, 64);
	}

	@Override
	public void setupAnim(ThunderhornWolfRenderState state) {
		super.setupAnim(state);
		showRank(state.rank);
		this.neck.yRot += state.yRot * Mth.DEG_TO_RAD * 0.5F;
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.5F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD;
		// The gallop replaces the walk rather than adding to it: both drive the same legs.
		if (!state.run.isStarted()) this.animateWalk(ThunderhornWolfAnimations.walk, state.walkAnimationPos, state.walkAnimationSpeed, 2.0F * state.pace, 2.5F);
		// The age sets the pace of the body - the idle and the gaits - and nothing it does.
		this.animate(state.idle, ThunderhornWolfAnimations.idle, state.ageInTicks, state.pace);
		this.animate(state.run, ThunderhornWolfAnimations.run, state.ageInTicks, state.pace);
		this.animate(state.bite, ThunderhornWolfAnimations.bite, state.ageInTicks);
		this.animate(state.spitBolt, ThunderhornWolfAnimations.spit_bolt, state.ageInTicks);
		this.animate(state.callStrike, ThunderhornWolfAnimations.call_strike, state.ageInTicks);
		this.animate(state.dashWindup, ThunderhornWolfAnimations.dash_windup, state.ageInTicks);
		this.animate(state.dash, ThunderhornWolfAnimations.dash, state.ageInTicks);
		this.animate(state.dodgeLeft, ThunderhornWolfAnimations.dodge_left, state.ageInTicks);
		this.animate(state.dodgeRight, ThunderhornWolfAnimations.dodge_right, state.ageInTicks);
		this.animate(state.overcharge, ThunderhornWolfAnimations.overcharge, state.ageInTicks);
		this.animate(state.hurt, ThunderhornWolfAnimations.hurt, state.ageInTicks);
		this.animate(state.death, ThunderhornWolfAnimations.death, state.ageInTicks);
		carriage(state.age);
	}

	/**
	 * How an age carries itself, over whatever the animations did: a Yearling with its head and tail
	 * up, a Grizzled with its head low and its tail hanging. A positive x turn lowers a part that
	 * points forward and raises one that points back.
	 */
	private void carriage(int age) {
		if (age == 0) {
			this.neck.xRot -= 0.12F;
			this.tail.xRot += 0.25F;
		} else if (age == 2) {
			this.neck.xRot += 0.15F;
			this.tail.xRot -= 0.15F;
		}
	}

	/** Rank 1-5: one horn set, then the cumulative ornaments. */
	private void showRank(int rank) {
		ModelPart[] horns = {horns_1, horns_2, horns_3, horns_4, horns_5};
		for (int i = 0; i < horns.length; i++) {
			horns[i].visible = rank == i + 1;
		}
		this.crystals_3.visible = rank >= 3;
		this.spurs_4.visible = rank >= 4;
		this.crown_5.visible = rank >= 5;
		setVisible(this.leg_front_left, "elbow_spur_left_r1", rank >= 4);
		setVisible(this.leg_front_right, "elbow_spur_right_r1", rank >= 4);
		setVisible(this.leg_hind_left, "thigh_spur_left_r1", rank >= 4);
		setVisible(this.leg_hind_right, "thigh_spur_right_r1", rank >= 4);
		setVisible(this.tail_mid, "tail_spike_1_r1", rank >= 4);
		setVisible(this.tail_mid, "tail_spike_2_r1", rank >= 4);
		setVisible(this.jaw, "tusk_left_r1", rank >= 5);
		setVisible(this.jaw, "tusk_right_r1", rank >= 5);
	}

	private static void setVisible(ModelPart parent, String child, boolean visible) {
		if (parent.hasChild(child)) {
			parent.getChild(child).visible = visible;
		}
	}
}
