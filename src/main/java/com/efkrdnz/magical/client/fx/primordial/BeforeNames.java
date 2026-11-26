package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.primordial.PrimordialCasts;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.shape.BeforeShape;
import com.efkrdnz.magical.magic.visual.name.SkillNameStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/**
 * Names under Before's dome, on this client: a name tag over a body the dome holds is drawn with a
 * changing share of its letters scrambled, and while the watcher themselves is unnamed every skill
 * name a screen draws wears the corrupted style ({@link #UNNAMED}, read by {@code SkillNameText}).
 * The caster keeps their own names.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class BeforeNames {
    /** Ash white, with grey glitches: what a skill's name looks like once nothing is named. */
    public static final SkillNameStyle UNNAMED = SkillNameStyle.corrupted(0xE0DFDB, 0x8A8780, 6, 0.33F);
    private static final int ASH = 0xE0DFDB;
    /** Ticks a scrambled letter holds before the scramble moves on. */
    private static final int BEAT = 4;
    private static final float SCRAMBLED = 0.4F;

    private BeforeNames() {}

    /** Whether the watcher is under a dome that holds, and not its caster. */
    public static boolean unnamedHere() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && PrimordialCasts.any() && held(minecraft.player);
    }

    /** Whether {@code body} is under a Before dome that holds and is not that dome's caster. */
    private static boolean held(Entity body) {
        for (PrimordialEntity cast : PrimordialCasts.live()) {
            if (cast.kind() != PrimordialRules.Kind.BEFORE || body.level() != cast.level() || cast.exempts(body.getId())) {
                continue;
            }
            BeforeShape shape = cast.before();
            Vec3 at = body.position().subtract(cast.position());
            if (shape.holds(cast.age()) && shape.inside(at.x, at.y, at.z)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void nameTag(RenderNameTagEvent.CanRender event) {
        Component content = event.getContent();
        if (content == null || !PrimordialCasts.any() || !held(event.getEntity())) {
            return;
        }
        event.setContent(scramble(content.getString(), event.getEntity().getId()));
    }

    /** The name with a changing share of its letters scrambled, the rest drawn in ash. */
    private static Component scramble(String name, int salt) {
        Minecraft minecraft = Minecraft.getInstance();
        long beat = minecraft.level == null ? 0L : minecraft.level.getGameTime() / BEAT;
        MutableComponent out = Component.empty();
        int[] letters = name.codePoints().toArray();
        for (int i = 0; i < letters.length; i++) {
            MutableComponent letter = Component.literal(Character.toString(letters[i])).withColor(ASH);
            if (letters[i] != ' ' && hash(i, beat, salt) < SCRAMBLED) {
                letter = letter.withStyle(ChatFormatting.OBFUSCATED);
            }
            out.append(letter);
        }
        return out;
    }

    private static float hash(int i, long beat, int salt) {
        long h = i * 0x9E3779B97F4A7C15L ^ beat * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }
}
