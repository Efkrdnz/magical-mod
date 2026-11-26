package com.efkrdnz.magical.magic.primordial;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SkillPerk;
import com.efkrdnz.magical.magic.SkillPerks;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /magical-debug scenario primordial <skill> [perk] [distance]}: the real cast, aimed at the
 * player who asked, as though somebody else had cast it on them. Nothing is spent, nothing cools, and
 * the caller is neither exempt, rooted nor held, so they take the whole law and see the whole of the
 * screen it puts on a victim. The aim lands {@code distance} blocks ahead of them on the ground (0 is
 * where they stand), and the cast carries their own tuning for the skill if they own it.
 */
public final class PrimordialScenario {
    public static final double DEFAULT_DISTANCE = 24.0D;

    private PrimordialScenario() {}

    /** The skill names the command offers. */
    public static List<String> skills() {
        return MagicContent.primordialSkills().stream().map(skill -> skill.id().getPath()).toList();
    }

    /** The perk names the command offers for {@code skill}, without its prefix. */
    public static List<String> perks(String skill) {
        return SkillPerks.forSkill(ResourceLocation.fromNamespaceAndPath("magical", skill)).stream()
                .map(perk -> SkillPerks.variant(perk.id())).toList();
    }

    public static int run(ServerPlayer player, String skillName, String perkName, double distance) {
        PrimordialRules.Kind kind;
        try {
            kind = PrimordialRules.Kind.valueOf(skillName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            player.displayClientMessage(Component.literal("No Primordial called " + skillName + "."), false);
            return 0;
        }
        MagicSkillDefinition skill = MagicContent.primordialSkills().get(kind.ordinal());
        ResourceLocation perk = SkillPerks.NONE;
        if (perkName != null && !perkName.isEmpty() && !perkName.equals("none")) {
            perk = ResourceLocation.fromNamespaceAndPath("magical", skill.id().getPath() + "_" + perkName);
            SkillPerk known = SkillPerks.get(perk);
            if (known == null || !known.skill().equals(skill.id())) {
                player.displayClientMessage(Component.literal(skill.id().getPath() + " has no perk called " + perkName + "."), false);
                return 0;
            }
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        MagicSkillResolvedStats stats = skill.resolve(state.tuningFor(skill.id()));
        PrimordialEntity cast = PrimordialEntity.create(player, skill, kind, stats, aim(player, distance), perk, true);
        if (cast == null) {
            // ApexService said why (one at a time, not here, dimension full); /magical apex clear ends the last.
            return 0;
        }
        player.serverLevel().addFreshEntity(cast);
        player.displayClientMessage(Component.literal("Scenario: " + skill.id().getPath()
                + (perk.equals(SkillPerks.NONE) ? "" : " (" + perkName + ")") + ", aimed at you."), false);
        return 1;
    }

    /** The ground {@code distance} blocks ahead of the player along the way they face. */
    private static Vec3 aim(ServerPlayer player, double distance) {
        double yaw = Math.toRadians(player.getYRot());
        double x = player.getX() - Math.sin(yaw) * distance;
        double z = player.getZ() + Math.cos(yaw) * distance;
        int y = distance <= 0.5D ? player.getBlockY()
                : player.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        return new Vec3(x, y, z);
    }
}
