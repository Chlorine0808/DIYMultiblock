package chlorine.diymultiblock.common.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;

// /dmb nbt hand save: the file is named after the item and numbered, and says what was held.
class HeldNbtFileTest {

    @TempDir
    Path dir;

    @Test
    void theBaseNameIsTheRegistryNameMadeSafeForAFile() {
        assertEquals("minecraft_diamond_sword", HeldNbtFile.baseName("minecraft:diamond_sword", 0));
        assertEquals("Thaumcraft_ItemWispEssence_3", HeldNbtFile.baseName("Thaumcraft:ItemWispEssence", 3));
        assertEquals("mod_odd_name_", HeldNbtFile.baseName("mod:odd name?", 0));
    }

    @Test
    void theNumberCountsUpPastFilesAlreadyThere() throws IOException {
        File folder = dir.toFile();
        assertEquals(
            "book_1.json",
            HeldNbtFile.nextFree(folder, "book")
                .getName());

        Files.createFile(dir.resolve("book_1.json"));
        Files.createFile(dir.resolve("book_3.json"));

        assertEquals(
            "book_2.json",
            HeldNbtFile.nextFree(folder, "book")
                .getName());
    }

    @Test
    void theContentNamesTheItemInRecipeSpelling() {
        JsonObject json = HeldNbtFile.content("minecraft:enchanted_book", 0, 2, "{StoredEnchantments:[]}");

        assertEquals(
            "minecraft:enchanted_book:0",
            json.get("item")
                .getAsString());
        assertEquals(
            2,
            json.get("count")
                .getAsInt());
        assertEquals(
            "{StoredEnchantments:[]}",
            json.get("nbt")
                .getAsString());
    }

    @Test
    void theChatShowsThePathFromTheGameFolder() {
        assertEquals("config/diymultiblock/nbt/book_1.json", HeldNbtFile.shownPath("book_1.json"));
    }
}
