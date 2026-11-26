package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Cost;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Review;
import com.efkrdnz.magical.item.VerseItem;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.incantation.Grimoire;
import com.efkrdnz.magical.magic.incantation.StaffSockets;
import com.efkrdnz.magical.network.EngravePayload;
import com.efkrdnz.magical.network.EngraveResultPayload;
import com.efkrdnz.magical.network.InscriptionActPayload;
import com.efkrdnz.magical.network.OpenInscriptionTablePayload;
import com.efkrdnz.magical.network.PourPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The server's half of the table. The screen only asks: the item, the plate, what the material carries,
 * the caps and every spell are looked at again here before anything is cut.
 */
public final class InscriptionService {
    private static final String KEY = "inscription.magical.engrave.";
    private static final int CUT_TICKS = 3;
    private static final Map<UUID, Integer> LAST_CUT = new HashMap<>();
    /** Who has the table open, and at which block; no block for the blacksmith's door or a command. */
    private static final Map<UUID, Opened> OPENED = new HashMap<>();

    /** How long a table opened by the door or a command stays open without being used: ten minutes. */
    static final int IDLE_TICKS = 12000;

    /** Where a table was opened and when it was last used; a door or command opening has no place. */
    private record Opened(BlockPos at, ResourceKey<Level> level, int used) {
        Opened at(int now) {
            return new Opened(at, level, now);
        }
    }

    /** What came of an engraving: whether it was cut, and what is said about it. */
    public record Result(boolean cut, String key) {
        private static Result refused(String key) {
            return new Result(false, KEY + key);
        }
    }

    private InscriptionService() {
    }

    /** What the blacksmith's door reads: it opens the Runeforge, and the table is a block of its own. */
    public static String workshopKey() {
        return "screen.magical.open_forge";
    }

    /**
     * Whether an inscribed weapon keeps its forged swings to itself: one inscribed before the forge laid runes
     * on plates, until the table lays them. A plate with runes swings what its runes say ({@link ForgeRunes}).
     */
    public static boolean quietsForge(ItemStack stack) {
        return Inscription.has(stack) && !ForgeRunes.carries(stack);
    }

    public static void open(ServerPlayer player) {
        open(player, "");
    }

    /** Opens the table with this preset or plate laid out on it: what a capture needs. */
    public static void open(ServerPlayer player, String laid) {
        OPENED.put(player.getUUID(), new Opened(null, null, player.server.getTickCount()));
        send(player, laid);
    }

    /** Opens the table at this block, for as long as they stand at it. */
    public static void openAt(ServerPlayer player, BlockPos pos) {
        OPENED.put(player.getUUID(), new Opened(pos.immutable(), player.level().dimension(), player.server.getTickCount()));
        send(player, "");
    }

    private static void send(ServerPlayer player, String laid) {
        PacketDistributor.sendToPlayer(player, new OpenInscriptionTablePayload(laid, InscriptionMaterials.apply(player)));
    }

    /** Whether this player is working at a table now: opened by the door or a command, or standing at the block. */
    public static boolean atTable(ServerPlayer player) {
        Opened opened = OPENED.get(player.getUUID());
        if (opened == null || opened.at() == null) {
            int idle = opened == null ? 0 : player.server.getTickCount() - opened.used();
            return opened != null && idle >= 0 && idle <= IDLE_TICKS;
        }
        return player.level().dimension() == opened.level() && player.level().getBlockState(opened.at()).is(MagicalBlocks.INSCRIPTION_TABLE.get())
                && player.distanceToSqr(opened.at().getCenter()) <= InscriptionTableBlock.REACH * InscriptionTableBlock.REACH;
    }

    public static void engrave(ServerPlayer player, EngravePayload payload) {
        Result result = !atTable(player) ? Result.refused("not_at_table") : tooSoon(player) ? Result.refused("too_soon")
                : cut(player, payload.slot(), payload.item(), payload.drawing());
        used(player);
        PacketDistributor.sendToPlayer(player, new EngraveResultPayload(result.cut(), result.key()));
    }

    /** Nobody's chisel is quicker than this; a client that asks faster is not one. */
    private static boolean tooSoon(ServerPlayer player) {
        int now = player.server.getTickCount();
        Integer last = LAST_CUT.put(player.getUUID(), now);
        return last != null && now - last < CUT_TICKS && now >= last;
    }

    /** A table in use stays open. */
    private static void used(ServerPlayer player) {
        OPENED.computeIfPresent(player.getUUID(), (id, opened) -> opened.at(player.server.getTickCount()));
    }

    /** Walking away by dying or by leaving the level shuts the table. */
    public static void shut(ServerPlayer player) {
        OPENED.remove(player.getUUID());
    }

    public static void forget(ServerPlayer player) {
        LAST_CUT.remove(player.getUUID());
        OPENED.remove(player.getUUID());
    }

