package chlorine.diymultiblock.common.item;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.client.render.GasColor;
import chlorine.diymultiblock.common.tile.gas.AbstractGasPortTE;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;

/** The canister's Mekanism side: clicks on gas handlers and how a gas looks. Loaded only when Mekanism is. */
final class CanisterGas {

    private CanisterGas() {}

    /** Our ports take a hand-held canister on any face; other handlers get the face that was clicked. */
    static ForgeDirection handSide(TileEntity tile, ForgeDirection clicked) {
        return tile instanceof AbstractGasPortTE ? ForgeDirection.UNKNOWN : clicked;
    }

    static boolean isGasHandler(TileEntity tile) {
        return tile instanceof IGasHandler;
    }

    /** Fills an empty canister from the handler, or empties a gas canister into it. */
    static boolean use(ItemFluidCanister canister, ItemStack stack, EntityPlayer player, World world, TileEntity tile,
        ForgeDirection clicked) {
        IGasHandler handler = (IGasHandler) tile;
        ForgeDirection side = handSide(tile, clicked);
        GasStack held = canister.getGas(stack);

        if (held == null) {
            GasStack available = handler.drawGas(side, canister.getMaxGas(stack), false);
            if (available == null || available.amount <= 0 || !handler.canDrawGas(side, available.getGas())) {
                return false;
            }
            GasStack taken = handler.drawGas(side, available.amount, true);
            if (taken == null || taken.amount <= 0) return false;
            player.inventory.setInventorySlotContents(
                player.inventory.currentItem,
                ItemFluidCanister.changeOne(stack, player, one -> canister.addGasToOne(one, taken)));
        } else {
            if (!handler.canReceiveGas(side, held.getGas())) return false;
            int accepted = handler.receiveGas(side, held, true);
            if (accepted <= 0) return false;
            player.inventory.setInventorySlotContents(
                player.inventory.currentItem,
                ItemFluidCanister.changeOne(stack, player, one -> canister.removeGasFromOne(one, accepted)));
        }
        world.playSoundAtEntity(player, "random.fizz", 0.4F, 1.4F);
        return true;
    }

    /** Gas name to the colour its canister is drawn in; worked out once per gas. */
    private static final Map<String, Integer> COLORS = new HashMap<>();

    /** The held gas's colour, or white when it holds none. */
    @SideOnly(Side.CLIENT)
    static int color(ItemFluidCanister canister, ItemStack stack) {
        GasStack held = canister.getGas(stack);
        if (held == null || held.getGas() == null) return 0xFFFFFF;
        Gas gas = held.getGas();
        return COLORS.computeIfAbsent(
            gas.getName(),
            name -> GasColor.pick(
                gas.hasFluid() ? gas.getFluid()
                    .getColor() : 0xFFFFFF,
                iconColor(gas.getIcon()),
                name));
    }

    /** The average colour of a block-atlas icon's PNG; the atlas drops its pixels once stitched. */
    @SideOnly(Side.CLIENT)
    private static int iconColor(IIcon icon) {
        if (icon == null || icon.getIconName() == null) return GasColor.NONE;
        ResourceLocation name = new ResourceLocation(icon.getIconName());
        ResourceLocation file = new ResourceLocation(
            name.getResourceDomain(),
            "textures/blocks/" + name.getResourcePath() + ".png");
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(file)
            .getInputStream()) {
            BufferedImage image = ImageIO.read(in);
            if (image == null) return GasColor.NONE;
            // An animated icon stacks its frames downwards; the first square is enough.
            int size = Math.min(image.getWidth(), image.getHeight());
            return GasColor.average(image.getRGB(0, 0, size, size, null, 0, size));
        } catch (IOException | RuntimeException e) {
            return GasColor.NONE;
        }
    }

    /** The held gas's name, or null when it holds none. */
    static String name(ItemFluidCanister canister, ItemStack stack) {
        GasStack gas = canister.getGas(stack);
        return gas == null || gas.getGas() == null ? null
            : gas.getGas()
                .getLocalizedName();
    }

    static int amount(ItemFluidCanister canister, ItemStack stack) {
        GasStack gas = canister.getGas(stack);
        return gas == null ? 0 : gas.amount;
    }

    static String id(ItemFluidCanister canister, ItemStack stack) {
        GasStack gas = canister.getGas(stack);
        return gas == null || gas.getGas() == null ? null
            : gas.getGas()
                .getName();
    }
}
