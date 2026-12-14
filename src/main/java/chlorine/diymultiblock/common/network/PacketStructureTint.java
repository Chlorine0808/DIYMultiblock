package chlorine.diymultiblock.common.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import chlorine.diymultiblock.common.tile.StructureTintCache;
import chlorine.diymultiblock.util.Logger;
import io.netty.buffer.ByteBuf;

/**
 * Packet to synchronize structure tint colors from server to client.
 * Sent when a structure is formed (to set color) or unformed (to clear color).
 * <p>
 * Wire format: dimensionId, color, clear, count, then x, y, z per position.
 * <p>
 * <b>{@link #decode} checks the buffer before reading it.</b> Bytes from some other
 * packet once arrived here under this discriminator (P19). With OKCore's reflective
 * codec that threw on every join and filled the log; a garbage count could also have
 * become a huge allocation. Bytes that cannot be one of these packets are dropped,
 * once with a warning, and the fields are left alone.
 */
public class PacketStructureTint extends PacketBase {

    /** dimensionId(4) + color(4) + clear(1). */
    private static final int SCALAR_BYTES = 9;

    /** Smallest a real one can be: the scalars plus a count of zero. */
    private static final int MIN_WIRE_BYTES = SCALAR_BYTES + 4;

    /** x, y and z of one position. */
    private static final int POSITION_BYTES = 12;

    /** Logged once per session. The point is to notice it, not to count it. */
    private static boolean warnedAboutForeignBytes = false;

    private int dimensionId;

    private int color;

    private boolean clear;

    private List<ChunkCoordinates> positions;

    public PacketStructureTint() {
        this.positions = new ArrayList<>();
    }

    /**
     * Create a packet to set tint color for positions.
     */
    public PacketStructureTint(int dimensionId, int color, List<ChunkCoordinates> positions) {
        this.dimensionId = dimensionId;
        this.color = color;
        this.clear = false;
        this.positions = new ArrayList<>(positions);
    }

    /**
     * Create a packet to clear tint color for positions.
     */
    public static PacketStructureTint createClear(int dimensionId, List<ChunkCoordinates> positions) {
        PacketStructureTint packet = new PacketStructureTint();
        packet.dimensionId = dimensionId;
        packet.color = 0;
        packet.clear = true;
        packet.positions = new ArrayList<>(positions);
        return packet;
    }

    @Override
    public boolean isAsync() {
        return false;
    }

    @Override
    public void encode(ByteBuf output) {
        output.writeInt(dimensionId);
        output.writeInt(color);
        output.writeBoolean(clear);
        output.writeInt(positions.size());
        for (ChunkCoordinates pos : positions) {
            output.writeInt(pos.posX);
            output.writeInt(pos.posY);
            output.writeInt(pos.posZ);
        }
    }

    @Override
    public void decode(ByteBuf input) {
        int available = input.readableBytes();
        if (available < MIN_WIRE_BYTES) {
            drop(available, "too short to be one of these");
            return;
        }

        // Absolute get: looks at the count without moving the reader. Safe because the
        // check above puts bytes 0..12 inside what was written.
        int count = input.getInt(input.readerIndex() + SCALAR_BYTES);
        if (count < 0 || (long) count * POSITION_BYTES > available - MIN_WIRE_BYTES) {
            drop(available, "count " + count + " cannot fit");
            return;
        }

        dimensionId = input.readInt();
        color = input.readInt();
        clear = input.readBoolean();
        input.readInt();
        List<ChunkCoordinates> read = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            read.add(new ChunkCoordinates(input.readInt(), input.readInt(), input.readInt()));
        }
        positions = read;
    }

    /**
     * Leaves the fields alone. Writing a half-read value would be worse than dropping:
     * the client would render a tint it was never sent, and keep it until the next
     * legitimate packet.
     */
    private static void drop(int readableBytes, String why) {
        if (warnedAboutForeignBytes) return;
        warnedAboutForeignBytes = true;
        Logger.warn(
            "Dropped {} bytes handed to PacketStructureTint ({}). Something else is arriving on this"
                + " channel under this packet's discriminator; further occurrences are not logged.",
            readableBytes,
            why);
    }

    @Override
    public void actionClient(World world, EntityPlayer player) {
        if (world == null || world.provider.dimensionId != dimensionId) {
            return;
        }

        if (clear) {
            // Clear colors and trigger re-render
            StructureTintCache.clearAll(world, positions);
        } else {
            // Set colors
            for (ChunkCoordinates pos : positions) {
                StructureTintCache.put(world, pos.posX, pos.posY, pos.posZ, color);
            }
        }

        // Trigger block re-renders
        for (ChunkCoordinates pos : positions) {
            world.markBlockForUpdate(pos.posX, pos.posY, pos.posZ);
        }
    }

    @Override
    public void actionServer(World world, EntityPlayerMP player) {

    }
}