    /** Cuts this drawing into the item in that slot, or says why not. An empty drawing scrapes it clean. */
    public static Result cut(ServerPlayer player, int slot, ResourceLocation item, Drawing drawing) {
        Inventory inventory = player.getInventory();
        if (player.isSpectator() || !player.isAlive() || slot < 0 || slot >= inventory.getContainerSize()) {
            return Result.refused("not_there");
        }
        ItemStack stack = inventory.getItem(slot);
        PlateKind plate = Plates.of(stack);
        if (plate == null || !stack.getItemHolder().is(item)) {
            return Result.refused("not_there");
        }
        Design design = drawing.design();
        if (design.plate() != plate) {
            return Result.refused("wrong_plate");
        }
        if (stack.has(MagicalDataComponents.INSCRIPTION.get()) && !Inscription.has(stack) && !design.isEmpty()) {
            return Result.refused("unreadable");
        }
        if (design.isEmpty() && !drawing.flourish().isEmpty()) {
            return Result.refused("letters_only");
        }
        Inscription before = Inscription.of(stack);
        Design old = before == null ? null : before.design();
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        Circuit circuit = Circuit.compile(design);
        List<Review.Problem> refused = new java.util.ArrayList<>(
                Review.refusals(circuit, Plates.material(stack), new EngraverBook(state, old)));
        java.util.Optional<com.efkrdnz.magical.forge.ForgedWeapon> forged = com.efkrdnz.magical.forge.ForgedWeapons.getOrMigrate(stack);
        if (forged.isPresent()) {
            // The table moves and removes a forged weapon's runes; only the Runeforge makes them.
            refused.addAll(Review.runes(circuit, ForgeRunes.forged(forged.get())));
        } else if (ForgeRunes.carries(design)) {
            refused.addAll(Review.runes(circuit, java.util.Map.of()));
        }
        if (!refused.isEmpty()) {
            return new Result(false, refused.get(0).phrase().key());
        }
        boolean costs = InscriptionMaterials.apply(player);
        Cost bill = InscriptionMaterials.bill(before, design, costs);
        if (!InscriptionMaterials.has(inventory, bill)) {
            return Result.refused("short");
        }
        InscriptionMaterials.settle(player, bill);
        moveVerses(player, state, old, design);
        forged.ifPresent(weapon -> com.efkrdnz.magical.forge.ForgedWeapons.write(stack, ForgeRunes.rewritten(weapon, design)));
        Charge charge = ChargeCodec.of(stack);
        if (design.isEmpty()) {
            stack.remove(MagicalDataComponents.INSCRIPTION.get());
            ChargeCodec.set(stack, Charge.EMPTY);
        } else {
            ChargeCodec.set(stack, charge.mended(circuit));
            stack.set(MagicalDataComponents.INSCRIPTION.get(),
                    new Inscription(UUID.randomUUID(), player.getGameProfile().getName(), drawing, costs));
        }
        inventory.setChanged();
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(),
                design.isEmpty() ? MagicalSounds.INSCRIPTION_SCRAPE.get() : MagicalSounds.INSCRIPTION_ENGRAVED.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        return new Result(true, KEY + (design.isEmpty() ? "scraped" : "cut"));
    }

    /** Copies going in leave the Library; copies coming out are verses in the hand. */
    private static void moveVerses(ServerPlayer player, PlayerMagicState state, Design old, Design design) {
        Grimoire grimoire = state.grimoire();
        Map<ResourceLocation, Integer> change = StaffSockets.change(EngraverBook.verseList(old), EngraverBook.verseList(design));
        for (Map.Entry<ResourceLocation, Integer> entry : change.entrySet()) {
            if (entry.getValue() > 0) {
                grimoire.library().take(entry.getKey(), entry.getValue());
            } else {
                give(player, entry.getKey(), -entry.getValue());
            }
        }
        if (!change.isEmpty()) {
            state.sync(player);
        }
    }

    public static void act(ServerPlayer player, InscriptionActPayload payload) {
        InscriptionKey.act(player, payload.act());
    }

    /** Every verse cut into this, as items, and the stones and crystals that were paid for. */
    static void giveBack(ServerPlayer player, Inscription inscription) {
        Design design = inscription.design();
        StaffSockets.change(EngraverBook.verseList(design), List.of()).forEach((verse, change) -> give(player, verse, -change));
        InscriptionMaterials.settle(player, InscriptionMaterials.bill(inscription, Design.empty(design.plate()), false));
    }

    /** One slot of the battery in this cell, at the table: what is left of its price at once. */
    public static void pour(ServerPlayer player, PourPayload payload) {
        Inventory inventory = player.getInventory();
        if (player.isSpectator() || !player.isAlive() || payload.slot() < 0 || payload.slot() >= inventory.getContainerSize()
                || !TowerGuard.allowsMagic(player) || !atTable(player)) {
            return;
        }
        ItemStack stack = inventory.getItem(payload.slot());
        Circuit circuit = ChargeCodec.circuit(stack);
        Part battery = circuit == null || payload.cell() < 0 || payload.cell() >= circuit.design().plate().cells() ? null
                : circuit.partAt(payload.cell());
        Charge charge = ChargeCodec.of(stack);
        if (battery == null || charge.wants(battery) <= 0) {
            return;
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        int price = charge.wants(battery);
        if (!MagicSinService.spendManaForSkill(player, state, price)) {
            PacketDistributor.sendToPlayer(player, new EngraveResultPayload(false, KEY + "no_mana"));
            return;
        }
        ChargeCodec.set(stack, charge.poured(battery, price));
        used(player);
        state.sync(player);
        InscriptionFx.poured(player.serverLevel(), player.getEyePosition().add(player.getLookAngle()), Inscription.of(stack).drawing().light(), true);
    }

    static void give(ServerPlayer player, ResourceLocation verse, int count) {
        for (int left = count; left > 0; ) {
            int size = Math.min(left, VerseItem.MAX_STACK);
            ItemStack stack = VerseItem.stackOf(verse, size);
            player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                player.drop(stack, false);
            }
            left -= size;
        }
    }
}
