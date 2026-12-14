package chlorine.diymultiblock.common.network;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;

import com.gtnewhorizon.gtnhlib.util.ServerThreadUtil;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.util.MinecraftHelpers;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/** DIY Multiblock!'s network channel. */
public final class PacketHandler {

    /** Channel names are limited to 20 characters. */
    public static final String CHANNEL = Reference.MOD_ID.substring(0, Math.min(Reference.MOD_ID.length(), 20));

    private static SimpleNetworkWrapper wrapper;

    private PacketHandler() {}

    /**
     * Opens the channel and registers the packets, numbering them from 0 in list order.
     * Every registration gets its own handler, so FML never sees one handler twice.
     */
    public static void init(List<Class<? extends PacketBase>> packets) {
        if (wrapper != null) return;
        wrapper = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        int discriminator = 0;
        for (Class<? extends PacketBase> packet : packets) {
            register(packet, discriminator++);
        }
    }

    private static <T extends PacketBase> void register(Class<T> packet, int discriminator) {
        if (MinecraftHelpers.isClientSide()) {
            wrapper.registerMessage(new ClientPacketHandler<T>(), packet, discriminator, Side.CLIENT);
        }
        wrapper.registerMessage(new ServerHandler<T>(), packet, discriminator, Side.SERVER);
    }

    public static void sendToServer(PacketBase packet) {
        wrapper.sendToServer(packet);
    }

    public static void sendTo(PacketBase packet, EntityPlayerMP player) {
        wrapper.sendTo(packet, player);
    }

    public static void sendToAll(PacketBase packet) {
        wrapper.sendToAll(packet);
    }

    /** Sends to players within 64 blocks of the tile. */
    public static void sendToAllAround(PacketBase packet, TileEntity te) {
        wrapper.sendToAllAround(
            packet,
            new NetworkRegistry.TargetPoint(
                te.getWorldObj().provider.dimensionId,
                te.xCoord + 0.5,
                te.yCoord + 0.5,
                te.zCoord + 0.5,
                64));
    }

    private static final class ServerHandler<T extends PacketBase> implements IMessageHandler<T, IMessage> {

        @Override
        public IMessage onMessage(T packet, MessageContext ctx) {
            if (ctx.side == Side.CLIENT) return null;
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (packet.isAsync()) {
                packet.actionServer(player.worldObj, player);
            } else {
                ServerThreadUtil.addScheduledTask(() -> packet.actionServer(player.worldObj, player));
            }
            return null;
        }
    }
}
