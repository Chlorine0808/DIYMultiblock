package chlorine.diymultiblock.util;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import chlorine.diymultiblock.api.text.LangText;

/** Puts a {@link LangText} into words in the language this side has loaded. */
public final class GameTranslator implements LangText.Translator {

    public static final GameTranslator INSTANCE = new GameTranslator();

    private GameTranslator() {}

    /** Shorthand for {@code text.resolve(INSTANCE)}; null stays null. */
    public static String resolve(LangText text) {
        return text == null ? null : text.resolve(INSTANCE);
    }

    @Override
    public String translate(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }

    @Override
    public String itemName(String id, int meta) {
        try {
            Item item = (Item) Item.itemRegistry.getObject(id);
            if (item == null) {
                Block block = (Block) Block.blockRegistry.getObject(id);
                if (block != null && block != Blocks.air) {
                    item = Item.getItemFromBlock(block);
                    if (item == null) return block.getLocalizedName();
                }
            }
            if (item == null) return id;
            return new ItemStack(item, 1, meta).getDisplayName();
        } catch (RuntimeException e) {
            // A display name that throws outside its own context; the id still says what it is.
            return id;
        }
    }
}
