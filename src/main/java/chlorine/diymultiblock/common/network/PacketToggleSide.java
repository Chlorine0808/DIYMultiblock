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

    /** Reach a legitimate wrench click never exceeds; a forged packet can. */
    static final double MAX_DISTANCE = 8.0;

    /** Pure part of the check, so it can be tested without a world. */
    static boolean isPlausible(int side, double distanceSq) {
        return side >= 0 && side < 6 && distanceSq <= MAX_DISTANCE * MAX_DISTANCE;
    }

    @Override
    public void actionServer(World world, EntityPlayerMP player) {
        // blockExists first: getTileEntity on an unloaded position would load or generate the chunk.
        if (!world.blockExists(x, y, z)) return;
        double dx = player.posX - (x + 0.5), dy = player.posY - (y + 0.5), dz = player.posZ - (z + 0.5);
        if (!isPlausible(side, dx * dx + dy * dy + dz * dz)) return;
        if (!player.canPlayerEdit(x, y, z, side, null)) return;
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof ISidedIO io) {
            io.toggleSide(ForgeDirection.getOrientation(side), reverse);
        }
    }
}
