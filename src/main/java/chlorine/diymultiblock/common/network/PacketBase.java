package chlorine.diymultiblock.common.network;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/** A packet on DIY Multiblock!'s channel. Each one writes and reads its own bytes. */
public abstract class PacketBase implements IMessage {

    /** True to run the action on the network thread instead of the main thread. */
    public abstract boolean isAsync();

    public abstract void encode(ByteBuf output);

    public abstract void decode(ByteBuf input);

    @SideOnly(Side.CLIENT)
    public abstract void actionClient(World world, EntityPlayer player);

    public abstract void actionServer(World world, EntityPlayerMP player);

    @Override
    public final void fromBytes(ByteBuf source) {
        decode(source);
    }

    @Override
    public final void toBytes(ByteBuf target) {
        encode(target);
    }
}
