package chlorine.diymultiblock.common.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * The hand-written wire format of each packet.
 *
 * Sizes are written as literals on purpose: computing them from the encoder would test
 * nothing. Each count is spelled out next to it.
 *
 * PacketStructureTint keeps the guard it got for P19: bytes that cannot be one of these
 * packets are dropped without throwing and without touching the fields. With OKCore's
 * reflective codec, a 12-byte packet read as a tint threw on every join and filled the log.
 */
@DisplayName("Packet wire format")
public class PacketWireFormatTest {

    private static ByteBuf encode(PacketBase packet) {
        ByteBuf buf = Unpooled.buffer();
        packet.encode(buf);
        return buf;
    }

    private static Object get(Object target, String name) {
        try {
            Field field = target.getClass()
                .getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("cannot read field " + name, e);
        }
    }

    // ========== PacketToggleSide ==========

    private static PacketToggleSide toggle(int x, int y, int z, int side, boolean reverse) {
        PacketToggleSide packet = new PacketToggleSide();
        packet.x = x;
        packet.y = y;
        packet.z = z;
        packet.side = side;
        packet.reverse = reverse;
        return packet;
    }

    @Test
    @DisplayName("PacketToggleSide is 17 bytes")
    void toggle_side_size() {
        // x(4) + y(4) + z(4) + side(4) + reverse(1)
        assertEquals(17, encode(toggle(1, 2, 3, 4, true)).readableBytes());
    }

    @Test
    @DisplayName("PacketToggleSide round-trips")
    void toggle_side_round_trips() {
        PacketToggleSide read = new PacketToggleSide();
        read.decode(encode(toggle(-120, 64, 3000, 5, true)));

        assertEquals(-120, read.x);
        assertEquals(64, read.y);
        assertEquals(3000, read.z);
        assertEquals(5, read.side);
        assertTrue(read.reverse);
    }

    // ========== PacketReloadNEI ==========

    @Test
    @DisplayName("PacketReloadNEI carries nothing")
    void reload_nei_is_empty() {
        assertEquals(0, encode(new PacketReloadNEI()).readableBytes());
    }

    // ========== PacketStructureTint ==========

    private static final List<ChunkCoordinates> TWO = Arrays
        .asList(new ChunkCoordinates(1, 2, 3), new ChunkCoordinates(-4, 250, 6));

    @Test
    @DisplayName("PacketStructureTint is 13 bytes when empty and 12 more per position")
    void structure_tint_size() {
        // dimensionId(4) + color(4) + clear(1) + count(4), then x, y, z (4 each) per position
        assertEquals(13, encode(new PacketStructureTint(0, 0, Collections.emptyList())).readableBytes());
        assertEquals(37, encode(new PacketStructureTint(0, 0, TWO)).readableBytes());
    }

    @Test
    @DisplayName("PacketStructureTint round-trips a tint")
    void structure_tint_round_trips() {
        PacketStructureTint read = new PacketStructureTint();
        read.decode(encode(new PacketStructureTint(-1, 0xABCDEF, TWO)));

        assertEquals(-1, get(read, "dimensionId"));
        assertEquals(0xABCDEF, get(read, "color"));
        assertEquals(false, get(read, "clear"));
        assertEquals(TWO, get(read, "positions"));
    }

    @Test
    @DisplayName("PacketStructureTint round-trips a clear")
    void structure_tint_round_trips_clear() {
        PacketStructureTint read = new PacketStructureTint();
        read.decode(encode(PacketStructureTint.createClear(7, TWO)));

        assertEquals(7, get(read, "dimensionId"));
        assertEquals(true, get(read, "clear"));
        assertEquals(TWO, get(read, "positions"));
    }

    @ParameterizedTest(name = "{0} bytes")
    @ValueSource(ints = { 0, 1, 9, 12 })
    @DisplayName("bytes too short to be a tint are dropped and leave the fields alone")
    void structure_tint_drops_short_buffers(int size) {
        ByteBuf wire = Unpooled.buffer();
        for (int i = 0; i < size; i++) wire.writeByte(0x7F);

        PacketStructureTint victim = new PacketStructureTint();
        victim.decode(wire);

        assertEquals(0, get(victim, "dimensionId"));
        assertEquals(0, get(victim, "color"));
        assertEquals(false, get(victim, "clear"));
        assertEquals(Collections.emptyList(), get(victim, "positions"));
    }

    @ParameterizedTest(name = "count {0}")
    @ValueSource(ints = { -1, 1, 3, Integer.MAX_VALUE })
    @DisplayName("a count the bytes cannot hold is dropped without allocating it")
    void structure_tint_drops_implausible_counts(int count) {
        // Eight bytes follow the count: not enough for even one position (12 bytes).
        ByteBuf wire = Unpooled.buffer();
        wire.writeInt(0);
        wire.writeInt(0xFFFFFF);
        wire.writeBoolean(false);
        wire.writeInt(count);
        wire.writeInt(1);
        wire.writeInt(2);

        PacketStructureTint victim = new PacketStructureTint();
        victim.decode(wire);

        assertEquals(0, get(victim, "color"));
        assertTrue(((List<?>) get(victim, "positions")).isEmpty());
    }

    @Test
    @DisplayName("the smallest legitimate tint (13 bytes) decodes")
    void structure_tint_minimum_decodes() {
        ByteBuf wire = encode(new PacketStructureTint(3, 0x123456, Collections.emptyList()));
        PacketStructureTint read = new PacketStructureTint();
        read.decode(wire);

        assertEquals(3, get(read, "dimensionId"));
        assertEquals(0x123456, get(read, "color"));
        assertFalse(wire.isReadable());
    }

    // ========== PacketActionBar ==========

    @Test
    @DisplayName("an action bar message keeps its translation key and arguments")
    void action_bar_round_trips_a_translation() {
        ChatComponentTranslation sent = new ChatComponentTranslation(
            "chat.diymultiblock.port_painter_no_dye",
            new ChatComponentTranslation("gui.port_color.RED"));

        PacketActionBar read = new PacketActionBar();
        read.decode(encode(new PacketActionBar(sent)));

        ChatComponentTranslation message = (ChatComponentTranslation) read.message();
        assertEquals("chat.diymultiblock.port_painter_no_dye", message.getKey());
        assertEquals("gui.port_color.RED", ((ChatComponentTranslation) message.getFormatArgs()[0]).getKey());
    }
}
