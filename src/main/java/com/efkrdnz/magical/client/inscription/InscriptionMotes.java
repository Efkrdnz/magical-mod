package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.ChargeCodec;
import com.efkrdnz.magical.inscription.InscribedSlabBlockEntity;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.Place;
import com.efkrdnz.magical.inscription.ThrownShellEntity;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.network.InscriptionLivePayload.Where;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What an inscribed item draws in: pale motes off the world round it, in the colour of what they came from. */
final class InscriptionMotes {
    private static final int EVERY = 5;
    private static final double REACH = 2.0D;
    private static final int TRAVEL = 12;
    private static final float PALE = 0.55F;
    /** Further away than this nobody can see one. */
    private static final double SEEN_FROM = 24.0D * 24.0D;

    private static String lastWord = "";
    private static UUID lastItem;

    private InscriptionMotes() {
    }

    static void tick(Minecraft minecraft, int ticks) {
        word(minecraft);
        if (ticks % EVERY != 0) {
            return;
        }
        ClientInscriptions.all().forEach((id, live) -> {
            Seen seen = live.lit() == 0L ? null : seen(minecraft.level, live.where());
            if (seen != null && seen.at().distanceToSqr(minecraft.gameRenderer.getMainCamera().getPosition()) < SEEN_FROM) {
                Inscription inscription = Inscription.of(seen.stack());
                if (inscription != null && inscription.id().equals(id) && draws(circuit(inscription, seen.stack()), live)) {
                    mote(minecraft.level, seen.at(), inscription.drawing().light());
                }
            }
        });
    }

    private record Seen(ItemStack stack, Vec3 at) {
    }

    /** What runs there, and where the air it draws on goes. */
    private static Seen seen(ClientLevel level, Where where) {
        if (where.isPlaced()) {
            return level.getBlockEntity(where.block()) instanceof InscribedSlabBlockEntity slab ? new Seen(slab.stack(), slab.front()) : null;
        }
        Entity body = level.getEntity(where.entity());
        if (body instanceof ThrownShellEntity shell) {
            return new Seen(shell.getItem(), shell.getBoundingBox().getCenter());
        }
        Place place = Place.of(where.place());
        return body instanceof LivingEntity holder && where.isHeld() ? new Seen(place.stack(holder), place.end(holder)) : null;
    }

    /** The one the server runs, whose nets the lit ones are numbers of. */
    private static Circuit circuit(Inscription inscription, ItemStack stack) {
        return inscription.circuit(ChargeCodec.of(stack).scorched());
    }

    /** Whether charge from one of its sources has got any further than the source's own line. */
    private static boolean draws(Circuit circuit, ClientInscriptions.Live live) {
        long own = 0L;
        for (Part part : circuit.parts()) {
            if (part.kind() == MarkKind.SOURCE && part.out() >= 0) {
                own |= 1L << part.out();
            }
        }
        return own != 0L && (live.lit() & ~own) != 0L;
    }

    private static void mote(ClientLevel level, Vec3 to, int light) {
        RandomSource random = level.random;
        Vec3 from = to.add((random.nextDouble() - 0.5D) * 2.0D * REACH, (random.nextDouble() - 0.7D) * REACH,
                (random.nextDouble() - 0.5D) * 2.0D * REACH);
        BlockPos at = BlockPos.containing(from);
        BlockState state = level.getBlockState(at);
        int map = state.isAir() ? 0 : state.getMapColor(level, at).col;
        int rgb = pale(map == 0 ? light : map);
        Vec3 speed = to.subtract(from).scale(1.6D / TRAVEL);
        level.addParticle(new TintedParticleOptions(MagicalParticles.MOTE.get(), rgb, 0.55F), from.x, from.y, from.z, speed.x, speed.y, speed.z);
    }

    private static int pale(int rgb) {
        int r = Math.round(Mth.lerp(PALE, rgb >> 16 & 0xFF, 255));
        int g = Math.round(Mth.lerp(PALE, rgb >> 8 & 0xFF, 255));
        int b = Math.round(Mth.lerp(PALE, rgb & 0xFF, 255));
        return r << 16 | g << 8 | b;
    }

    /** The word on what this player holds catching light. */
    private static void word(Minecraft minecraft) {
        Inscription inscription = minecraft.player == null ? null : Inscription.of(minecraft.player.getMainHandItem());
        ClientInscriptions.Live live = inscription == null ? null : ClientInscriptions.of(inscription.id());
        String now = "";
        if (live != null) {
            for (Reading.Word word : Reading.Word.of(inscription.design())) {
                now = now.isEmpty() && live.lit(circuit(inscription, minecraft.player.getMainHandItem()).netAt(word.cell())) ? word.text() : now;
            }
        }
        UUID id = inscription == null ? null : inscription.id();
        if (!now.isEmpty() && !now.equals(lastWord) && id.equals(lastItem)) {
            minecraft.player.playSound(MagicalSounds.INSCRIPTION_WORD.get(), 0.4F, 1.0F);
        }
        lastWord = now;
        lastItem = id;
    }
}
