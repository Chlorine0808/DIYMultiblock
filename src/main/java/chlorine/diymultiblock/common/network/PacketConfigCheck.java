package chlorine.diymultiblock.common.network;

import java.util.Map;
import java.util.TreeMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import chlorine.diymultiblock.client.configcheck.ConfigCheckClient;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/** One part of the server's config list, sent at login and after a reload. */
public class PacketConfigCheck extends PacketBase {

    private int session, index, count;
    private boolean reload;
    private Map<String, Long> entries = new TreeMap<>();

    public PacketConfigCheck() {}

    public PacketConfigCheck(int session, int index, int count, boolean reload, Map<String, Long> entries) {
        this.session = session;
        this.index = index;
        this.count = count;
        this.reload = reload;
        this.entries = entries;
    }

    @Override
    public boolean isAsync() {
        return false;
    }

    @Override
    public void encode(ByteBuf output) {
        ByteBufUtils.writeVarInt(output, session, 5);
        ByteBufUtils.writeVarInt(output, index, 5);
        ByteBufUtils.writeVarInt(output, count, 5);
        output.writeBoolean(reload);
        ByteBufUtils.writeVarInt(output, entries.size(), 5);
        for (Map.Entry<String, Long> e : entries.entrySet()) {
            ByteBufUtils.writeUTF8String(output, e.getKey());
            output.writeLong(e.getValue());
        }
    }

    @Override
    public void decode(ByteBuf input) {
        session = ByteBufUtils.readVarInt(input, 5);
        index = ByteBufUtils.readVarInt(input, 5);
        count = ByteBufUtils.readVarInt(input, 5);
        reload = input.readBoolean();
        int n = ByteBufUtils.readVarInt(input, 5);
        entries = new TreeMap<>();
        for (int i = 0; i < n; i++) {
            String path = ByteBufUtils.readUTF8String(input);
            entries.put(path, input.readLong());
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void actionClient(World world, EntityPlayer player) {
        ConfigCheckClient.receive(session, index, count, reload, entries);
    }

    @Override
    public void actionServer(World world, EntityPlayerMP player) {}
}
