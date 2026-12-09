package chlorine.diymultiblock.common.command;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import chlorine.diymultiblock.common.recipe.capture.CapturedRecipeFile;
import chlorine.diymultiblock.common.recipe.capture.RecipeCapture;
import chlorine.diymultiblock.common.recipe.capture.RecipeDraft;
import chlorine.diymultiblock.common.recipe.capture.RecipeDraftManager;
import chlorine.diymultiblock.common.recipe.capture.ResourceEntries;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

/**
 * Captures the ports of the machine in view into a draft, edits it and saves it as a recipe.
 * Builds: /&lt;root&gt; recipe
 * &lt;capture|show|amount|remove|chance|catalyst|ore|nbt|add|duration|energy|save|discard|at&gt;
 */
public class CommandModularRecipe extends ModCommand {

    public static final String NAME = "recipe";

    private static final double REACH = 5.0;
    private static final String REVISION = "revision";
    private static final String DURATION = "duration";
    private static final String ENERGY = "energy";
    private static final String GROUP = "group";
    static final int DEFAULT_DURATION = 100;

    public CommandModularRecipe() {
        super(NAME);
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public LiteralArgumentBuilder<ICommandSender> make() {
        return super.make().then(captureNode(this))
            .then(literal("show").executes(ctx -> edit(ctx, draft -> {})))
            .then(amountNode(false))
            .then(removeNode(false))
            .then(chanceNode(false))
            .then(catalystNode(false))
            .then(oreNode(false))
            .then(nbtNode(false))
            .then(addNode())
            // What the chat buttons suggest: the revision makes a button from an older list refuse to run.
            // It comes after the edit's name: ServerUtilities cannot check a literal that follows an argument.
            .then(
                literal("at").then(amountNode(true))
                    .then(removeNode(true))
                    .then(chanceNode(true))
                    .then(catalystNode(true))
                    .then(oreNode(true))
                    .then(nbtNode(true)))
            .then(
                literal("duration").then(
                    RequiredArgumentBuilder.<ICommandSender, Integer>argument("ticks", IntegerArgumentType.integer(1))
                        .executes(
                            ctx -> edit(
                                ctx,
                                draft -> draft.setDuration(IntegerArgumentType.getInteger(ctx, "ticks"))))))
            .then(energyNode())
            .then(literal("save").executes(this::save))
            .then(literal("discard").executes(this::discard));
    }

    private LiteralArgumentBuilder<ICommandSender> amountNode(boolean checked) {
        return edit(
            "amount",
            checked,
            intArg("number").then(
                RequiredArgumentBuilder.<ICommandSender, Integer>argument("amount", IntegerArgumentType.integer(1))
                    .executes(
                        ctx -> edit(
                            ctx,
                            checked,
                            draft -> draft.setAmount(
                                IntegerArgumentType.getInteger(ctx, "number"),
                                IntegerArgumentType.getInteger(ctx, "amount"))))));
    }

    private LiteralArgumentBuilder<ICommandSender> removeNode(boolean checked) {
        return edit(
            "remove",
            checked,
            intArg("number").executes(
                ctx -> edit(ctx, checked, draft -> draft.remove(IntegerArgumentType.getInteger(ctx, "number")))));
    }

    private LiteralArgumentBuilder<ICommandSender> chanceNode(boolean checked) {
        return edit(
            "chance",
            checked,
            intArg("number").then(
                // Greedy so that "25%" gets through: a bare word cannot hold the percent sign.
                RequiredArgumentBuilder.<ICommandSender, String>argument("chance", StringArgumentType.greedyString())
                    .executes(
                        ctx -> edit(
                            ctx,
                            checked,
                            draft -> draft.setChance(
                                IntegerArgumentType.getInteger(ctx, "number"),
                                ChanceText.parse(StringArgumentType.getString(ctx, "chance")))))));
    }

    private LiteralArgumentBuilder<ICommandSender> catalystNode(boolean checked) {
        return edit(
            "catalyst",
            checked,
            intArg("number").executes(
                ctx -> edit(
                    ctx,
                    checked,
                    draft -> draft.toggleCatalyst(IntegerArgumentType.getInteger(ctx, "number")))));
    }

    /** ore &lt;number&gt; [name]; without a name the entry goes back to the captured item. */
    private LiteralArgumentBuilder<ICommandSender> oreNode(boolean checked) {
        return edit(
            "ore",
            checked,
            intArg("number").executes(
                ctx -> edit(ctx, checked, draft -> draft.setOre(IntegerArgumentType.getInteger(ctx, "number"), null)))
                .then(
                    RequiredArgumentBuilder.<ICommandSender, String>argument("name", StringArgumentType.word())
                        .executes(ctx -> edit(ctx, checked, draft -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            // A name with no items would leave the recipe unable to ever run.
                            if (OreDictionary.getOres(name)
                                .isEmpty())
                                throw new IllegalArgumentException(
                                    LangHelpers.localize("command.diymultiblock.recipe_unknown_ore", name));
                            draft.setOre(IntegerArgumentType.getInteger(ctx, "number"), name);
                        }))));
    }

