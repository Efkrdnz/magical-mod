package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.core.DesignFile;
import com.efkrdnz.magical.inscription.files.DesignFolder;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * {@code /inscription export [name]} and {@code /inscription import <file>}: the design on an item to a
 * file and back, on this machine and on any server. Importing only lays a design on the next table:
 * cutting it still takes the verses, the costs and the material it always would.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class InscriptionClientCommands {
    private static final String KEY = "command.magical.inscription.";

    private InscriptionClientCommands() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("inscription")
                .then(Commands.literal("export")
                        .executes(context -> export(context, null))
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(context -> export(context, StringArgumentType.getString(context, "name")))))
                .then(Commands.literal("import")
                        .then(Commands.argument("file", StringArgumentType.greedyString())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(files(), builder))
                                .executes(InscriptionClientCommands::importFile))));
    }

    private static List<String> files() {
        return DesignFiles.folder().names();
    }

    private static int export(CommandContext<CommandSourceStack> context, String name) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack held = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
        Inscription inscription = Inscription.of(held);
        if (inscription == null) {
            context.getSource().sendFailure(Component.translatable(KEY + "nothing_cut"));
            return 0;
        }
        DesignFolder folder = DesignFiles.folder();
        List<DesignFolder.Listed> mine = folder.list();
        DesignFile.Entry entry = DesignFiles.entryFor(name == null ? inscription.drawing() : inscription.drawing().named(name.strip()), mine);
        DesignFolder.Save saved = folder.save(entry, false);
        switch (saved.result()) {
            case SAVED -> {
                context.getSource().sendSuccess(() -> Component.translatable(KEY + "exported", saved.file()), false);
                return 1;
            }
            case EXISTS -> context.getSource().sendFailure(Component.translatable(KEY + "exists", saved.file()));
            case FAILED -> context.getSource().sendFailure(Component.translatable(KEY + "failed", saved.file()));
        }
        return 0;
    }

    private static int importFile(CommandContext<CommandSourceStack> context) {
        String file = StringArgumentType.getString(context, "file").strip();
        if (!file.endsWith(DesignFolder.EXTENSION)) {
            file = file + DesignFolder.EXTENSION;
        }
        DesignFolder.Listed listed = DesignFiles.folder().read(file);
        if (!listed.ok()) {
            String shown = file;
            context.getSource().sendFailure(Component.translatable(KEY + "unreadable", shown,
                    Component.translatable("screen.magical.inscription." + listed.why())));
            return 0;
        }
        DesignFiles.await(listed.entry().drawing());
        String name = listed.entry().name();
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "imported", name), false);
        return 1;
    }
}
