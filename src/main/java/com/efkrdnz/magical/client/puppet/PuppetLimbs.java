package com.efkrdnz.magical.client.puppet;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.finish.PartNames;
import com.efkrdnz.magical.magic.kinesis.puppet.LimbSwing;
import com.efkrdnz.magical.magic.kinesis.puppet.Puppetry;
import com.efkrdnz.magical.mixin.ModelPartAccessor;
import com.efkrdnz.magical.network.PuppetWorkPayload;
import com.google.common.reflect.TypeToken;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * The limbs of a body on strings, drawn where the strings have them: a worked one's arms up and its knees going in
 * turn, a hung one kicking, a jerked one flung out. Its parts are found by name once a model, and turned after the
 * body's own pose is set.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PuppetLimbs {
    /** What is done to it now, read off the body as its state is taken. */
    public record Strung(LimbSwing.Mode mode, float age, float into) {}

    public static final ContextKey<Strung> KEY = new ContextKey<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "puppet_strung"));

    private record Limb(ModelPart part, LimbSwing.Kind kind, int side, float phase) {}

    private static final Map<EntityModel<?>, List<Limb>> LIMBS = new WeakHashMap<>();

    private PuppetLimbs() {}

    @SubscribeEvent
    public static void onModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<? extends LivingEntity, LivingEntityRenderState, ?>>() {}, PuppetLimbs::read);
    }

    private static void read(LivingEntity body, LivingEntityRenderState state) {
        state.setRenderData(KEY, strung(body.getId()));
    }

    private static Strung strung(int body) {
        ClientPuppets.Worked worked = ClientPuppets.worked(body);
        if (worked != null) {
            return switch (worked.state) {
                case PuppetWorkPayload.WORKED -> new Strung(LimbSwing.Mode.WORKED, worked.age(0.0F), Math.min(1.0F, worked.stateAge(0.0F) / 8.0F));
                case PuppetWorkPayload.HANGING -> new Strung(LimbSwing.Mode.SLACK, worked.age(0.0F), worked.stateAge(0.0F) / Puppetry.HANGS);
                case PuppetWorkPayload.JERKED -> new Strung(LimbSwing.Mode.JERKED, worked.age(0.0F), worked.stateAge(0.0F) / Puppetry.JERK_TICKS);
                default -> null;
            };
        }
        return ClientPuppets.isHung(body) ? new Strung(LimbSwing.Mode.HUNG, ClientPuppets.age(), 1.0F) : null;
    }

    /** After the body's own pose. */
    public static void bend(EntityModel<?> model, LivingEntityRenderState state) {
        Strung strung = state.getRenderData(KEY);
        if (strung == null) {
            return;
        }
        for (Limb limb : LIMBS.computeIfAbsent(model, PuppetLimbs::find)) {
            LimbSwing.Turn turn = LimbSwing.turn(limb.kind(), limb.side(), limb.phase(), strung.mode(), state.ageInTicks, strung.into());
            limb.part().xRot = turn.x(limb.part().xRot);
            limb.part().zRot += turn.z();
        }
    }

    /** Each limb where it begins, and the head. */
    private static List<Limb> find(EntityModel<?> model) {
        List<Limb> limbs = new ArrayList<>();
        int[] best = {PartNames.NO_HEAD};
        ModelPart[] head = {null};
        walk(model.root(), "", limbs, best, head);
        if (head[0] != null) {
            limbs.add(new Limb(head[0], LimbSwing.Kind.HEAD, 0, 0.0F));
        }
        return limbs;
    }

    private static void walk(ModelPart part, String path, List<Limb> limbs, int[] best, ModelPart[] head) {
        for (Map.Entry<String, ModelPart> child : ((ModelPartAccessor) (Object) part).magical$children().entrySet()) {
            String at = path + "/" + child.getKey();
            String limb = PartNames.limbOf(at);
            if (limb != null && limb.equals(at)) {
                LimbSwing.Kind kind = LimbSwing.kind(at);
                if (kind != LimbSwing.Kind.OTHER) {
                    limbs.add(new Limb(child.getValue(), kind, LimbSwing.side(at), LimbSwing.phase(at)));
                }
                // What hangs from a limb goes with it.
                continue;
            }
            int tier = PartNames.headTier(child.getKey());
            if (tier < best[0] && !PartNames.isTrimming(at)) {
                best[0] = tier;
                head[0] = child.getValue();
            }
            walk(child.getValue(), at, limbs, best, head);
        }
    }
}
