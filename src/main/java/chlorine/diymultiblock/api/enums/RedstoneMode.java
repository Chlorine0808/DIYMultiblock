// Adapted from OKCore 26.10.31.1 (https://github.com/Shigure-Ruiseki/OKCore),
// licensed under LGPL-3.0. Modified for DIY Multiblock! on 2026-12-06.
package chlorine.diymultiblock.api.enums;

/**
 * How a tile reacts to redstone. Saves hold the name and the GUI syncs the index, so
 * neither the names nor the order may change.
 */
public enum RedstoneMode {

    ALWAYS_ON,
    HIGH_ON,
    HIGH_OFF,
    ALWAYS_OFF;

    public int getIndex() {
        return ordinal();
    }

    public static boolean isActive(RedstoneMode mode, boolean redstonePowered) {
        return (mode == ALWAYS_ON) || (mode == HIGH_ON && redstonePowered) || (mode == HIGH_OFF && !redstonePowered);
    }

    public static RedstoneMode byIndex(int index) {
        RedstoneMode[] values = RedstoneMode.values();
        if (index < 0 || index >= values.length) return ALWAYS_ON;
        return values[index];
    }

    public static RedstoneMode byName(String name) {
        if (name == null || name.isEmpty()) return ALWAYS_ON;
        for (RedstoneMode type : RedstoneMode.values()) {
            if (type.name()
                .equalsIgnoreCase(name)) {
                return type;
            }
        }
        return ALWAYS_ON;
    }
}
