package chlorine.diymultiblock.common.network;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/** Shows a message above the hotbar; 1.7.10 has no action bar chat type. */
public class PacketActionBar extends PacketBase {

    private IChatComponent message;

    public PacketActionBar() {}

    public PacketActionBar(IChatComponent message) {
        this.message = message;
    }

    IChatComponent message() {
        return message;
    }

    @Override
    public boolean isAsync() {
        return false;
    }

    @Override
    public void encode(ByteBuf output) {
        ByteBufUtils.writeUTF8String(output, IChatComponent.Serializer.func_150696_a(message));
    }

    @Override
    public void decode(ByteBuf input) {
        message = IChatComponent.Serializer.func_150699_a(ByteBufUtils.readUTF8String(input));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void actionClient(World world, EntityPlayer player) {
        if (message != null) Minecraft.getMinecraft().ingameGUI.func_110326_a(message.getFormattedText(), false);
    }

    @Override
    public void actionServer(World world, EntityPlayerMP player) {}
}
