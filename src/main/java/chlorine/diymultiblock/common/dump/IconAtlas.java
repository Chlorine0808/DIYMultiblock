package chlorine.diymultiblock.common.dump;

/** Cell layout of icons.png and the ID rule of icons.json. */
public final class IconAtlas {

    public static final int SIZE = 32;
    public static final int COLUMNS = 64;

    private IconAtlas() {}

    public static int x(int index) {
        return (index % COLUMNS) * SIZE;
    }

    public static int y(int index) {
        return (index / COLUMNS) * SIZE;
    }

    public static int rows(int count) {
        return (count + COLUMNS - 1) / COLUMNS;
    }

    /** "modid:name" for meta 0, "modid:name:meta" otherwise, the way the editor keys items. */
    public static String id(String registryName, int meta) {
        return meta == 0 ? registryName : registryName + ":" + meta;
    }

    /** "#kind:name" for a fluid, gas or aspect; '#' never appears in an item's registry name. */
    public static String kindId(String kind, String name) {
        return "#" + kind + ":" + name;
    }
}
