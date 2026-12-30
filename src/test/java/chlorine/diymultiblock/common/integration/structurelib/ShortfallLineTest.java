package chlorine.diymultiblock.common.integration.structurelib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;

import org.junit.jupiter.api.Test;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentItemName;

/** The server names no item itself: a dedicated server would send the English name (DP4, 2026-12-28). */
class ShortfallLineTest {

    @Test
    void itemsTravelAsStacksForTheClientToName() {
        ItemStack glass = new ItemStack(new Item(), 1, 0);
        ItemStack red = new ItemStack(new Item(), 1, 14);
        Map<ItemStack, Integer> missing = new LinkedHashMap<>();
        missing.put(glass, 1);
        missing.put(red, 2);

        ChatComponentTranslation line = (ChatComponentTranslation) MachineControllerInfoContainer
            .shortfallLine(missing);

        assertEquals("message.machine_blueprint.missing", line.getKey());
        IChatComponent names = (IChatComponent) line.getFormatArgs()[0];
        List<ItemStack> sent = new ArrayList<>();
        StringBuilder rest = new StringBuilder();
        for (Object part : names.getSiblings()) {
            if (part instanceof ChatComponentItemName item) sent.add(item.stack);
            else rest.append(((IChatComponent) part).getUnformattedTextForChat());
        }
        assertEquals(2, sent.size());
        assertSame(glass, sent.get(0));
        assertSame(red, sent.get(1));
        assertEquals(" x1,  x2", rest.toString());
    }
}
