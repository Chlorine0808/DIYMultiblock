package chlorine.diymultiblock.common.command;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.event.ClickEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.common.recipe.capture.RecipeDraft;
import chlorine.diymultiblock.util.LangHelpers;

/** Renders a {@link RecipeDraft} as chat lines with clickable edit fields. */
final class RecipeDraftChat {

    private static final String COMMAND = "/diymultiblock recipe ";
    /** Enough to choose from without overflowing a chat line. */
    private static final int MAX_ORE_NAMES = 6;

    private RecipeDraftChat() {}

    static List<IChatComponent> lines(RecipeDraft draft) {
        List<IChatComponent> lines = new ArrayList<>();
        lines.add(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + LangHelpers.localize(
                    "command.diymultiblock.recipe_header",
                    draft.getGroup(),
                    draft.getDuration(),
                    energyText(draft))));
        for (int number = 1; number <= draft.size(); number++) {
            lines.add(entryLine(draft, number));
            IChatComponent ores = oreLine(draft, number);
            if (ores != null) lines.add(ores);
        }
        return lines;
    }

    private static String energyText(RecipeDraft draft) {
        if (draft.getEnergy() == 0) return LangHelpers.localize("command.diymultiblock.recipe_energy_none");
        return LangHelpers.localize(
            draft.isEnergyPerTick() ? "command.diymultiblock.recipe_energy_per_tick"
                : "command.diymultiblock.recipe_energy_total",
            draft.getEnergy());
    }

    private static IChatComponent entryLine(RecipeDraft draft, int number) {
        JsonObject entry = draft.entry(number);
        boolean output = draft.isOutput(number);
        String side = LangHelpers
            .localize(output ? "command.diymultiblock.recipe_out" : "command.diymultiblock.recipe_in");
        IChatComponent line = new ChatComponentText(
            EnumChatFormatting.GRAY + " "
                + number
                + ". "
                + side
                + " "
                + EnumChatFormatting.WHITE
                + describe(entry)
                + marks(draft, number));
        String revision = " " + draft.getRevision() + " ";
        String at = COMMAND + "at ";
        line.appendSibling(
            click(
                "command.diymultiblock.recipe_click_amount",
                EnumChatFormatting.AQUA,
                at + "amount" + revision + number + " "));
        if (output) {
            line.appendSibling(
                click(
                    "command.diymultiblock.recipe_click_chance",
                    EnumChatFormatting.LIGHT_PURPLE,
                    at + "chance" + revision + number + " "));
        } else {
            line.appendSibling(
                click(
                    "command.diymultiblock.recipe_click_catalyst",
                    EnumChatFormatting.GOLD,
                    at + "catalyst" + revision + number));
        }
        if (draft.isItem(number) && draft.getOre(number) == null) {
            line.appendSibling(
                click(
                    "command.diymultiblock.recipe_click_nbt",
                    EnumChatFormatting.GREEN,
                    at + "nbt" + revision + number + " "));
        }
        line.appendSibling(
            click(
                "command.diymultiblock.recipe_click_remove",
                EnumChatFormatting.RED,
                at + "remove" + revision + number));
        return line;
    }

    /** Catalyst, chance and NBT state, after the description. */
    private static String marks(RecipeDraft draft, int number) {
        StringBuilder marks = new StringBuilder();
        if (!draft.isOutput(number) && draft.isCatalyst(number)) {
            marks.append(
                " " + EnumChatFormatting.GOLD + LangHelpers.localize("command.diymultiblock.recipe_mark_catalyst"));
        }
        double chance = draft.getChance(number);
        if (chance < 1) marks.append(" " + EnumChatFormatting.LIGHT_PURPLE + percent(chance));
        if (draft.isItem(number) && draft.getOre(number) == null) {
            if (draft.isNbtUnwritable(number)) {
                marks.append(
                    " " + EnumChatFormatting.RED
                        + LangHelpers.localize("command.diymultiblock.recipe_mark_nbt_unwritable"));
            }
            if (!draft.getNbtMode(number)
                .equals("ignore") || draft.hasCapturedNbt(number)) {
                marks.append(
                    " " + EnumChatFormatting.GREEN
                        + LangHelpers.localize("command.diymultiblock.recipe_mark_nbt", draft.getNbtMode(number)));
            }
        }
        return marks.toString();
    }

    private static String percent(double chance) {
        BigDecimal value = BigDecimal.valueOf(chance * 100)
            .stripTrailingZeros();
        return value.toPlainString() + "%";
    }

    /** Ore names to switch an item input to, or the way back to the item. Null when there is neither. */
    private static IChatComponent oreLine(RecipeDraft draft, int number) {
        if (draft.isOutput(number) || !draft.isItem(number)) return null;
        String at = COMMAND + "at ore " + draft.getRevision() + " " + number;
        IChatComponent line = new ChatComponentText(
            EnumChatFormatting.GRAY + "      " + LangHelpers.localize("command.diymultiblock.recipe_ore_names"));
        if (draft.getOre(number) != null) {
            line.appendSibling(click("command.diymultiblock.recipe_click_ore_undo", EnumChatFormatting.YELLOW, at));
            return line;
        }
        List<String> names = draft.getOreNames(number);
        if (names.isEmpty()) return null;
        for (String name : names.subList(0, Math.min(MAX_ORE_NAMES, names.size()))) {
            ChatComponentText button = new ChatComponentText("[" + name + "]");
            button.setChatStyle(
                new ChatStyle().setColor(EnumChatFormatting.YELLOW)
                    .setChatClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, at + " " + name)));
            line.appendSibling(new ChatComponentText(" "));
            line.appendSibling(button);
        }
        return line;
    }

    /** A button, after a space, that puts the command in the chat field; the player runs it. */
    private static IChatComponent click(String key, EnumChatFormatting color, String command) {
        ChatComponentText text = new ChatComponentText(LangHelpers.localize(key));
        text.setChatStyle(
            new ChatStyle().setColor(color)
                .setChatClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command)));
        ChatComponentText spaced = new ChatComponentText(" ");
        spaced.appendSibling(text);
        return spaced;
    }

    private static String describe(JsonObject entry) {
        String perTick = entry.has("perTick") ? "/t" : "";
        if (entry.has("mana")) return "mana " + entry.get("mana")
            .getAsString() + perTick;
        long amount = entry.has("amount") ? entry.get("amount")
            .getAsLong() : 1;
        String mB = LangHelpers.localize("command.diymultiblock.recipe_fluid_amount", amount) + perTick;
        if (entry.has("fluid")) return entry.get("fluid")
            .getAsString() + " "
            + mB;
        if (entry.has("gas")) return "gas " + entry.get("gas")
            .getAsString() + " " + mB;
        for (String kind : new String[] { "essentia", "vis" }) {
            if (entry.has(kind)) return kind + " "
                + entry.get(kind)
                    .getAsString()
                + " x"
                + amount
                + perTick;
        }
        if (entry.has("ore")) return "ore:" + entry.get("ore")
            .getAsString() + " x" + amount;
        String id = entry.has("item") ? entry.get("item")
            .getAsString() : "?";
        if (entry.has("meta")) id += ":" + entry.get("meta")
            .getAsInt();
        return id + " x" + amount + perTick;
    }
}
