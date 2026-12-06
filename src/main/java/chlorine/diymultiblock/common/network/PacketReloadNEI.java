package chlorine.diymultiblock.common.network;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import chlorine.diymultiblock.client.nei.NEIConfig;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/**
 * Packet to trigger NEI recipe reload on the client side.
 */
public class PacketReloadNEI extends PacketBase {

    public PacketReloadNEI() {}

    @Override
    public boolean isAsync() {
        return false;
    }

    @Override
    public void encode(ByteBuf output) {}

    @Override
    public void decode(ByteBuf input) {}

    @Override
    @SideOnly(Side.CLIENT)
    public void actionClient(World world, EntityPlayer player) {
        NEIConfig.reloadModularMachineryRecipes();
    }

    @Override
    public void actionServer(World world, EntityPlayerMP player) {}
}
