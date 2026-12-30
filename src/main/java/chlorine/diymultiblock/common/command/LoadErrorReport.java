package chlorine.diymultiblock.common.command;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.common.recipe.RecipeLoader;
import chlorine.diymultiblock.structure.StructureErrorCollector;
import chlorine.diymultiblock.structure.StructureException;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.ErrorsFile;
import cpw.mods.fml.common.Loader;

/**
 * Tells operators about the last load's errors: a one-line notice with a [list] button after login and
 * reload, and the list itself for {@code /dmb errors}. The text is translated on the client.
 */
public final class LoadErrorReport {

    public static final String LIST_COMMAND = "/" + ModCommands.SHORT_ROOT + " " + CommandModularErrors.NAME;

    private LoadErrorReport() {}

    public static int total() {
        return current().total();
    }

    /** The errors the loaders hold now, folder by folder. */
    public static LoadErrorSummary current() {
        File configDir = MachineryModule.getConfigDir();
        File root = configDir != null ? configDir : new File("config", Reference.CONFIG_DIR);
        List<String> patterns = new ArrayList<>();
        for (StructureException e : StructurePatternLoader.getInstance()
            .getErrors()) patterns.add(e.getFormattedMessage());
        List<String> structures = new ArrayList<>();
        for (StructureException e : StructureErrorCollector.getInstance()
            .getErrors()) structures.add(e.getFormattedMessage());
        return new LoadErrorSummary(gameDir(), configDir)
            .add(new File(root, "structures/" + ErrorsFile.NAME), structures)
            .add(new File(StructurePatternLoader.resolveDir(root), ErrorsFile.NAME), patterns)
            .add(
                new File(root, "recipes/" + ErrorsFile.NAME),
                RecipeLoader.getInstance()
                    .getErrors());
    }

    /** Operators read load errors; in a world with an owner (single player, LAN or not) only the owner does. */
    public static boolean mayRead(ICommandSender sender) {
        return decide(sender, false);
    }

    /** {@code /dmb reload}: as {@link #mayRead}, and the sender must hold operator rights. */
    public static boolean mayReload(ICommandSender sender) {
        return decide(sender, true);
    }

    private static boolean decide(ICommandSender sender, boolean needsOperator) {
        boolean operator = sender.canCommandSenderUseCommand(2, Reference.MOD_ID);
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) return operator;
        boolean dedicated = server.isDedicatedServer();
        if (!(sender instanceof EntityPlayer)) {
            // A command block of a LAN guest counts as an operator; with an owner only the server itself passes.
            boolean isServer = sender == server;
            return needsOperator ? LoadErrorAudience.mayReloadFromNonPlayer(dedicated, isServer, operator)
                : LoadErrorAudience.mayReadFromNonPlayer(dedicated, isServer, operator);
        }
        String owner = server.getServerOwner();
        String name = sender.getCommandSenderName();
        return needsOperator ? LoadErrorAudience.mayReload(dedicated, owner, name, operator)
            : LoadErrorAudience.mayRead(dedicated, owner, name, operator);
    }

    /** The player who started a single player world; a guest of a world opened to LAN is not. */
    public static boolean isWorldOwner(ICommandSender sender) {
        MinecraftServer server = MinecraftServer.getServer();
        return server != null && isWorldOwner(
            server.isSinglePlayer(),
            sender instanceof EntityPlayer,
            sender.getCommandSenderName(),
            server.getServerOwner());
    }

    public static boolean isWorldOwner(boolean singlePlayer, boolean isPlayer, String name, String owner) {
        return singlePlayer && isPlayer && name.equals(owner);
    }

    /** "DIY Multiblock!: 3 load errors [list]"; nothing when there are none or the sender may not read them. */
    public static void notice(ICommandSender sender) {
        int total = total();
        if (total == 0 || !mayRead(sender)) return;
        IChatComponent line = new ChatComponentTranslation("chat.diymultiblock.load_errors", total);
        line.getChatStyle()
            .setColor(EnumChatFormatting.YELLOW);
        line.appendText(" ");
        line.appendSibling(listButton());
        sender.addChatMessage(line);
    }

    /** Runs {@code /dmb errors} when clicked. */
    public static IChatComponent listButton() {
        IChatComponent button = new ChatComponentTranslation("chat.diymultiblock.load_errors.list");
        button.setChatStyle(
            new ChatStyle().setColor(EnumChatFormatting.AQUA)
                .setChatClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, LIST_COMMAND))
                .setChatHoverEvent(
                    new HoverEvent(
                        HoverEvent.Action.SHOW_TEXT,
                        new ChatComponentTranslation("chat.diymultiblock.load_errors.list_hover"))));
        return button;
    }

    /** The {@code /dmb errors} answer: the count, the first errors, then where each errors.txt is. */
    public static void list(ICommandSender sender) {
        LoadErrorSummary summary = current();
        if (summary.total() == 0) {
            send(sender, new ChatComponentTranslation("chat.diymultiblock.load_errors.none"), EnumChatFormatting.GREEN);
            return;
        }
        send(
            sender,
            new ChatComponentTranslation("chat.diymultiblock.load_errors", summary.total()),
            EnumChatFormatting.YELLOW);
        for (String error : summary.shown()) {
            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GRAY + " - " + error));
        }
        if (summary.hidden() > 0) {
            send(
                sender,
                new ChatComponentTranslation("chat.diymultiblock.load_errors.more", summary.hidden()),
                EnumChatFormatting.GRAY);
        }
        boolean openable = opensFiles();
        List<String> files = summary.files();
        List<File> errorFiles = summary.errorFiles();
        for (int i = 0; i < files.size(); i++) {
            IChatComponent path = new ChatComponentText(files.get(i));
            ChatStyle style = new ChatStyle().setColor(EnumChatFormatting.WHITE);
            if (openable) {
                // The visible text stays relative; only the local client gets the full path to open.
                style.setUnderlined(true)
                    .setChatClickEvent(
                        new ClickEvent(
                            ClickEvent.Action.OPEN_FILE,
                            errorFiles.get(i)
                                .getAbsolutePath()))
                    .setChatHoverEvent(
                        new HoverEvent(
                            HoverEvent.Action.SHOW_TEXT,
                            new ChatComponentTranslation("chat.diymultiblock.load_errors.open_hover")));
            }
            path.setChatStyle(style);
            IChatComponent line = new ChatComponentTranslation("chat.diymultiblock.load_errors.file", path);
            line.getChatStyle()
                .setColor(EnumChatFormatting.GRAY);
            sender.addChatMessage(line);
        }
    }

    private static void send(ICommandSender sender, IChatComponent line, EnumChatFormatting color) {
        line.getChatStyle()
            .setColor(color);
        sender.addChatMessage(line);
    }

    /** Only a single player world runs on the machine that would open the file. */
    private static boolean opensFiles() {
        MinecraftServer server = MinecraftServer.getServer();
        return server != null && server.isSinglePlayer();
    }

    private static File gameDir() {
        return Loader.instance()
            .getConfigDir()
            .getParentFile();
    }
}
