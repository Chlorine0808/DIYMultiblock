package chlorine.okmodular;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import com.gtnewhorizon.gtnhlib.itemrendering.TexturedItemRenderer;

import chlorine.okmodular.client.handler.FluidFogHandler;
import chlorine.okmodular.client.render.ItemPortRenderer;
import chlorine.okmodular.client.render.PortOverlayISBRH;
import chlorine.okmodular.client.render.StructureWandRenderer;
import chlorine.okmodular.client.render.WrenchOverlayRenderer;
import chlorine.okmodular.common.block.AbstractPortBlock;
import chlorine.okmodular.common.block.BlockMachineCasing;
import chlorine.okmodular.common.block.BlockMachineController;
import chlorine.okmodular.common.init.MachineryItems;
import chlorine.okmodular.common.item.ItemFluidCanister;
import chlorine.okmodular.util.Logger;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ruiseki.okcore.init.ModBase;
import ruiseki.okcore.proxy.ClientProxyComponent;

/**
 * Client-side module for Machinery.
 * Handles renderers and other client-only features.
 * Port overlays are rendered via ISBRH for optimal performance.
 */
@SideOnly(Side.CLIENT)
public class MachineryClient extends ClientProxyComponent {

    public MachineryClient() {
        super(new MachineryCommon());
    }

    @Override
    public ModBase getMod() {
        return OKModular.instance;
    }

    @Override
    public void registerRenderers() {
        super.registerRenderers();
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
