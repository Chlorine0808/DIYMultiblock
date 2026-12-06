package chlorine.diymultiblock.common.network;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.core.tileentity.ISidedIO;
import io.netty.buffer.ByteBuf;

public class PacketToggleSide extends PacketBase {

    public int side;
    public int x, y, z;
    public boolean reverse;

    public PacketToggleSide() {}

    public PacketToggleSide(ISidedIO tile, ForgeDirection side) {
        this(tile, side, false);
    }

    public PacketToggleSide(ISidedIO tile, ForgeDirection side, boolean reverse) {
        this.x = tile.getX();
        this.y = tile.getY();
        this.z = tile.getZ();
        this.side = side.ordinal();
        this.reverse = reverse;
    }

    @Override
    public boolean isAsync() {
        return false;
    }

    @Override
    public void encode(ByteBuf output) {
        output.writeInt(x);
        output.writeInt(y);
        output.writeInt(z);
        output.writeInt(side);
        output.writeBoolean(reverse);
    }

    @Override
    public void decode(ByteBuf input) {
        x = input.readInt();
        y = input.readInt();
        z = input.readInt();
        side = input.readInt();
        reverse = input.readBoolean();
    }

    @Override
    public void actionClient(World world, EntityPlayer player) {}

    @Override
    public void actionServer(World world, EntityPlayerMP player) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof ISidedIO io) {
            io.toggleSide(ForgeDirection.getOrientation(side), reverse);
        }
    }
}
