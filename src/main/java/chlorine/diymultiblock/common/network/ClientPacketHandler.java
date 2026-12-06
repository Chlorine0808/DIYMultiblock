package chlorine.diymultiblock.common.network;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Runs a packet's client action, on the main thread unless the packet is async. */
@SideOnly(Side.CLIENT)
final class ClientPacketHandler<T extends PacketBase> implements IMessageHandler<T, IMessage> {

    @Override
    public IMessage onMessage(T packet, MessageContext ctx) {
        Minecraft mc = Minecraft.getMinecraft();
        if (packet.isAsync()) {
            packet.actionClient(mc.theWorld, mc.thePlayer);
        } else {
            mc.func_152344_a(() -> packet.actionClient(mc.theWorld, mc.thePlayer));
        }
        return null;
    }
}
