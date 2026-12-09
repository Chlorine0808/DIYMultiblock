package chlorine.diymultiblock.common.scan;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.recipe.expression.ExpressionRegistry;
import chlorine.diymultiblock.util.LangHelpers;

/** Reads the environment where a player stands, tells them in chat and keeps it for {@code /dmb scan save}. */
public final class EnvironmentScan {

    public static final String SAVE_COMMAND = "/dmb scan save";
    private static final int CHAT_WIDTH = 50;
    private static final Map<UUID, List<String>> LAST = new ConcurrentHashMap<>();

    private EnvironmentScan() {}

    public static void scan(EntityPlayer player) {
        World world = player.worldObj;
        int x = MathHelper.floor_double(player.posX);
        int y = MathHelper.floor_double(player.boundingBox.minY);
        int z = MathHelper.floor_double(player.posZ);
        ConditionContext context = new ConditionContext(world, x, y, z);
        List<String> entries = EnvironmentReport.entries(
            ExpressionRegistry.environmentNames(),
            name -> ExpressionRegistry.getVariable(name)
                .evaluate(context));
        LAST.put(player.getUniqueID(), entries);

        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        player.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.GREEN + "["
                    + Reference.MOD_NAME
                    + "] "
                    + LangHelpers.localize("chat.diymultiblock.scanner.environment", x, y, z)));
        player.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.AQUA
                    + LangHelpers.localize("chat.diymultiblock.scanner.biome", biome.biomeName, biome.biomeID)));
        for (String line : EnvironmentReport.pack(entries, CHAT_WIDTH)) {
            player.addChatMessage(new ChatComponentText(EnumChatFormatting.GRAY + line));
        }
        ChatComponentText save = new ChatComponentText(LangHelpers.localize("chat.diymultiblock.scanner.save"));
        save.setChatStyle(
            new ChatStyle().setColor(EnumChatFormatting.YELLOW)
                .setChatClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, SAVE_COMMAND)));
        player.addChatMessage(save);
    }

    /** The player's last scan, or null when there is none since the server started. */
    public static List<String> last(EntityPlayer player) {
        return LAST.get(player.getUniqueID());
    }
}
