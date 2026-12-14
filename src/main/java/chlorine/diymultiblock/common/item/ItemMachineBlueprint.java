package chlorine.diymultiblock.common.item;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.factory.GuiFactories;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.gtnewhorizon.structurelib.alignment.constructable.ConstructableUtility;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.core.item.ItemDMB;
import chlorine.diymultiblock.structure.BlueprintPlan;
import chlorine.diymultiblock.structure.BuildSettings;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.util.LangHelpers;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Machine Blueprint item that defines which custom structure a controller
 * should use.
 * Each registered CustomStructure generates a corresponding blueprint in the
 * creative tab.
 */
public class ItemMachineBlueprint extends ItemDMB implements IGuiHolder<PlayerInventoryGuiData> {

    public static final String STRUCTURE_NBT_KEY = "customStructure";

    public ItemMachineBlueprint() {
        super("machine_blueprint");
        setTextureName("modular/machineBlueprint");
    }

    /**
     * Get the structure name associated with this blueprint.
     */
    @Nullable
    public static String getStructureName(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return null;
        }
        String name = stack.getTagCompound()
            .getString(STRUCTURE_NBT_KEY);
        return name.isEmpty() ? null : name;
    }

    /**
     * Set the structure name for this blueprint.
     */
    public static void setStructureName(ItemStack stack, String name) {
        if (stack == null) return;
        if (stack.getTagCompound() == null) {
            stack.setTagCompound(new NBTTagCompound());
        }
        NBTTagCompound tag = stack.getTagCompound();
        // The choices belong to the old structure's parts.
        if (!name.equals(tag.getString(STRUCTURE_NBT_KEY))) tag.removeTag(BuildSettings.NBT_KEY);
        tag.setString(STRUCTURE_NBT_KEY, name);
    }

    /** The form chosen in the blueprint's GUI; empty settings build the shortest, lowest form. */
    public static BuildSettings getBuildSettings(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return BuildSettings.fromNbt(null);
        return BuildSettings.fromNbt(
            stack.getTagCompound()
                .getCompoundTag(BuildSettings.NBT_KEY));
    }

    public static void setBuildSettings(ItemStack stack, BuildSettings settings) {
        if (stack == null) return;
        if (stack.getTagCompound() == null) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound()
            .setTag(BuildSettings.NBT_KEY, settings.toNbt());
    }

    /**
     * Create a blueprint ItemStack for the given structure name.
     */
    public static ItemStack createBlueprint(Item blueprintItem, String structureName) {
        ItemStack stack = new ItemStack(blueprintItem);
        setStructureName(stack, structureName);
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        // Generate a blueprint for each registered custom structure
        for (String name : CustomStructureRegistry.getRegisteredNames()) {
            list.add(createBlueprint(item, name));
        }

        // Also add an empty blueprint for manual assignment
        list.add(new ItemStack(item));
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        String structureName = getStructureName(stack);
        if (structureName != null && !structureName.isEmpty()) {
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(structureName);
            if (entry != null && entry.getDisplayName() != null
                && !entry.getDisplayName()
                    .isEmpty()) {
                return LangHelpers
                    .localize("item.diymultiblock.machine_blueprint.display.name.format", entry.getDisplayName());
            }
            return LangHelpers.localize("item.diymultiblock.machine_blueprint.display.name.format", structureName);
        }
        return LangHelpers.localize("item.diymultiblock.machine_blueprint.display.name.empty");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        String structureName = getStructureName(stack);
        if (structureName != null) {
            tooltip.add(
                EnumChatFormatting.GRAY + LangHelpers.localize("tooltip.machine_blueprint.structure", structureName));

            // Show if the structure is valid
            if (CustomStructureRegistry.hasDefinition(structureName)) {
                tooltip.add(EnumChatFormatting.GREEN + LangHelpers.localize("tooltip.machine_blueprint.valid"));
            } else {
                tooltip.add(EnumChatFormatting.RED + LangHelpers.localize("tooltip.machine_blueprint.invalid"));
            }
        } else {
            tooltip.add(EnumChatFormatting.GRAY + LangHelpers.localize("tooltip.machine_blueprint.null"));
        }

        if (structureName != null) {
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(structureName);
            if (entry != null) {
                for (String line : BlueprintGui.summary(entry, getBuildSettings(stack))) {
                    tooltip.add(EnumChatFormatting.AQUA + line);
                }
            }
        }

        tooltip.add(EnumChatFormatting.DARK_GRAY + LangHelpers.localize("tooltip.machine_blueprint.show"));
        tooltip.add(EnumChatFormatting.DARK_GRAY + LangHelpers.localize("tooltip.machine_blueprint.build"));
        tooltip.add(EnumChatFormatting.DARK_GRAY + LangHelpers.localize("tooltip.machine_blueprint.gui"));
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TEMachineController)) {
            return false;
        }

        String structureName = getStructureName(stack);
        if (structureName == null || structureName.isEmpty()) {
            if (!world.isRemote) {
                player.addChatComponentMessage(
                    new ChatComponentText(
                        EnumChatFormatting.YELLOW + LangHelpers.localize("message.machine_blueprint.empty")));
            }
            return false;
        }

        // Server side: set the structure name on the controller
        TEMachineController controller = (TEMachineController) te;
        if (!world.isRemote) {
            controller.setCustomStructureName(structureName);
        }

        // Trigger StructureLib hologram display / survival build
        Map<String, Integer> missing = Collections.emptyMap();
        boolean survivalBuild = !world.isRemote && player.isSneaking() && !player.capabilities.isCreativeMode;
        if (survivalBuild) {
            Map<String, Integer> required = BlueprintMaterials.required(stack);
            missing = BlueprintPlan.missing(required, BlueprintMaterials.carried(required, player.inventory));
        }
        boolean handled = ConstructableUtility.handle(stack, player, world, x, y, z, side);
        if (survivalBuild && !missing.isEmpty()) {
            player.addChatComponentMessage(
                new ChatComponentText(
                    EnumChatFormatting.YELLOW + LangHelpers
                        .localize("message.machine_blueprint.missing", BlueprintMaterials.describe(missing))));
        }
        return handled;
    }

    /**
     * Opens the build GUI (C6 P1); a click on a controller is taken by {@link #onItemUseFirst} first.
     * Sneaking is the survival build, which must not open it.
     */
    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote || player.isSneaking()) return stack;
        String name = getStructureName(stack);
        if (name == null || StructureManager.getInstance()
            .getCustomStructure(name) == null) {
            player.addChatComponentMessage(
                new ChatComponentText(
                    EnumChatFormatting.YELLOW + LangHelpers.localize("message.machine_blueprint.empty")));
            return stack;
        }
        GuiFactories.playerInventory()
            .openFromMainHand(player);
        return stack;
    }

    @Override
    public ModularScreen createScreen(PlayerInventoryGuiData data, ModularPanel mainPanel) {
        return new ModularScreen(Reference.MOD_ID, mainPanel);
    }

    @Override
    public ModularPanel buildUI(PlayerInventoryGuiData data, PanelSyncManager syncManager, UISettings settings) {
        return BlueprintGui.build(data, syncManager);
    }

}