    private LiteralArgumentBuilder<ICommandSender> nbtNode(boolean checked) {
        return edit(
            "nbt",
            checked,
            intArg("number").then(
                RequiredArgumentBuilder.<ICommandSender, String>argument("mode", StringArgumentType.word())
                    .executes(
                        ctx -> edit(
                            ctx,
                            checked,
                            draft -> draft.setNbtMode(
                                IntegerArgumentType.getInteger(ctx, "number"),
                                StringArgumentType.getString(ctx, "mode"))))));
    }

    /** An edit's literal, with the list's revision in front of its arguments when checked. */
    private static LiteralArgumentBuilder<ICommandSender> edit(String name, boolean checked,
        ArgumentBuilder<ICommandSender, ?> arguments) {
        return literal(name).then(checked ? intArg(REVISION).then(arguments) : arguments);
    }

    /**
     * add &lt;in|out&gt; mana &lt;amount&gt; [perTick] and add &lt;in|out&gt; &lt;gas|essentia|vis&gt; &lt;name&gt;
     * &lt;amount&gt; [perTick].
     */
    private LiteralArgumentBuilder<ICommandSender> addNode() {
        LiteralArgumentBuilder<ICommandSender> add = literal("add");
        for (String side : new String[] { "in", "out" }) {
            boolean output = side.equals("out");
            LiteralArgumentBuilder<ICommandSender> sideNode = literal(side);
            sideNode.then(literal("mana").then(addAmount("mana", output, false)));
            for (String kind : ResourceEntries.NAMED_KINDS) {
                sideNode.then(
                    literal(kind).then(
                        RequiredArgumentBuilder.<ICommandSender, String>argument("name", StringArgumentType.word())
                            .then(addAmount(kind, output, true))));
            }
            add.then(sideNode);
        }
        return add;
    }

    private RequiredArgumentBuilder<ICommandSender, Integer> addAmount(String kind, boolean output, boolean named) {
        return RequiredArgumentBuilder.<ICommandSender, Integer>argument("amount", IntegerArgumentType.integer(1))
            .executes(ctx -> add(ctx, kind, output, named, false))
            .then(
                RequiredArgumentBuilder.<ICommandSender, Boolean>argument("perTick", BoolArgumentType.bool())
                    .executes(ctx -> add(ctx, kind, output, named, BoolArgumentType.getBool(ctx, "perTick"))));
    }

    private int add(CommandContext<ICommandSender> ctx, String kind, boolean output, boolean named, boolean perTick) {
        String name = named ? StringArgumentType.getString(ctx, "name") : null;
        return edit(ctx, draft -> {
            ResourceNames.check(kind, name);
            draft.add(
                output,
                ResourceEntries.json(kind, name, IntegerArgumentType.getInteger(ctx, "amount"), perTick, output));
        });
    }

    /** capture [duration] [energy] [group]; energy is RF per tick, 0 for none. */
    static LiteralArgumentBuilder<ICommandSender> captureNode(CommandModularRecipe command) {
        Command<ICommandSender> run = ctx -> command.capture(ctx);
        return literal("capture").executes(run)
            .then(
                RequiredArgumentBuilder.<ICommandSender, Integer>argument(DURATION, IntegerArgumentType.integer(1))
                    .executes(run)
                    .then(
                        RequiredArgumentBuilder
                            .<ICommandSender, Integer>argument(ENERGY, IntegerArgumentType.integer(0))
                            .executes(run)
                            .then(
                                RequiredArgumentBuilder
                                    .<ICommandSender, String>argument(GROUP, StringArgumentType.word())
                                    .executes(run))));
    }

    static int captureDuration(CommandContext<ICommandSender> context) {
        return has(context, DURATION) ? IntegerArgumentType.getInteger(context, DURATION) : DEFAULT_DURATION;
    }

    static int captureEnergy(CommandContext<ICommandSender> context) {
        return has(context, ENERGY) ? IntegerArgumentType.getInteger(context, ENERGY) : 0;
    }

    /** Null when omitted, which means the controller's recipe group. */
    static String captureGroup(CommandContext<ICommandSender> context) {
        return has(context, GROUP) ? StringArgumentType.getString(context, GROUP) : null;
    }

