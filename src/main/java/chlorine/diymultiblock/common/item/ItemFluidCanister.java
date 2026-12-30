package chlorine.diymultiblock.common.item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.fluids.IFluidHandler;

import org.lwjgl.input.Keyboard;

import com.gtnewhorizon.gtnhlib.color.RGBColor;
import com.gtnewhorizon.gtnhlib.itemrendering.IItemTexture;
import com.gtnewhorizon.gtnhlib.itemrendering.ItemTexture;
import com.gtnewhorizon.gtnhlib.itemrendering.ItemWithTextures;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.client.render.MaskedBlockItemTexture;
import chlorine.diymultiblock.common.tile.fluid.AbstractFluidPortTE;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.item.ItemDMB;
import chlorine.diymultiblock.util.Mods;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasItem;

/**
 * Universal container for gases and liquids: one fluid, or one Mekanism gas, never both.
 * Tints its texture based on the contained fluid.
 * Can be used like a bucket to place/pick up fluids.
 */
@Optional.Interface(iface = "mekanism.api.gas.IGasItem", modid = "Mekanism")
public class ItemFluidCanister extends ItemDMB implements IFluidContainerItem, ItemWithTextures, IGasItem {

    static final String GAS_TAG = "Gas";

    private static final Map<String, Integer> fluidColorMap = new HashMap<>();

    /** Filled canisters stack too, as long as they hold the same thing (Minecraft merges equal NBT only). */
    public static final int STACK_SIZE = 64;

    public static void registerFluidColor(String fluidName, int color) {
        fluidColorMap.put(fluidName.toLowerCase(), color);
    }

    public ItemFluidCanister() {
        super("fluid_canister");
        setMaxStackSize(STACK_SIZE);
        setHasSubtypes(true);
    }

    private IIcon iconFluid;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon(Reference.PREFIX_MOD + "modular/canister");
        iconFluid = register.registerIcon(Reference.PREFIX_MOD + "modular/canister_fluid");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IItemTexture[] getTextures(ItemStack stack) {
        FluidStack fluid = getFluid(stack);
        if (fluid != null && fluid.getFluid() != null) {
            IIcon fluidIcon = fluid.getFluid()
                .getStillIcon();

            String fluidKey = fluid.getFluid()
                .getName()
                .toLowerCase();
            Integer registeredColor = fluidColorMap.get(fluidKey);
            int color = registeredColor != null ? registeredColor
                : fluid.getFluid()
                    .getColor(fluid);

            RGBColor tint = RGBColor.fromRGB(color);
            // Use the actual fluid texture clipped to the mask shape (no overflow).
            // Fall back to colored mask when the fluid has no still icon registered.
            IItemTexture fluidLayer = fluidIcon != null ? new MaskedBlockItemTexture(iconFluid, fluidIcon, tint)
                : new ItemTexture(s -> iconFluid, s -> tint);
            return new IItemTexture[] { fluidLayer, new ItemTexture(s -> itemIcon, s -> RGBColor.WHITE) };
        }
        if (hasGas(stack) && Mods.Mekanism.isLoaded()) {
            // Drawing the gas icon left gases looking alike in game; a plain colour per gas tells them apart.
            RGBColor tint = RGBColor.fromRGB(CanisterGas.color(this, stack));
            return new IItemTexture[] { new ItemTexture(s -> iconFluid, s -> tint),
                new ItemTexture(s -> itemIcon, s -> RGBColor.WHITE) };
        }
        return new IItemTexture[] { new ItemTexture(s -> itemIcon, s -> RGBColor.WHITE) };
    }

    static boolean isEmpty(ItemStack stack) {
        return stack.stackTagCompound == null
            || !stack.stackTagCompound.hasKey("Fluid") && !stack.stackTagCompound.hasKey(GAS_TAG);
    }

    static boolean hasGas(ItemStack stack) {
        return stack.stackTagCompound != null && stack.stackTagCompound.hasKey(GAS_TAG);
    }

    /** Splits one canister off a stack; the stack keeps the rest. */
    static ItemStack takeOne(ItemStack stack) {
        ItemStack one = stack.copy();
        one.stackSize = 1;
        stack.stackSize--;
        return one;
    }

