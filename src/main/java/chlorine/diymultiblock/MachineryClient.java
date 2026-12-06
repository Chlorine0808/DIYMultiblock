package chlorine.diymultiblock;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import com.gtnewhorizon.gtnhlib.itemrendering.TexturedItemRenderer;

import chlorine.diymultiblock.client.handler.FluidFogHandler;
import chlorine.diymultiblock.client.render.ItemPortRenderer;
import chlorine.diymultiblock.client.render.PortOverlayISBRH;
import chlorine.diymultiblock.client.render.StructureWandRenderer;
import chlorine.diymultiblock.client.render.WrenchOverlayRenderer;
import chlorine.diymultiblock.common.block.AbstractPortBlock;
import chlorine.diymultiblock.common.block.BlockMachineCasing;
import chlorine.diymultiblock.common.block.BlockMachineController;
import chlorine.diymultiblock.common.init.MachineryItems;
import chlorine.diymultiblock.common.item.ItemFluidCanister;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Client-side module for Machinery.
 * Handles renderers and other client-only features.
 * Port overlays are rendered via ISBRH for optimal performance.
 */
@SideOnly(Side.CLIENT)
public class MachineryClient extends MachineryCommon {

    @Override
    public void registerRenderers() {
        AbstractPortBlock.portRendererId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(PortOverlayISBRH.INSTANCE);
        Logger.info("MachineryClient: Registered PortOverlayISBRH with ID " + AbstractPortBlock.portRendererId);
        TexturedItemRenderer.register((ItemFluidCanister) MachineryItems.FLUID_CANISTER.getItem());

        for (Object obj : Block.blockRegistry) {
            Block block = (Block) obj;
            if (block instanceof AbstractPortBlock<?> || block instanceof BlockMachineController
                || block instanceof BlockMachineCasing) {
                Item item = Item.getItemFromBlock(block);
                if (item != null) {
                    MinecraftForgeClient.registerItemRenderer(item, new ItemPortRenderer());
                }
            }
        }
    }

    @Override
    public void registerEventHooks() {
        super.registerEventHooks();
        MinecraftForge.EVENT_BUS.register(new FluidFogHandler());
        MinecraftForge.EVENT_BUS.register(new StructureWandRenderer());
        MinecraftForge.EVENT_BUS.register(new WrenchOverlayRenderer());
    }
}
