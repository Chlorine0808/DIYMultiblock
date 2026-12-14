package chlorine.diymultiblock;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;

import chlorine.diymultiblock.common.handler.FluidPhysicsHandler;
import chlorine.diymultiblock.common.network.PacketActionBar;
import chlorine.diymultiblock.common.network.PacketBase;
import chlorine.diymultiblock.common.network.PacketConfigCheck;
import chlorine.diymultiblock.common.network.PacketHandler;
import chlorine.diymultiblock.common.network.PacketReloadLang;
import chlorine.diymultiblock.common.network.PacketReloadNEI;
import chlorine.diymultiblock.common.network.PacketStructureTint;
import chlorine.diymultiblock.common.network.PacketToggleSide;

/**
 * The server-side proxy. {@link MachineryClient} extends it on the client.
 */
public class MachineryCommon {

    /**
     * Every packet class this mod puts on its own channel.
     * <p>
     * <b>Sending a packet that is not in this list does nothing.</b> FML resolves the
     * wire discriminator from the class, and an unregistered class has none, so the
     * send fails inside the channel pipeline rather than at the call site. Nothing
     * links sending to registering at compile time, which is why this list is a named
     * constant: {@code PacketRegistrationCoverageTest} checks it against the packet
     * classes that actually exist.
     * <p>
     * Position in the list decides the discriminator, and nothing persists
     * discriminators, so reordering is harmless. Append at the end anyway - it keeps
     * the existing numbers still and makes a diff say only what was added.
     */
    public static final List<Class<? extends PacketBase>> PACKETS = Collections.unmodifiableList(
        Arrays.asList(
            PacketStructureTint.class,
            PacketReloadNEI.class,
            // The wrench's per-side IO toggle; unregistered, it never reaches the server.
            PacketToggleSide.class,
            PacketActionBar.class,
            PacketReloadLang.class,
            // The server's config list; a client whose own differs leaves at login.
            PacketConfigCheck.class));

    /** Called in init, after {@link #registerRenderers}. */
    public void registerPacketHandlers() {
        PacketHandler.init(PACKETS);
    }

    /** Called in preInit, after the module's preInit. */
    public void registerEventHooks() {
        MinecraftForge.EVENT_BUS.register(new FluidPhysicsHandler());
    }

    /** Called in init, after the module's init. Nothing to render on the server. */
    public void registerRenderers() {}

    /** Starts /dmb dump icons for this player; false when this side cannot render icons for them. */
    public boolean startIconDump(EntityPlayer player) {
        return false;
    }
}