    private static boolean has(CommandContext<ICommandSender> context, String argument) {
        try {
            context.getArgument(argument, Object.class);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private LiteralArgumentBuilder<ICommandSender> energyNode() {
        return literal("energy").then(
            RequiredArgumentBuilder.<ICommandSender, Integer>argument("amount", IntegerArgumentType.integer(0))
                .executes(
                    ctx -> edit(ctx, draft -> draft.setEnergy(IntegerArgumentType.getInteger(ctx, "amount"), true)))
                .then(
                    RequiredArgumentBuilder.<ICommandSender, Boolean>argument("perTick", BoolArgumentType.bool())
                        .executes(
                            ctx -> edit(
                                ctx,
                                draft -> draft.setEnergy(
                                    IntegerArgumentType.getInteger(ctx, "amount"),
                                    BoolArgumentType.getBool(ctx, "perTick"))))));
    }

    private static LiteralArgumentBuilder<ICommandSender> literal(String name) {
        return LiteralArgumentBuilder.<ICommandSender>literal(name);
    }

    private static RequiredArgumentBuilder<ICommandSender, Integer> intArg(String name) {
        return RequiredArgumentBuilder.<ICommandSender, Integer>argument(name, IntegerArgumentType.integer());
    }

    /** One line per subcommand, written with the root the player typed. */
    @Override
    public int run(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        String prefix = root(context) + " " + NAME + " ";
        printLineToChat(sender, EnumChatFormatting.YELLOW + LangHelpers.localize("command.diymultiblock.recipe_usage"));
        usage(
            sender,
            prefix + "capture [duration] [energy] [group]",
            LangHelpers.localize("command.diymultiblock.recipe_help_capture"));
        usage(sender, prefix + "show", LangHelpers.localize("command.diymultiblock.recipe_help_show"));
        usage(
            sender,
            prefix + "amount <number> <amount>",
            LangHelpers.localize("command.diymultiblock.recipe_help_amount"));
        usage(sender, prefix + "remove <number>", LangHelpers.localize("command.diymultiblock.recipe_help_remove"));
        usage(
            sender,
            prefix + "chance <number> <chance>",
            LangHelpers.localize("command.diymultiblock.recipe_help_chance"));
        usage(sender, prefix + "catalyst <number>", LangHelpers.localize("command.diymultiblock.recipe_help_catalyst"));
        usage(sender, prefix + "ore <number> [name]", LangHelpers.localize("command.diymultiblock.recipe_help_ore"));
        usage(
            sender,
            prefix + "nbt <number> <ignore|exact|none>",
            LangHelpers.localize("command.diymultiblock.recipe_help_nbt"));
        usage(
            sender,
            prefix + "add <in|out> mana <amount> [perTick]",
            LangHelpers.localize("command.diymultiblock.recipe_help_add_mana"));
        usage(
            sender,
            prefix + "add <in|out> <gas|essentia|vis> <name> <amount> [perTick]",
            LangHelpers.localize("command.diymultiblock.recipe_help_add_named"));
        usage(sender, prefix + "duration <ticks>", LangHelpers.localize("command.diymultiblock.recipe_help_duration"));
        usage(
            sender,
            prefix + "energy <amount> [perTick]",
            LangHelpers.localize("command.diymultiblock.recipe_help_energy"));
        usage(sender, prefix + "save", LangHelpers.localize("command.diymultiblock.recipe_help_save"));
        usage(sender, prefix + "discard", LangHelpers.localize("command.diymultiblock.recipe_help_discard"));
        return Command.SINGLE_SUCCESS;
    }

    private void usage(ICommandSender sender, String syntax, String description) {
        printLineToChat(sender, EnumChatFormatting.AQUA + syntax + EnumChatFormatting.GRAY + " - " + description);
    }

    private int capture(CommandContext<ICommandSender> context) {
        String group = captureGroup(context);
        ICommandSender sender = context.getSource();
        if (!(sender instanceof EntityPlayer player)) return playerOnly(sender);

        TEMachineController controller = lookedAtController(player);
        if (controller == null) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_no_machine"));
            return Command.SINGLE_SUCCESS;
        }
        if (!controller.isFormed()) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_not_formed"));
            return Command.SINGLE_SUCCESS;
        }
        String name = group != null ? group : controller.getRecipeGroup();
        if (!CapturedRecipeFile.isValidGroup(name)) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_bad_group", name));
            return Command.SINGLE_SUCCESS;
        }
        RecipeDraft draft;
        try {
            draft = RecipeCapture.capture(controller, captureDuration(context), name);
        } catch (IllegalArgumentException e) {
            // Merged amounts can overflow an int with creative or ME-backed ports.
            printErrorToChat(
                sender,
                LangHelpers.localize("command.diymultiblock.recipe_capture_failed", e.getMessage()));
            return Command.SINGLE_SUCCESS;
        }
        if (draft == null) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_nothing_captured"));
            return Command.SINGLE_SUCCESS;
        }
        draft.setEnergy(captureEnergy(context), true);
        RecipeDraftManager.getInstance()
            .put(player.getUniqueID(), draft);
        sendList(sender, draft);
        return Command.SINGLE_SUCCESS;
    }

    private int edit(CommandContext<ICommandSender> context, Consumer<RecipeDraft> edit) {
        return edit(context, false, edit);
    }

    /**
     * Applies an edit to the sender's draft, then prints the list. A rejected edit leaves the draft as it was and
     * prints only the reason.
     *
     * @param checked true when the command came from a chat button and carries the list's revision
     */
    private int edit(CommandContext<ICommandSender> context, boolean checked, Consumer<RecipeDraft> edit) {
        ICommandSender sender = context.getSource();
        if (!(sender instanceof EntityPlayer player)) return playerOnly(sender);
        RecipeDraft draft = RecipeDraftManager.getInstance()
            .get(player.getUniqueID());
        if (draft == null) return noDraft(context);
        if (checked && IntegerArgumentType.getInteger(context, REVISION) != draft.getRevision()) {
            // The reason goes last so the fresh list does not push it off the chat.
            sendList(sender, draft);
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_list_outdated"));
            return Command.SINGLE_SUCCESS;
        }
        try {
            edit.accept(draft);
        } catch (IllegalArgumentException e) {
            // The list is unchanged and its buttons still work; printing it again would push the reason off the chat.
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_edit_failed", e.getMessage()));
            return Command.SINGLE_SUCCESS;
        }
        sendList(sender, draft);
        return Command.SINGLE_SUCCESS;
    }

    private int save(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        if (!(sender instanceof EntityPlayer player)) return playerOnly(sender);
        UUID id = player.getUniqueID();
        RecipeDraft draft = RecipeDraftManager.getInstance()
            .get(id);
        if (draft == null) return noDraft(context);
        if (!draft.hasEntries()) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_empty_draft"));
            return Command.SINGLE_SUCCESS;
        }
        File file;
        try {
            file = RecipeCapture.save(draft);
        } catch (CapturedRecipeFile.RefusedFileException | IllegalStateException | IllegalArgumentException e) {
            // These say what to change and name no folder, so they stay in chat.
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_save_failed", e.getMessage()));
            return Command.SINGLE_SUCCESS;
        } catch (IOException e) {
            // An I/O message can hold the server's absolute path; it goes to the log only.
            Logger.error("Could not save the captured recipe", e);
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_save_error"));
            return Command.SINGLE_SUCCESS;
        }
        RecipeDraftManager.getInstance()
            .clear(id);
        String shown = ShownPath.of(file);
        try {
            RecipeCapture.reloadRecipes();
        } catch (Exception e) {
            // The write stays; the draft is gone, so the message names the file to fix by hand.
            Logger.error("Saved " + shown + ", but reloading recipes failed", e);
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_reload_failed", shown));
            return Command.SINGLE_SUCCESS;
        }
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.GREEN + LangHelpers.localize("command.diymultiblock.recipe_saved", shown)));
        // Recipes that failed to load are written to errors.txt, not thrown.
        LoadErrorReport.notice(sender);
        return Command.SINGLE_SUCCESS;
    }

    private int discard(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        if (!(sender instanceof EntityPlayer player)) return playerOnly(sender);
        RecipeDraftManager.getInstance()
            .clear(player.getUniqueID());
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + LangHelpers.localize("command.diymultiblock.recipe_discarded")));
        return Command.SINGLE_SUCCESS;
    }

    private int playerOnly(ICommandSender sender) {
        printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.recipe_player_only"));
        return Command.SINGLE_SUCCESS;
    }

    private int noDraft(CommandContext<ICommandSender> context) {
        printErrorToChat(
            context.getSource(),
            LangHelpers.localize("command.diymultiblock.recipe_no_draft", root(context)));
        return Command.SINGLE_SUCCESS;
    }

    private static void sendList(ICommandSender sender, RecipeDraft draft) {
        for (IChatComponent line : RecipeDraftChat.lines(draft)) sender.addChatMessage(line);
    }

    /** Server-side ray trace from the eyes, because EntityLivingBase.rayTrace is client-only in 1.7.10. */
    private static TEMachineController lookedAtController(EntityPlayer player) {
        Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + 1.62 - player.yOffset, player.posZ);
        Vec3 look = player.getLook(1.0F);
        Vec3 end = eye.addVector(look.xCoord * REACH, look.yCoord * REACH, look.zCoord * REACH);
        MovingObjectPosition hit = player.worldObj.rayTraceBlocks(eye, end);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return null;
        TileEntity te = player.worldObj.getTileEntity(hit.blockX, hit.blockY, hit.blockZ);
        return te instanceof TEMachineController controller ? controller : null;
    }
}