    /**
     * Fills or drains one canister of the held stack. With more than one held, the changed canister
     * goes to the inventory (or is dropped) and the rest stay in hand.
     *
     * @return what the hand holds afterwards
     */
    static ItemStack changeOne(ItemStack held, EntityPlayer player, java.util.function.Consumer<ItemStack> change) {
        if (held.stackSize <= 1) {
            change.accept(held);
            return held;
        }
        ItemStack one = takeOne(held);
        change.accept(one);
        if (!player.inventory.addItemStackToInventory(one)) player.dropPlayerItemWithRandomChoice(one, false);
        return held;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        // Bucket-like behavior
        MovingObjectPosition mop = this.getMovingObjectPositionFromPlayer(world, player, true);

        if (mop == null || mop.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;

        int x = mop.blockX;
        int y = mop.blockY;
        int z = mop.blockZ;

        if (!world.canMineBlock(player, x, y, z)) return stack;

        FluidStack containerFluid = getFluid(stack);

        if (containerFluid == null || containerFluid.amount < 1000) {
            // Try to pick up fluid
            if (!player.canPlayerEdit(x, y, z, mop.sideHit, stack)) return stack;

            Block block = world.getBlock(x, y, z);
            int meta = world.getBlockMetadata(x, y, z);
            Fluid fluid = fluidOf(block);

            if (fluid == null) return stack;

            boolean isSource;
            if (block instanceof IFluidBlock fluidBlock) {
                isSource = fluidBlock.canDrain(world, x, y, z);
            } else {
                isSource = (meta == 0);
            }

            if (isSource) {
                FluidStack pickedUp = new FluidStack(fluid, 1000);
                if (fillOne(stack, pickedUp, false) == 1000) {
                    world.setBlockToAir(x, y, z);
                    return changeOne(stack, player, one -> fillOne(one, pickedUp, true));
                }
            }
        } else {
            // Try to place fluid
            ForgeDirection dir = ForgeDirection.VALID_DIRECTIONS[mop.sideHit];
            int tx = x + dir.offsetX;
            int ty = y + dir.offsetY;
            int tz = z + dir.offsetZ;

            if (!player.canPlayerEdit(tx, ty, tz, mop.sideHit, stack)) return stack;

            if (this.tryPlaceContainedFluid(world, tx, ty, tz, containerFluid.getFluid())) {
                return changeOne(stack, player, one -> drainOne(one, 1000, true));
            }
        }

        return stack;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(x, y, z);
        ForgeDirection dir = ForgeDirection.VALID_DIRECTIONS[side];
        boolean gasHandler = Mods.Mekanism.isLoaded() && CanisterGas.isGasHandler(tile);

        if (hasGas(stack)) return gasHandler && CanisterGas.use(this, stack, player, world, tile, dir);
        if (tile instanceof IFluidHandler tank && useOnFluidHandler(stack, player, world, tank, handSide(tile, dir))) {
            return true;
        }
        return gasHandler && isEmpty(stack) && CanisterGas.use(this, stack, player, world, tile, dir);
    }

    /** Our ports take a hand-held canister on any face; other handlers get the face that was clicked. */
    static ForgeDirection handSide(TileEntity tile, ForgeDirection clicked) {
        return tile instanceof AbstractFluidPortTE ? ForgeDirection.UNKNOWN : clicked;
    }

    private boolean useOnFluidHandler(ItemStack stack, EntityPlayer player, World world, IFluidHandler tank,
        ForgeDirection dir) {
        FluidStack containerFluid = getFluid(stack);

        if (containerFluid == null || containerFluid.amount < 1000) {
            // Try to fill canister from tank
            FluidStack available = tank.drain(dir, 1000, false);
            if (available == null || available.amount <= 0) return false;

            int filled = fillOne(stack, available, false);
            if (filled <= 0) return false;

            FluidStack taken = tank.drain(dir, filled, true);
            player.inventory.setInventorySlotContents(
                player.inventory.currentItem,
                changeOne(stack, player, one -> fillOne(one, taken, true)));
            world.playSoundAtEntity(player, "game.neutral.swim.splash", 0.5F, 1.0F);
            return true;
        } else {
            // Try to fill tank from canister
            int filled = tank.fill(dir, containerFluid, false);
            if (filled <= 0) return false;

            FluidStack drained = drainOne(stack, filled, false);
            if (drained == null || drained.amount <= 0) return false;

            tank.fill(dir, drained, true);
            player.inventory.setInventorySlotContents(
                player.inventory.currentItem,
                changeOne(stack, player, one -> drainOne(one, drained.amount, true)));
            world.playSoundAtEntity(player, "game.neutral.swim.splash", 0.5F, 1.0F);
            return true;
        }
    }

    /** Forge links water and lava to their still blocks only; a source is the flowing block until it settles. */
    private static Fluid fluidOf(Block block) {
        if (block == Blocks.flowing_water) return FluidRegistry.WATER;
        if (block == Blocks.flowing_lava) return FluidRegistry.LAVA;
        return FluidRegistry.lookupFluidForBlock(block);
    }

    private boolean tryPlaceContainedFluid(World world, int x, int y, int z, Fluid fluid) {
        if (fluid == null || !fluid.canBePlacedInWorld()) return false;

        Material material = world.getBlock(x, y, z)
            .getMaterial();
        boolean isNotSolid = !material.isSolid();

        if (!world.isAirBlock(x, y, z) && !isNotSolid) return false;

        if (!world.isRemote && isNotSolid && !material.isLiquid()) {
            world.func_147480_a(x, y, z, true);
        }

        Block block = fluid.getBlock();
        if ((block == null || block == Blocks.water) && fluid == FluidRegistry.WATER) {
            block = Blocks.flowing_water;
        }
        if ((block == null || block == Blocks.lava) && fluid == FluidRegistry.LAVA) {
            block = Blocks.flowing_lava;
        }

        if (block == null) return false;

        world.setBlock(x, y, z, block, 0, 3);
        return true;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        FluidStack fluid = getFluid(stack);
        if (fluid == null || fluid.getFluid() == null) {
            String gasName = hasGas(stack) && Mods.Mekanism.isLoaded() ? CanisterGas.name(this, stack) : null;
            return gasName == null ? super.getItemStackDisplayName(stack)
                : super.getItemStackDisplayName(stack) + " (" + gasName + ")";
        }

        String fluidName = fluid.getFluid()
            .getLocalizedName(fluid);

        String registryName = FluidRegistry.getFluidName(fluid);
        if (registryName != null && fluidColorMap.containsKey(registryName.toLowerCase())) {
            String locKey = "fluid." + registryName;
            String local = StatCollector.translateToLocal(locKey);
            if (local != null && !local.equals(locKey)) {
                fluidName = local;
            }
        }

        return super.getItemStackDisplayName(stack) + " (" + fluidName + ")";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean advanced) {
        FluidStack fluid = getFluid(stack);
        if (fluid != null && fluid.getFluid() != null) {
            // Display amount
            list.add(String.format("§7%d / %d mB§r", fluid.amount, getCapacity(stack)));

            // Shift for ID
            if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) {
                list.add("§8Fluid ID: " + FluidRegistry.getFluidName(fluid) + "§r");
            } else {
                list.add(StatCollector.translateToLocal("tooltip.holdshift"));
            }
        } else if (hasGas(stack) && Mods.Mekanism.isLoaded()) {
            list.add(String.format("§7%d / %d mB§r", CanisterGas.amount(this, stack), 1000));
            if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) {
                list.add("§8Gas ID: " + CanisterGas.id(this, stack) + "§r");
            } else {
                list.add(StatCollector.translateToLocal("tooltip.holdshift"));
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        // Empty canister
        list.add(new ItemStack(item));

        if (!MachineryConfig.showAllCanisters) return;

        // Filled canisters for all registered fluids (including other mods)
        for (Fluid fluid : FluidRegistry.getRegisteredFluids()
            .values()) {
            ItemStack stack = new ItemStack(item);
            fill(stack, new FluidStack(fluid, 1000), true);
            list.add(stack);
        }
    }

    /* IFluidContainerItem Implementation */

    @Override
    public FluidStack getFluid(ItemStack container) {
        if (container.stackTagCompound == null || !container.stackTagCompound.hasKey("Fluid")) return null;
        return FluidStack.loadFluidStackFromNBT(container.stackTagCompound.getCompoundTag("Fluid"));
    }

    @Override
    public int getCapacity(ItemStack container) {
        return 1000;
    }

    /** Other mods fill through here; a stack would take the fluid once and carry it in every canister. */
    @Override
    public int fill(ItemStack container, FluidStack resource, boolean doFill) {
        if (container.stackSize > 1) return 0;
        return fillOne(container, resource, doFill);
    }

    /** Fills as if the container held one canister. */
    private int fillOne(ItemStack container, FluidStack resource, boolean doFill) {
        if (resource == null || resource.getFluid() == null || resource.amount <= 0) return 0;
        if (hasGas(container)) return 0;

        FluidStack current = getFluid(container);
        if (current != null && !current.isFluidEqual(resource)) return 0;

        int capacity = getCapacity(container);
        int currentAmount = current == null ? 0 : current.amount;
        int toFill = Math.min(resource.amount, capacity - currentAmount);

        if (toFill <= 0) return 0;

        if (doFill) {
            if (container.stackTagCompound == null) {
                container.setTagCompound(new NBTTagCompound());
            }
            if (current == null) {
                current = new FluidStack(resource.getFluid(), toFill);
            } else {
                current.amount += toFill;
            }
            NBTTagCompound fluidTag = new NBTTagCompound();
            current.writeToNBT(fluidTag);
            container.stackTagCompound.setTag("Fluid", fluidTag);
        }
        return toFill;
    }

    /** Like {@link #fill}, a stack is refused: the fluid drained would leave every canister. */
    @Override
    public FluidStack drain(ItemStack container, int maxDrain, boolean doDrain) {
        if (container.stackSize > 1) return null;
        return drainOne(container, maxDrain, doDrain);
    }

    /** Drains as if the container held one canister. */
    FluidStack drainOne(ItemStack container, int maxDrain, boolean doDrain) {
        FluidStack current = getFluid(container);
        if (current == null || maxDrain <= 0) return null;

        int toDrain = Math.min(current.amount, maxDrain);
        FluidStack drained = new FluidStack(current.getFluid(), toDrain);

        if (doDrain) {
            current.amount -= toDrain;
            if (current.amount <= 0) {
                container.stackTagCompound.removeTag("Fluid");
                if (container.stackTagCompound.hasNoTags()) {
                    container.setTagCompound(null);
                }
            } else {
                NBTTagCompound fluidTag = new NBTTagCompound();
                current.writeToNBT(fluidTag);
                container.stackTagCompound.setTag("Fluid", fluidTag);
            }
        }
        return drained;
    }

    /* IGasItem Implementation */

    @Override
    @Optional.Method(modid = "Mekanism")
    public int getRate(ItemStack container) {
        return getMaxGas(container);
    }

    /** Like {@link #fill}, a stack is refused so the gas is not carried in every canister. */
    @Override
    @Optional.Method(modid = "Mekanism")
    public int addGas(ItemStack container, GasStack resource) {
        if (container.stackSize > 1) return 0;
        return addGasToOne(container, resource);
    }

    @Optional.Method(modid = "Mekanism")
    int addGasToOne(ItemStack container, GasStack resource) {
        if (resource == null || resource.getGas() == null || resource.amount <= 0) return 0;
        if (!canReceiveGas(container, resource.getGas())) return 0;

        GasStack current = getGas(container);
        int currentAmount = current == null ? 0 : current.amount;
        int toFill = Math.min(resource.amount, getMaxGas(container) - currentAmount);
        if (toFill <= 0) return 0;

        setGas(container, new GasStack(resource.getGas(), currentAmount + toFill));
        return toFill;
    }

    /** Like {@link #addGas}, a stack is refused. */
    @Override
    @Optional.Method(modid = "Mekanism")
    public GasStack removeGas(ItemStack container, int amount) {
        if (container.stackSize > 1) return null;
        return removeGasFromOne(container, amount);
    }

    @Optional.Method(modid = "Mekanism")
    GasStack removeGasFromOne(ItemStack container, int amount) {
        GasStack current = getGas(container);
        if (current == null || amount <= 0) return null;

        int toDrain = Math.min(current.amount, amount);
        setGas(container, new GasStack(current.getGas(), current.amount - toDrain));
        return new GasStack(current.getGas(), toDrain);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public boolean canReceiveGas(ItemStack container, Gas type) {
        if (container.stackTagCompound != null && container.stackTagCompound.hasKey("Fluid")) return false;
        GasStack current = getGas(container);
        return current == null || current.getGas() == type;
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public boolean canProvideGas(ItemStack container, Gas type) {
        GasStack current = getGas(container);
        return current != null && (type == null || current.getGas() == type);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public GasStack getGas(ItemStack container) {
        if (!hasGas(container)) return null;
        return GasStack.readFromNBT(container.stackTagCompound.getCompoundTag(GAS_TAG));
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public void setGas(ItemStack container, GasStack stack) {
        if (stack == null || stack.amount <= 0) {
            if (container.stackTagCompound == null) return;
            container.stackTagCompound.removeTag(GAS_TAG);
            if (container.stackTagCompound.hasNoTags()) container.setTagCompound(null);
            return;
        }
        if (container.stackTagCompound == null) container.setTagCompound(new NBTTagCompound());
        container.stackTagCompound.setTag(GAS_TAG, stack.write(new NBTTagCompound()));
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public int getMaxGas(ItemStack container) {
        return 1000;
    }
}
