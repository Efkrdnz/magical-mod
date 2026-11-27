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
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.bear.PlateArmour;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Ironclad Bear, a floor beast. Made in Blockbench 5.2.2 (Modded Entity, Box UV, 256x128 texture)
 * and ported to Minecraft 1.21.4 Mojang mappings: an {@link EntityModel} over a render state.
 *
 * <p>Ranks 1-5 share this one model. Every armour group whose name ends in a rank number
 * ({@code plate_back_1}, {@code pauldron_left_2}, {@code plate_head_3}, {@code spikes_4},
 * {@code greave_front_left_5}, ...) shows from that rank up; {@link #showRank} does the toggling.
 * Each plate is its own bone, so the game can hide one that has been knocked off or thrown.
 * Size per rank comes from the {@code scale} attribute, not from the model.
 */
public class IroncladBearModel extends EntityModel<IroncladBearRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION =
			new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("magical", "ironclad_bear"), "main");
	private final ModelPart rootPart;
	private final ModelPart body;
	private final ModelPart tail;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart plate_head_3;
	private final ModelPart plate_helm;
	private final ModelPart plate_nasal;
	private final ModelPart plate_cheek_left;
	private final ModelPart plate_cheek_right;
	private final ModelPart leg_front_left;
	private final ModelPart leg_front_left_lower;
	private final ModelPart paw_front_left;
	private final ModelPart greave_front_left_5;
	private final ModelPart pauldron_left_2;
	private final ModelPart leg_hind_left;
	private final ModelPart leg_hind_left_lower;
	private final ModelPart paw_hind_left;
	private final ModelPart greave_hind_left_5;
	private final ModelPart hip_plate_left_2;
	private final ModelPart leg_front_right;
	private final ModelPart leg_front_right_lower;
	private final ModelPart paw_front_right;
	private final ModelPart greave_front_right_5;
	private final ModelPart pauldron_right_2;
	private final ModelPart leg_hind_right;
	private final ModelPart leg_hind_right_lower;
	private final ModelPart paw_hind_right;
	private final ModelPart greave_hind_right_5;
	private final ModelPart hip_plate_right_2;
	private final ModelPart plate_back_1;
	private final ModelPart plate_back_a;
	private final ModelPart plate_back_b;
	private final ModelPart plate_back_c;
	private final ModelPart plate_back_d;
	private final ModelPart plates_flank_2;
	private final ModelPart plate_rib_left;
	private final ModelPart plate_rib_right;
	private final ModelPart spikes_4;
	private final ModelPart spike_a;
	private final ModelPart spike_b;
	private final ModelPart spike_c;
	private final ModelPart spike_d;
	private final ModelPart spike_e;
	private final ModelPart spike_shoulder_left;
	private final ModelPart spike_shoulder_right;
	private final ModelPart crown_5;
	private final ModelPart plate_chest;
	private final ModelPart plate_belly;
	private final ModelPart crown_shard_c;
	private final ModelPart crown_shard_left;
	private final ModelPart crown_shard_right;
	/** The plate parts of each zone of PlateArmour: hidden while that plate is off, glowing by its cracks. */
	private final Map<PlateArmour.Zone, List<ModelPart>> zones = new EnumMap<>(PlateArmour.Zone.class);
	private final List<ModelPart> allPlates = new ArrayList<>();
	private final List<ModelPart> fins = new ArrayList<>();

	public IroncladBearModel(ModelPart root) {
		super(root);
		this.rootPart = root.getChild("root");
		this.body = this.rootPart.getChild("body");
		this.tail = this.body.getChild("tail");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.plate_head_3 = this.head.getChild("plate_head_3");
		this.plate_helm = this.plate_head_3.getChild("plate_helm");
		this.plate_nasal = this.plate_head_3.getChild("plate_nasal");
		this.plate_cheek_left = this.plate_head_3.getChild("plate_cheek_left");
		this.plate_cheek_right = this.plate_head_3.getChild("plate_cheek_right");
		this.leg_front_left = this.body.getChild("leg_front_left");
		this.leg_front_left_lower = this.leg_front_left.getChild("leg_front_left_lower");
		this.paw_front_left = this.leg_front_left_lower.getChild("paw_front_left");
		this.greave_front_left_5 = this.leg_front_left_lower.getChild("greave_front_left_5");
		this.pauldron_left_2 = this.leg_front_left.getChild("pauldron_left_2");
		this.leg_hind_left = this.body.getChild("leg_hind_left");
		this.leg_hind_left_lower = this.leg_hind_left.getChild("leg_hind_left_lower");
		this.paw_hind_left = this.leg_hind_left_lower.getChild("paw_hind_left");
		this.greave_hind_left_5 = this.leg_hind_left_lower.getChild("greave_hind_left_5");
		this.hip_plate_left_2 = this.leg_hind_left.getChild("hip_plate_left_2");
		this.leg_front_right = this.body.getChild("leg_front_right");
		this.leg_front_right_lower = this.leg_front_right.getChild("leg_front_right_lower");
		this.paw_front_right = this.leg_front_right_lower.getChild("paw_front_right");
		this.greave_front_right_5 = this.leg_front_right_lower.getChild("greave_front_right_5");
		this.pauldron_right_2 = this.leg_front_right.getChild("pauldron_right_2");
		this.leg_hind_right = this.body.getChild("leg_hind_right");
		this.leg_hind_right_lower = this.leg_hind_right.getChild("leg_hind_right_lower");
		this.paw_hind_right = this.leg_hind_right_lower.getChild("paw_hind_right");
		this.greave_hind_right_5 = this.leg_hind_right_lower.getChild("greave_hind_right_5");
		this.hip_plate_right_2 = this.leg_hind_right.getChild("hip_plate_right_2");
		this.plate_back_1 = this.body.getChild("plate_back_1");
		this.plate_back_a = this.plate_back_1.getChild("plate_back_a");
		this.plate_back_b = this.plate_back_1.getChild("plate_back_b");
		this.plate_back_c = this.plate_back_1.getChild("plate_back_c");
		this.plate_back_d = this.plate_back_1.getChild("plate_back_d");
		this.plates_flank_2 = this.body.getChild("plates_flank_2");
		this.plate_rib_left = this.plates_flank_2.getChild("plate_rib_left");
		this.plate_rib_right = this.plates_flank_2.getChild("plate_rib_right");
		this.spikes_4 = this.body.getChild("spikes_4");
		this.spike_a = this.spikes_4.getChild("spike_a");
		this.spike_b = this.spikes_4.getChild("spike_b");
		this.spike_c = this.spikes_4.getChild("spike_c");
		this.spike_d = this.spikes_4.getChild("spike_d");
		this.spike_e = this.spikes_4.getChild("spike_e");
		this.spike_shoulder_left = this.spikes_4.getChild("spike_shoulder_left");
		this.spike_shoulder_right = this.spikes_4.getChild("spike_shoulder_right");
		this.crown_5 = this.body.getChild("crown_5");
		this.plate_chest = this.crown_5.getChild("plate_chest");
		this.plate_belly = this.crown_5.getChild("plate_belly");
		this.crown_shard_c = this.crown_5.getChild("crown_shard_c");
		this.crown_shard_left = this.crown_5.getChild("crown_shard_left");
		this.crown_shard_right = this.crown_5.getChild("crown_shard_right");
		zones.put(PlateArmour.Zone.BACK, List.of(plate_back_a, plate_back_b, plate_back_c, plate_back_d));
		// The export turned Blockbench's +X (the bear's left there) into the model's -X, which vanilla draws
		// on the creature's right, and kept the names: a part named "_left" is on the bear's right.
		zones.put(PlateArmour.Zone.LEFT, List.of(plate_rib_right, pauldron_right_2, hip_plate_right_2, greave_front_right_5, greave_hind_right_5));
		zones.put(PlateArmour.Zone.RIGHT, List.of(plate_rib_left, pauldron_left_2, hip_plate_left_2, greave_front_left_5, greave_hind_left_5));
		zones.put(PlateArmour.Zone.HEAD, List.of(plate_helm, plate_nasal, plate_cheek_left, plate_cheek_right));
		zones.put(PlateArmour.Zone.BELLY, List.of(plate_chest, plate_belly));
		zones.values().forEach(allPlates::addAll);
		fins.addAll(List.of(spike_a, spike_b, spike_c, spike_d, spike_e, spike_shoulder_left, spike_shoulder_right,
				crown_shard_c, crown_shard_left, crown_shard_right));
	}

	/** A plate that leaves the body, by name (IronPlateEntity.PLATES), to be drawn on its own. */
	public ModelPart plate(String name) {
		return switch (name) {
			case "plate_back_a" -> plate_back_a;
			case "plate_back_b" -> plate_back_b;
			case "plate_back_c" -> plate_back_c;
			case "plate_back_d" -> plate_back_d;
			case "plate_rib_left" -> plate_rib_left;
			default -> plate_rib_right;
		};
	}

	/** Every part's own cubes off but these (their children still draw): one zone's glow, say. */
	public void drawOnly(List<ModelPart> parts) {
		for (ModelPart part : allParts()) {
			part.skipDraw = true;
		}
		for (ModelPart part : parts) {
			part.skipDraw = false;
		}
	}

	/** Every part but the plates: the eyes, the mouth and the fins' edges. */
	public void drawAllButPlates() {
		for (ModelPart part : allParts()) {
			part.skipDraw = false;
		}
		for (ModelPart part : allPlates) {
			part.skipDraw = true;
		}
	}

	public void drawAll() {
		for (ModelPart part : allParts()) {
			part.skipDraw = false;
		}
	}

	public List<ModelPart> zone(PlateArmour.Zone zone) {
		return zones.get(zone);
	}

	public List<ModelPart> fins() {
		return fins;
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -10.0F, -24.0F, 16.0F, 14.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(168, 49).addBox(-7.0F, -14.0F, -22.5F, 14.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 0).addBox(-7.5F, -10.0F, -14.0F, 15.0F, 15.0F, 10.5F, new CubeDeformation(0.0F))
		.texOffs(108, 0).addBox(-7.0F, -9.5F, -4.0F, 14.0F, 13.5F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(214, 49).addBox(-8.5F, -9.0F, -25.0F, 17.0F, 11.0F, 2.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -16.0F, 10.0F));

		PartDefinition withers_r1 = body.addOrReplaceChild("withers_r1", CubeListBuilder.create().texOffs(134, 89).addBox(-7.0F, -3.5F, 0.0F, 14.0F, 3.5F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.5F, -15.0F, -0.3491F, 0.0F, 0.0F));

		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(18, 117).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 6.0F, -0.6109F, 0.0F, 0.0F));

		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(64, 26).addBox(-5.5F, -3.5F, -7.0F, 11.0F, 11.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, -23.0F, 0.1396F, 0.0F, 0.0F));

		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(146, 26).addBox(-5.0F, -3.5F, -9.0F, 10.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(70, 117).addBox(-5.5F, -3.5F, -10.0F, 11.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(230, 89).addBox(-3.0F, 0.0F, -15.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 123).addBox(-1.3F, -0.1F, -15.8F, 2.6F, 1.6F, 1.2F, new CubeDeformation(0.0F))
		.texOffs(98, 117).addBox(-2.5F, 3.5F, -10.5F, 5.0F, 2.5F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(56, 123).addBox(-2.6F, 3.9F, -14.8F, 1.0F, 2.2F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(60, 123).addBox(1.6F, 3.9F, -14.8F, 1.0F, 2.2F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(124, 123).addBox(-2.6F, 4.0F, -13.2F, 0.8F, 1.0F, 0.8F, new CubeDeformation(0.0F))
		.texOffs(128, 123).addBox(1.8F, 4.0F, -13.2F, 0.8F, 1.0F, 0.8F, new CubeDeformation(0.0F))
		.texOffs(110, 123).addBox(-1.2F, 4.0F, -14.9F, 2.4F, 0.7F, 0.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.5F, -6.0F, 0.0873F, 0.0F, 0.0F));

		PartDefinition ear_right_r1 = head.addOrReplaceChild("ear_right_r1", CubeListBuilder.create().texOffs(122, 117).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 3.0F, 1.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -3.0F, -4.5F, 0.1745F, 0.0F, 0.3142F));

		PartDefinition ear_left_r1 = head.addOrReplaceChild("ear_left_r1", CubeListBuilder.create().texOffs(112, 117).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 3.0F, 1.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -3.0F, -4.5F, 0.1745F, 0.0F, -0.3142F));

		PartDefinition bridge_r1 = head.addOrReplaceChild("bridge_r1", CubeListBuilder.create().texOffs(224, 109).addBox(-2.5F, -1.0F, -5.0F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, -9.0F, 0.1396F, 0.0F, 0.0F));

		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 99).addBox(-2.5F, 0.0F, -6.0F, 5.0F, 2.5F, 6.5F, new CubeDeformation(0.0F))
		.texOffs(0, 117).addBox(-1.7F, 0.2F, -4.5F, 3.4F, 0.6F, 4.5F, new CubeDeformation(0.0F))
		.texOffs(94, 123).addBox(-2.2F, -1.5F, -5.8F, 0.9F, 1.7F, 0.9F, new CubeDeformation(0.0F))
		.texOffs(98, 123).addBox(1.3F, -1.5F, -5.8F, 0.9F, 1.7F, 0.9F, new CubeDeformation(0.0F))
		.texOffs(118, 123).addBox(-1.0F, -0.6F, -5.9F, 2.0F, 0.6F, 0.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.5F, -8.5F, 0.2443F, 0.0F, 0.0F));

		PartDefinition plate_head_3 = head.addOrReplaceChild("plate_head_3", CubeListBuilder.create(), PartPose.offset(0.0F, -2.5F, -5.0F));

		PartDefinition plate_helm = plate_head_3.addOrReplaceChild("plate_helm", CubeListBuilder.create().texOffs(118, 99).addBox(-5.3F, -0.5F, -4.4F, 10.6F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(68, 123).addBox(-5.6F, 0.1F, -4.7F, 11.2F, 1.2F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(218, 99).addBox(-0.5F, -1.1F, -3.6F, 1.0F, 0.6F, 6.4F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.5F, -1.0F));

		PartDefinition plate_nasal = plate_head_3.addOrReplaceChild("plate_nasal", CubeListBuilder.create().texOffs(116, 109).addBox(-2.0F, -0.6F, -2.6F, 4.0F, 0.8F, 5.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.2F, -7.0F, 0.1396F, 0.0F, 0.0F));

		PartDefinition plate_cheek_left = plate_head_3.addOrReplaceChild("plate_cheek_left", CubeListBuilder.create().texOffs(142, 78).addBox(-0.4F, -2.4F, -2.6F, 0.8F, 4.8F, 5.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.4F, 5.0F, -1.0F, 0.0F, 0.0F, 0.0698F));

		PartDefinition plate_cheek_right = plate_head_3.addOrReplaceChild("plate_cheek_right", CubeListBuilder.create().texOffs(156, 78).addBox(-0.4F, -2.4F, -2.6F, 0.8F, 4.8F, 5.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.4F, 5.0F, -1.0F, 0.0F, 0.0F, -0.0698F));

		PartDefinition leg_front_left = body.addOrReplaceChild("leg_front_left", CubeListBuilder.create().texOffs(0, 26).addBox(-3.75F, -2.0F, -4.0F, 7.5F, 15.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(-6.25F, -5.0F, -18.5F));

		PartDefinition leg_front_left_lower = leg_front_left.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create().texOffs(72, 49).addBox(-3.25F, -0.5F, -3.0F, 6.5F, 8.0F, 6.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 12.0F, 0.0F));

		PartDefinition paw_front_left = leg_front_left_lower.addOrReplaceChild("paw_front_left", CubeListBuilder.create().texOffs(112, 65).addBox(-3.75F, -0.5F, -5.5F, 7.5F, 2.5F, 8.5F, new CubeDeformation(0.0F))
		.texOffs(132, 117).addBox(2.25F, 0.5F, -8.2F, 1.0F, 1.5F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(30, 117).addBox(0.35F, 0.5F, -8.8F, 1.0F, 1.5F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(40, 117).addBox(-1.55F, 0.5F, -8.8F, 1.0F, 1.5F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(140, 117).addBox(-3.45F, 0.5F, -8.2F, 1.0F, 1.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));

		PartDefinition greave_front_left_5 = leg_front_left_lower.addOrReplaceChild("greave_front_left_5", CubeListBuilder.create().texOffs(234, 99).addBox(-2.75F, -3.2F, -0.4F, 5.5F, 6.8F, 0.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.0F, -3.4F, 0.0698F, 0.0F, 0.0F));

		PartDefinition pauldron_left_2 = leg_front_left.addOrReplaceChild("pauldron_left_2", CubeListBuilder.create().texOffs(184, 26).addBox(-0.5F, -3.5F, -4.4F, 1.0F, 9.0F, 8.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.25F, 2.0F, 0.0F, 0.0F, 0.0F, 0.1047F));

		PartDefinition pauldron_left_2_b_r1 = pauldron_left_2.addOrReplaceChild("pauldron_left_2_b_r1", CubeListBuilder.create().texOffs(174, 89).addBox(-0.2F, -0.5F, -4.4F, 4.6F, 1.0F, 8.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -3.9F, 0.0F, 0.0F, 0.0F, -0.2793F));

		PartDefinition leg_hind_left = body.addOrReplaceChild("leg_hind_left", CubeListBuilder.create().texOffs(156, 0).addBox(-4.0F, -1.0F, -4.5F, 7.5F, 13.0F, 9.5F, new CubeDeformation(0.0F)), PartPose.offset(-6.0F, -5.0F, 1.0F));

		PartDefinition leg_hind_left_lower = leg_hind_left.addOrReplaceChild("leg_hind_left_lower", CubeListBuilder.create().texOffs(224, 26).addBox(-3.5F, -0.5F, -3.0F, 6.5F, 9.0F, 6.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 11.0F, 0.0F));

		PartDefinition paw_hind_left = leg_hind_left_lower.addOrReplaceChild("paw_hind_left", CubeListBuilder.create().texOffs(146, 65).addBox(-4.0F, -0.5F, -5.5F, 7.5F, 2.5F, 8.5F, new CubeDeformation(0.0F))
		.texOffs(148, 117).addBox(2.0F, 0.8F, -7.8F, 1.0F, 1.2F, 2.3F, new CubeDeformation(0.0F))
		.texOffs(156, 117).addBox(0.1F, 0.8F, -7.8F, 1.0F, 1.2F, 2.3F, new CubeDeformation(0.0F))
		.texOffs(164, 117).addBox(-1.8F, 0.8F, -7.8F, 1.0F, 1.2F, 2.3F, new CubeDeformation(0.0F))
		.texOffs(172, 117).addBox(-3.7F, 0.8F, -7.8F, 1.0F, 1.2F, 2.3F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

		PartDefinition greave_hind_left_5 = leg_hind_left_lower.addOrReplaceChild("greave_hind_left_5", CubeListBuilder.create().texOffs(14, 109).addBox(-2.6F, -3.2F, -0.2F, 5.2F, 6.6F, 0.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 3.7F, -0.0698F, 0.0F, 0.0F));

		PartDefinition hip_plate_left_2 = leg_hind_left.addOrReplaceChild("hip_plate_left_2", CubeListBuilder.create().texOffs(102, 26).addBox(-0.5F, -2.9F, -5.0F, 1.0F, 8.4F, 9.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, 3.0F, 0.2F, 0.0F, 0.0F, 0.0873F));

		PartDefinition hip_plate_left_2_b_r1 = hip_plate_left_2.addOrReplaceChild("hip_plate_left_2_b_r1", CubeListBuilder.create().texOffs(50, 78).addBox(-0.2F, -0.5F, -5.0F, 4.4F, 1.0F, 9.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -3.1F, 0.0F, 0.0F, 0.0F, -0.2443F));

		PartDefinition leg_front_right = body.addOrReplaceChild("leg_front_right", CubeListBuilder.create().texOffs(32, 26).addBox(-3.75F, -2.0F, -4.0F, 7.5F, 15.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(6.25F, -5.0F, -18.5F));

		PartDefinition leg_front_right_lower = leg_front_right.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create().texOffs(100, 49).addBox(-3.25F, -0.5F, -3.0F, 6.5F, 8.0F, 6.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 12.0F, 0.0F));

		PartDefinition paw_front_right = leg_front_right_lower.addOrReplaceChild("paw_front_right", CubeListBuilder.create().texOffs(180, 65).addBox(-3.75F, -0.5F, -5.5F, 7.5F, 2.5F, 8.5F, new CubeDeformation(0.0F))
		.texOffs(180, 117).addBox(-3.25F, 0.5F, -8.2F, 1.0F, 1.5F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(50, 117).addBox(-1.35F, 0.5F, -8.8F, 1.0F, 1.5F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(60, 117).addBox(0.55F, 0.5F, -8.8F, 1.0F, 1.5F, 3.6F, new CubeDeformation(0.0F))
		.texOffs(188, 117).addBox(2.45F, 0.5F, -8.2F, 1.0F, 1.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));

		PartDefinition greave_front_right_5 = leg_front_right_lower.addOrReplaceChild("greave_front_right_5", CubeListBuilder.create().texOffs(0, 109).addBox(-2.75F, -3.2F, -0.4F, 5.5F, 6.8F, 0.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.0F, -3.4F, 0.0698F, 0.0F, 0.0F));

		PartDefinition pauldron_right_2 = leg_front_right.addOrReplaceChild("pauldron_right_2", CubeListBuilder.create().texOffs(204, 26).addBox(-0.5F, -3.5F, -4.4F, 1.0F, 9.0F, 8.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.25F, 2.0F, 0.0F, 0.0F, 0.0F, -0.1047F));

		PartDefinition pauldron_right_2_b_r1 = pauldron_right_2.addOrReplaceChild("pauldron_right_2_b_r1", CubeListBuilder.create().texOffs(202, 89).addBox(-4.4F, -0.5F, -4.4F, 4.6F, 1.0F, 8.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -3.9F, 0.0F, 0.0F, 0.0F, 0.2793F));

		PartDefinition leg_hind_right = body.addOrReplaceChild("leg_hind_right", CubeListBuilder.create().texOffs(192, 0).addBox(-3.5F, -1.0F, -4.5F, 7.5F, 13.0F, 9.5F, new CubeDeformation(0.0F)), PartPose.offset(6.0F, -5.0F, 1.0F));

		PartDefinition leg_hind_right_lower = leg_hind_right.addOrReplaceChild("leg_hind_right_lower", CubeListBuilder.create().texOffs(0, 49).addBox(-3.0F, -0.5F, -3.0F, 6.5F, 9.0F, 6.5F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 11.0F, 0.0F));

		PartDefinition paw_hind_right = leg_hind_right_lower.addOrReplaceChild("paw_hind_right", CubeListBuilder.create().texOffs(214, 65).addBox(-3.5F, -0.5F, -5.5F, 7.5F, 2.5F, 8.5F, new CubeDeformation(0.0F))
		.texOffs(196, 117).addBox(-3.0F, 0.8F, -7.8F, 1.0F, 1.2F, 2.3F, new CubeDeformation(0.0F))
		.texOffs(204, 117).addBox(-1.1F, 0.8F, -7.8F, 1.0F, 1.2F, 2.3F, new CubeDeformation(0.0F))
		.texOffs(212, 117).addBox(0.8F, 0.8F, -7.8F, 1.0F, 1.2F, 2.3F, new CubeDeformation(0.0F))
		.texOffs(220, 117).addBox(2.7F, 0.8F, -7.8F, 1.0F, 1.2F, 2.3F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

		PartDefinition greave_hind_right_5 = leg_hind_right_lower.addOrReplaceChild("greave_hind_right_5", CubeListBuilder.create().texOffs(28, 109).addBox(-2.6F, -3.2F, -0.2F, 5.2F, 6.6F, 0.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 3.7F, -0.0698F, 0.0F, 0.0F));

		PartDefinition hip_plate_right_2 = leg_hind_right.addOrReplaceChild("hip_plate_right_2", CubeListBuilder.create().texOffs(124, 26).addBox(-0.5F, -2.9F, -5.0F, 1.0F, 8.4F, 9.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, 3.0F, 0.2F, 0.0F, 0.0F, -0.0873F));

		PartDefinition hip_plate_right_2_b_r1 = hip_plate_right_2.addOrReplaceChild("hip_plate_right_2_b_r1", CubeListBuilder.create().texOffs(80, 78).addBox(-4.2F, -0.5F, -5.0F, 4.4F, 1.0F, 9.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -3.1F, 0.0F, 0.0F, 0.0F, 0.2443F));

		PartDefinition plate_back_1 = body.addOrReplaceChild("plate_back_1", CubeListBuilder.create(), PartPose.offset(0.0F, -12.0F, -10.0F));

		PartDefinition plate_back_a = plate_back_1.addOrReplaceChild("plate_back_a", CubeListBuilder.create().texOffs(170, 78).addBox(-7.6F, -0.5F, -4.25F, 15.2F, 1.0F, 8.5F, new CubeDeformation(0.0F))
		.texOffs(186, 99).addBox(-0.5F, -1.1F, -3.45F, 1.0F, 0.6F, 6.9F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -2.5F, -8.75F));

		PartDefinition plate_back_a_skirt_right_r1 = plate_back_a.addOrReplaceChild("plate_back_a_skirt_right_r1", CubeListBuilder.create().texOffs(58, 65).addBox(-0.5F, 0.0F, -3.95F, 1.0F, 4.6F, 7.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.2F, -0.1F, 0.0F, 0.0F, 0.0F, -0.192F));

		PartDefinition plate_back_a_skirt_left_r1 = plate_back_a.addOrReplaceChild("plate_back_a_skirt_left_r1", CubeListBuilder.create().texOffs(40, 65).addBox(-0.5F, 0.0F, -3.95F, 1.0F, 4.6F, 7.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.2F, -0.1F, 0.0F, 0.0F, 0.0F, 0.192F));

		PartDefinition plate_back_b = plate_back_1.addOrReplaceChild("plate_back_b", CubeListBuilder.create().texOffs(72, 99).addBox(-7.3F, -0.5F, -3.6F, 14.6F, 1.0F, 7.2F, new CubeDeformation(0.0F))
		.texOffs(136, 109).addBox(-0.5F, -1.1F, -2.8F, 1.0F, 0.6F, 5.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.1F, -2.2F, -0.3316F, 0.0F, 0.0F));

		PartDefinition plate_back_b_skirt_right_r1 = plate_back_b.addOrReplaceChild("plate_back_b_skirt_right_r1", CubeListBuilder.create().texOffs(126, 78).addBox(-0.5F, 0.0F, -3.3F, 1.0F, 3.4F, 6.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.9F, -0.1F, 0.0F, 0.0F, 0.0F, -0.192F));

		PartDefinition plate_back_b_skirt_left_r1 = plate_back_b.addOrReplaceChild("plate_back_b_skirt_left_r1", CubeListBuilder.create().texOffs(110, 78).addBox(-0.5F, 0.0F, -3.3F, 1.0F, 3.4F, 6.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.9F, -0.1F, 0.0F, 0.0F, 0.0F, 0.192F));

		PartDefinition plate_back_c = plate_back_1.addOrReplaceChild("plate_back_c", CubeListBuilder.create().texOffs(24, 99).addBox(-7.7F, -0.5F, -4.0F, 15.4F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(202, 99).addBox(-0.5F, -1.1F, -3.2F, 1.0F, 0.6F, 6.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.5F, 4.6F, -0.0524F, 0.0F, 0.0F));

		PartDefinition plate_back_c_skirt_right_r1 = plate_back_c.addOrReplaceChild("plate_back_c_skirt_right_r1", CubeListBuilder.create().texOffs(94, 65).addBox(-0.5F, 0.0F, -3.7F, 1.0F, 4.2F, 7.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.3F, -0.1F, 0.0F, 0.0F, 0.0F, -0.192F));

		PartDefinition plate_back_c_skirt_left_r1 = plate_back_c.addOrReplaceChild("plate_back_c_skirt_left_r1", CubeListBuilder.create().texOffs(76, 65).addBox(-0.5F, 0.0F, -3.7F, 1.0F, 4.2F, 7.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.3F, -0.1F, 0.0F, 0.0F, 0.0F, 0.192F));

		PartDefinition plate_back_d = plate_back_1.addOrReplaceChild("plate_back_d", CubeListBuilder.create().texOffs(0, 78).addBox(-7.3F, -0.5F, -4.5F, 14.6F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(156, 99).addBox(-0.5F, -1.1F, -3.7F, 1.0F, 0.6F, 7.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.1F, 12.1F, -0.1571F, 0.0F, 0.0F));

		PartDefinition plate_back_d_skirt_right_r1 = plate_back_d.addOrReplaceChild("plate_back_d_skirt_right_r1", CubeListBuilder.create().texOffs(20, 65).addBox(-0.5F, 0.0F, -4.2F, 1.0F, 4.0F, 8.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.9F, -0.1F, 0.0F, 0.0F, 0.0F, -0.192F));

		PartDefinition plate_back_d_skirt_left_r1 = plate_back_d.addOrReplaceChild("plate_back_d_skirt_left_r1", CubeListBuilder.create().texOffs(0, 65).addBox(-0.5F, 0.0F, -4.2F, 1.0F, 4.0F, 8.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.9F, -0.1F, 0.0F, 0.0F, 0.0F, 0.192F));

		PartDefinition plates_flank_2 = body.addOrReplaceChild("plates_flank_2", CubeListBuilder.create(), PartPose.offset(0.0F, -2.0F, -10.0F));

		PartDefinition plate_rib_left = plates_flank_2.addOrReplaceChild("plate_rib_left", CubeListBuilder.create(), PartPose.offset(-8.2F, -1.0F, 1.5F));

		PartDefinition plate_rib_left_b_r1 = plate_rib_left.addOrReplaceChild("plate_rib_left_b_r1", CubeListBuilder.create().texOffs(128, 49).addBox(-0.5F, 0.0F, -4.5F, 1.0F, 5.8F, 8.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.2F, -0.2F, 0.0F, 0.0F, 0.0F, 0.0873F));

		PartDefinition plate_rib_left_a_r1 = plate_rib_left.addOrReplaceChild("plate_rib_left_a_r1", CubeListBuilder.create().texOffs(28, 49).addBox(-0.5F, 0.0F, -4.9F, 1.0F, 6.0F, 9.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.6F, 0.0F, 0.0F, 0.0F, 0.1222F));

		PartDefinition plate_rib_right = plates_flank_2.addOrReplaceChild("plate_rib_right", CubeListBuilder.create(), PartPose.offset(8.2F, -1.0F, 1.5F));

		PartDefinition plate_rib_right_b_r1 = plate_rib_right.addOrReplaceChild("plate_rib_right_b_r1", CubeListBuilder.create().texOffs(148, 49).addBox(-0.5F, 0.0F, -4.5F, 1.0F, 5.8F, 8.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.2F, -0.2F, 0.0F, 0.0F, 0.0F, -0.0873F));

		PartDefinition plate_rib_right_a_r1 = plate_rib_right.addOrReplaceChild("plate_rib_right_a_r1", CubeListBuilder.create().texOffs(50, 49).addBox(-0.5F, 0.0F, -4.9F, 1.0F, 6.0F, 9.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.6F, 0.0F, 0.0F, 0.0F, -0.1222F));

		PartDefinition spikes_4 = body.addOrReplaceChild("spikes_4", CubeListBuilder.create(), PartPose.offset(0.0F, -12.0F, -10.0F));

		PartDefinition spike_a = spikes_4.addOrReplaceChild("spike_a", CubeListBuilder.create().texOffs(42, 109).addBox(-0.5F, -2.7F, -1.6F, 1.0F, 3.2F, 3.2F, new CubeDeformation(0.0F))
		.texOffs(236, 117).addBox(-0.4F, -4.725F, -0.2F, 0.8F, 2.025F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.4F, -11.5F, -0.4887F, 0.0F, 0.0F));

		PartDefinition spike_b = spikes_4.addOrReplaceChild("spike_b", CubeListBuilder.create().texOffs(52, 109).addBox(-0.5F, -3.3F, -1.6F, 1.0F, 3.8F, 3.2F, new CubeDeformation(0.0F))
		.texOffs(242, 117).addBox(-0.4F, -5.775F, -0.2F, 0.8F, 2.475F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.4F, -7.2F, -0.4189F, 0.0F, 0.0F));

		PartDefinition spike_c = spikes_4.addOrReplaceChild("spike_c", CubeListBuilder.create().texOffs(174, 109).addBox(-0.5F, -2.4F, -1.6F, 1.0F, 2.9F, 3.2F, new CubeDeformation(0.0F))
		.texOffs(26, 123).addBox(-0.4F, -4.2F, -0.2F, 0.8F, 1.8F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, -2.2F, -0.5236F, 0.0F, 0.0F));

		PartDefinition spike_d = spikes_4.addOrReplaceChild("spike_d", CubeListBuilder.create().texOffs(184, 109).addBox(-0.5F, -2.04F, -1.6F, 1.0F, 2.54F, 3.2F, new CubeDeformation(0.0F))
		.texOffs(32, 123).addBox(-0.4F, -3.57F, -0.2F, 0.8F, 1.53F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.6F, 4.4F, -0.4538F, 0.0F, 0.0F));

		PartDefinition spike_e = spikes_4.addOrReplaceChild("spike_e", CubeListBuilder.create().texOffs(194, 109).addBox(-0.5F, -1.8F, -1.6F, 1.0F, 2.3F, 3.2F, new CubeDeformation(0.0F))
		.texOffs(38, 123).addBox(-0.4F, -3.15F, -0.2F, 0.8F, 1.35F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.2F, 12.0F, -0.3491F, 0.0F, 0.0F));

		PartDefinition spike_shoulder_left = spikes_4.addOrReplaceChild("spike_shoulder_left", CubeListBuilder.create().texOffs(204, 109).addBox(-0.5F, -2.16F, -1.6F, 1.0F, 2.66F, 3.2F, new CubeDeformation(0.0F))
		.texOffs(44, 123).addBox(-0.4F, -3.78F, -0.2F, 0.8F, 1.62F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.6F, 3.6F, -10.0F, -0.2094F, 0.0F, -0.6981F));

		PartDefinition spike_shoulder_right = spikes_4.addOrReplaceChild("spike_shoulder_right", CubeListBuilder.create().texOffs(214, 109).addBox(-0.5F, -2.16F, -1.6F, 1.0F, 2.66F, 3.2F, new CubeDeformation(0.0F))
		.texOffs(50, 123).addBox(-0.4F, -3.78F, -0.2F, 0.8F, 1.62F, 1.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.6F, 3.6F, -10.0F, -0.2094F, 0.0F, 0.6981F));

		PartDefinition crown_5 = body.addOrReplaceChild("crown_5", CubeListBuilder.create(), PartPose.offset(0.0F, -2.0F, -10.0F));

		PartDefinition plate_chest = crown_5.addOrReplaceChild("plate_chest", CubeListBuilder.create(), PartPose.offset(0.0F, -1.0F, -15.4F));

		PartDefinition plate_chest_b_r1 = plate_chest.addOrReplaceChild("plate_chest_b_r1", CubeListBuilder.create().texOffs(90, 109).addBox(-6.0F, 0.0F, -0.5F, 12.0F, 5.8F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.4F, 0.2F, 0.0698F, 0.0F, 0.0F));

		PartDefinition plate_chest_a_r1 = plate_chest.addOrReplaceChild("plate_chest_a_r1", CubeListBuilder.create().texOffs(62, 109).addBox(-6.5F, 0.0F, -0.5F, 13.0F, 5.6F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.6F, 0.0F, 0.1047F, 0.0F, 0.0F));

		PartDefinition plate_belly = crown_5.addOrReplaceChild("plate_belly", CubeListBuilder.create().texOffs(46, 89).addBox(-6.5F, -0.7F, -12.5F, 13.0F, 1.0F, 8.4F, new CubeDeformation(0.0F))
		.texOffs(0, 89).addBox(-6.8F, -0.5F, -4.6F, 13.6F, 1.0F, 8.6F, new CubeDeformation(0.0F))
		.texOffs(90, 89).addBox(-6.3F, -0.9F, 3.6F, 12.6F, 1.0F, 8.4F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.5F, 0.0F));

		PartDefinition crown_shard_c = crown_5.addOrReplaceChild("crown_shard_c", CubeListBuilder.create().texOffs(174, 99).addBox(-1.2F, -4.675F, -1.2F, 2.4F, 5.175F, 2.4F, new CubeDeformation(0.0F))
		.texOffs(228, 117).addBox(-0.7F, -7.225F, -0.7F, 1.4F, 2.55F, 1.4F, new CubeDeformation(0.0F))
		.texOffs(64, 123).addBox(-0.35F, -9.35F, -0.35F, 0.7F, 2.125F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.2F, -9.4F, -0.2443F, 0.0F, 0.0F));

		PartDefinition crown_shard_left = crown_5.addOrReplaceChild("crown_shard_left", CubeListBuilder.create().texOffs(150, 109).addBox(-1.2F, -3.3F, -1.2F, 2.4F, 3.8F, 2.4F, new CubeDeformation(0.0F))
		.texOffs(10, 123).addBox(-0.7F, -5.1F, -0.7F, 1.4F, 1.8F, 1.4F, new CubeDeformation(0.0F))
		.texOffs(102, 123).addBox(-0.35F, -6.6F, -0.35F, 0.7F, 1.5F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.6F, -13.0F, -9.0F, -0.1396F, 0.0F, -0.4538F));

		PartDefinition crown_shard_right = crown_5.addOrReplaceChild("crown_shard_right", CubeListBuilder.create().texOffs(162, 109).addBox(-1.2F, -3.3F, -1.2F, 2.4F, 3.8F, 2.4F, new CubeDeformation(0.0F))
		.texOffs(18, 123).addBox(-0.7F, -5.1F, -0.7F, 1.4F, 1.8F, 1.4F, new CubeDeformation(0.0F))
		.texOffs(106, 123).addBox(-0.35F, -6.6F, -0.35F, 0.7F, 1.5F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.6F, -13.0F, -9.0F, -0.1396F, 0.0F, 0.4538F));

		return LayerDefinition.create(meshdefinition, 256, 128);
	}

	@Override
	public void setupAnim(IroncladBearRenderState state) {
		super.setupAnim(state);
		showRank(state.rank);
		showPlates(state.rank, state.plates);
		this.neck.yRot += state.yRot * Mth.DEG_TO_RAD * 0.5F;
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.5F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD;
		this.animateWalk(IroncladBearAnimations.walk, state.walkAnimationPos * state.pace, state.walkAnimationSpeed, 1.5F, 2.0F);
		this.animate(state.idle, IroncladBearAnimations.idle, state.ageInTicks, state.pace);
		// The run and the charge replace the walk rather than add to it.
		if (state.run.isStarted() || state.charge.isStarted()) {
			resetPose();
			showRank(state.rank);
			showPlates(state.rank, state.plates);
			this.neck.yRot += state.yRot * Mth.DEG_TO_RAD * 0.5F;
			this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.5F;
			this.head.xRot += state.xRot * Mth.DEG_TO_RAD;
		}
		this.animate(state.run, IroncladBearAnimations.run, state.ageInTicks, state.pace);
		this.animate(state.charge, IroncladBearAnimations.charge, state.ageInTicks);
		this.animate(state.swipeLeft, IroncladBearAnimations.swipe_left, state.ageInTicks);
		this.animate(state.swipeRight, IroncladBearAnimations.swipe_right, state.ageInTicks);
		this.animate(state.rearSlam, IroncladBearAnimations.rear_slam, state.ageInTicks);
		this.animate(state.rearSlamQuick, IroncladBearAnimations.rear_slam_quick, state.ageInTicks);
		this.animate(state.chargeWindup, IroncladBearAnimations.charge_windup, state.ageInTicks);
		this.animate(state.stagger, IroncladBearAnimations.stagger, state.ageInTicks);
		this.animate(state.brace, IroncladBearAnimations.brace, state.ageInTicks);
		this.animate(state.shakeOff, IroncladBearAnimations.shake_off, state.ageInTicks);
		this.animate(state.ironfall, IroncladBearAnimations.ironfall, state.ageInTicks);
		this.animate(state.hurt, IroncladBearAnimations.hurt, state.ageInTicks);
		this.animate(state.death, IroncladBearAnimations.death, state.ageInTicks);
	}

	/** A plate cracked off or thrown is not drawn (PlateArmour.shows); the rank's own gating comes first. */
	private void showPlates(int rank, int packed) {
		BeastRank beastRank = BeastRank.of(rank);
		for (PlateArmour.Zone zone : PlateArmour.Zone.values()) {
			// Not covered at this rank, the rank's group hides it already; covered, it shows unless off.
			boolean shows = !PlateArmour.covers(zone, beastRank) || PlateArmour.shows(packed, zone, beastRank);
			for (ModelPart part : zones.get(zone)) {
				part.visible = shows;
			}
		}
	}

	/** A part whose name ends in a rank number shows from that rank up; everything else always shows. */
	private void showRank(int rank) {
		this.plate_head_3.visible = rank >= 3;
		this.greave_front_left_5.visible = rank >= 5;
		this.pauldron_left_2.visible = rank >= 2;
		this.greave_hind_left_5.visible = rank >= 5;
		this.hip_plate_left_2.visible = rank >= 2;
		this.greave_front_right_5.visible = rank >= 5;
		this.pauldron_right_2.visible = rank >= 2;
		this.greave_hind_right_5.visible = rank >= 5;
		this.hip_plate_right_2.visible = rank >= 2;
		this.plate_back_1.visible = rank >= 1;
		this.plates_flank_2.visible = rank >= 2;
		this.spikes_4.visible = rank >= 4;
		this.crown_5.visible = rank >= 5;
	}
}
