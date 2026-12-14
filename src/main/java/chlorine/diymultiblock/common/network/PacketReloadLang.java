package chlorine.diymultiblock.common.network;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import chlorine.diymultiblock.client.lang.PackLangClient;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/** Tells clients to read config/diymultiblock/lang/ again after /dmb reload. */
public class PacketReloadLang extends PacketBase {

    public PacketReloadLang() {}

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
        PackLangClient.reload();
    }

    @Override
    public void actionServer(World world, EntityPlayerMP player) {}
}
