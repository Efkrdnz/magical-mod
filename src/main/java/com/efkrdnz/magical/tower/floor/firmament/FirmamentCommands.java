package com.efkrdnz.magical.tower.floor.firmament;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.tower.floor.FloorDimensions;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Debug commands for Floor 1, until its veil portal exists: go there, read where you stand in the
 * tear, and jump to a vantage over each of its sights. Every vantage is found from the pure
 * terrain, so it is the same in every save.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class FirmamentCommands {
    private static final List<String> VIEWS = List.of("spawn", "edge", "drift", "upfall", "shards", "rift", "heart", "below");

    /** A camera: where it stands and the point it looks at. */
    record Vantage(double x, double y, double z, double lookX, double lookY, double lookZ) {
        float yaw() {
            return (float) Math.toDegrees(Math.atan2(-(lookX - x), lookZ - z));
        }

        float pitch() {
            return (float) -Math.toDegrees(Math.atan2(lookY - y, Math.hypot(lookX - x, lookZ - z)));
        }
    }

    private FirmamentCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("magical-debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("floor").then(Commands.literal("firmament")
                        .then(Commands.literal("go").executes(context -> go(context.getSource())))
                        .then(Commands.literal("where").executes(context -> where(context.getSource())))
                        .then(Commands.literal("tp").then(Commands.argument("view", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(VIEWS, builder))
                                .executes(context -> tp(context.getSource(), StringArgumentType.getString(context, "view"))))))));
    }

    private static ServerLevel level(CommandSourceStack source) {
        ServerLevel level = source.getServer().getLevel(FloorDimensions.TORN_FIRMAMENT);
        if (level == null) {
            source.sendFailure(Component.literal("The Torn Firmament is not loaded in this world."));
        }
        return level;
    }

    private static int go(CommandSourceStack source) throws CommandSyntaxException {
        return tp(source, "spawn");
    }

    private static int where(CommandSourceStack source) {
        FirmamentTerrain terrain = FirmamentTerrain.WORLD;
        int x = (int) Math.floor(source.getPosition().x);
        int z = (int) Math.floor(source.getPosition().z);
        Fragments.Ground ground = terrain.fragments().at(x + 0.5, z + 0.5);
        FirmamentTerrain.Land land = terrain.land(x, z);
        say(source, String.format(Locale.ROOT, "%s: breakage %.2f, rift distance %.2f, cell %d,%d%s",
                terrain.zone(x, (int) source.getPosition().y, z), ground.breakage(), ground.rift(),
                ground.body().i(), ground.body().j(), ground.body().absent() ? " (gone)" : ""));
        say(source, land == null ? "over the void"
                : String.format(Locale.ROOT, "land %d..%d, %.0f from the edge, lift %.0f, tilt %.2f",
                        land.bottom(), land.top(), Math.min(ground.edge(), 9999), ground.body().lift(), ground.body().tilt()));
        return 1;
    }

    private static int tp(CommandSourceStack source, String view) throws CommandSyntaxException {
        ServerLevel level = level(source);
        if (level == null) {
            return 0;
        }
        Vantage at = vantage(view);
        if (at == null) {
            source.sendFailure(Component.literal("No such view: " + view));
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        player.teleportTo(level, at.x(), at.y(), at.z(), Set.of(), at.yaw(), at.pitch(), true);
        say(source, String.format(Locale.ROOT, "%s: %.0f %.0f %.0f", view, at.x(), at.y(), at.z()));
        return 1;
    }

    static Vantage vantage(String view) {
        FirmamentTerrain terrain = FirmamentTerrain.WORLD;
        Tear tear = terrain.tear();
        double ux = tear.axisX();
        double uz = tear.axisZ();
        // Toward the rift is +u; across it is v.
        double vx = -uz;
        double vz = ux;
        return switch (view) {
            case "spawn" -> new Vantage(0.5, terrain.surface(0, 0) + 1, 0.5, ux * 1000, terrain.surface(0, 0) + 1, uz * 1000);
            case "edge" -> edge(terrain, ux, uz);
            case "drift" -> new Vantage(-ux * 2200, 820, -uz * 2200, -ux * 2700, 520, -uz * 2700);
            case "upfall" -> upfall(terrain);
            case "shards" -> new Vantage(tear.riftX + vx * Tear.RIFT_SHORT * 2.4, 780, tear.riftZ + vz * Tear.RIFT_SHORT * 2.4,
                    tear.riftX, 350, tear.riftZ);
            case "rift" -> new Vantage(tear.riftX - ux * Tear.RIFT_LONG * 1.2, 700, tear.riftZ - uz * Tear.RIFT_LONG * 1.2,
                    tear.riftX, 60, tear.riftZ);
            case "heart" -> new Vantage(tear.riftX - ux * 260, 330, tear.riftZ - uz * 260, tear.riftX, 40, tear.riftZ);
            case "below" -> new Vantage(-ux * 1700, 140, -uz * 1700, -ux * 1850, 460, -uz * 1850);
            default -> null;
        };
    }

    /** Standing back from the plateau's first open gap on the way to the rift, looking out over it. */
    private static Vantage edge(FirmamentTerrain terrain, double ux, double uz) {
        for (int r = 300; r < 4000; r += 4) {
            int x = (int) Math.round(ux * r);
            int z = (int) Math.round(uz * r);
            if (terrain.land(x, z) == null) {
                double back = r - 30;
                int sx = (int) Math.round(ux * back);
                int sz = (int) Math.round(uz * back);
                int top = terrain.surface(sx, sz);
                return new Vantage(sx + 0.5, top + 3, sz + 0.5, ux * (r + 250), top - 80, uz * (r + 250));
            }
        }
        return null;
    }

    /** A little off the nearest upfall to the arrival, looking up its column. */
    private static Vantage upfall(FirmamentTerrain terrain) {
        Rivers.River best = null;
        double nearest = Double.MAX_VALUE;
        for (int i = -16; i <= 16; i++) {
            for (int j = -16; j <= 16; j++) {
                for (Rivers.River river : terrain.rivers().of(i, j)) {
                    double d = Math.hypot(river.upfallX(), river.upfallZ());
                    if (d > 400 && d < nearest) {
                        nearest = d;
                        best = river;
                    }
                }
            }
        }
        if (best == null) {
            return null;
        }
        double x = best.upfallX();
        double z = best.upfallZ();
        return new Vantage(x + 34, best.level() + 20, z + 34, x, best.level() + 110, z);
    }

    private static void say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
