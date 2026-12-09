package chlorine.diymultiblock.common.command;

import java.io.File;
import java.io.IOException;

import net.minecraft.block.Block;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;

/**
 * Prints NBT for checking recipe and structure expressions.
 * Builds: /&lt;root&gt; nbt &lt;hand [save]|look&gt;
 */
public class CommandModularNbt extends ModCommand {

    public static final String NAME = "nbt";

    private static final double REACH = 5.0;

    public CommandModularNbt() {
        super(NAME);
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public LiteralArgumentBuilder<ICommandSender> make() {
        CommandModularHand hand = new CommandModularHand();
        return super.make().then(
            LiteralArgumentBuilder.<ICommandSender>literal(CommandModularHand.NAME)
                .executes(hand)
                .then(
                    LiteralArgumentBuilder.<ICommandSender>literal("save")
                        // Writes a file on the server, so this is for operators.
                        .requires(permission(2))
                        .executes(this::saveHand)))
            .then(
                LiteralArgumentBuilder.<ICommandSender>literal("look")
                    // A tile entity can hold another player's inventory, so this is for operators.
                    .requires(permission(2))
                    .executes(this::look));
    }

    @Override
    public int run(CommandContext<ICommandSender> context) {
        printErrorToChat(context.getSource(), LangHelpers.localize("command.diymultiblock.nbt_usage", root(context)));
        return Command.SINGLE_SUCCESS;
    }

    private int saveHand(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        if (!(sender instanceof EntityPlayer player)) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.hand_player_only"));
            return Command.SINGLE_SUCCESS;
        }
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.hand_empty"));
            return Command.SINGLE_SUCCESS;
        }
        String nbt = HeldItemDescription.nbtLine(held.getTagCompound());
        if (nbt == null) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.hand_no_nbt"));
            return Command.SINGLE_SUCCESS;
        }
        String name = Item.itemRegistry.getNameForObject(held.getItem());
        try {
            File file = HeldNbtFile
                .write(MachineryModule.getConfigDir(), name, held.getItemDamage(), held.stackSize, nbt);
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.GREEN + "["
                        + Reference.MOD_NAME
                        + "] "
                        + LangHelpers
                            .localize("command.diymultiblock.nbt_saved", HeldNbtFile.shownPath(file.getName()))));
        } catch (IOException e) {
            Logger.error("Failed to save the held item's NBT", e);
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.nbt_save_failed"));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int look(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        if (!(sender instanceof EntityPlayer player)) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.hand_player_only"));
            return Command.SINGLE_SUCCESS;
        }
        Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + 1.62 - player.yOffset, player.posZ);
        Vec3 look = player.getLook(1.0F);
        Vec3 end = eye.addVector(look.xCoord * REACH, look.yCoord * REACH, look.zCoord * REACH);
        MovingObjectPosition hit = player.worldObj.rayTraceBlocks(eye, end);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.nbt_no_block"));
            return Command.SINGLE_SUCCESS;
        }
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        Block block = player.worldObj.getBlock(x, y, z);
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.GREEN + "["
                    + Reference.MOD_NAME
                    + "] "
                    + HeldItemDescription.blockLine(
                        Block.blockRegistry.getNameForObject(block),
                        player.worldObj.getBlockMetadata(x, y, z),
                        x,
                        y,
                        z)));

        TileEntity te = player.worldObj.getTileEntity(x, y, z);
        String nbt = null;
        if (te != null) {
            NBTTagCompound tag = new NBTTagCompound();
            te.writeToNBT(tag);
            nbt = HeldItemDescription.nbtLine(tag);
        }
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.GRAY
                    + (nbt != null ? "NBT: " + nbt : LangHelpers.localize("command.diymultiblock.nbt_no_tile"))));
        return Command.SINGLE_SUCCESS;
    }
}
