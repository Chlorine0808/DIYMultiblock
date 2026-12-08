package chlorine.diymultiblock.common.fluid;

import lombok.Getter;

/**
 * Material definitions for various fluids and gases.
 *
 * density : positive → heavier than air → flows DOWN
 * negative → lighter than air → flows UP (water = 1000)
 * viscosity : Forge fluid viscosity. Affects tick rate (higher = slower flow).
 * Water = 1000, lava = 6000.
 * quanta : How many blocks the fluid spreads horizontally (quantaPerBlock).
 * Water = 8, lava = 4.
 * drag : Velocity multiplied by (1 - drag) per tick while inside.
 * 0.0 = no resistance, 1.0 = instant stop.
 */
public enum EnumFluidMaterial {

    // -------------------------------------------------------------------------
    // Noble Gases
    // He(0.164), Ne(0.90) < air(1.225) → UP
    // Ar(1.78), Kr(3.75), Xe(5.9), Rn(9.7), Og(predicted ~40) > air → DOWN
    // -------------------------------------------------------------------------
    // name color density temp gas visc quanta drag
    HELIUM("helium", 0xf5ffa6, -1000, 300, true, 200, 8, 0.01f),
    NEON("neon", 0x11e8f7, -300, 300, true, 250, 8, 0.02f),
    ARGON("argon", 0xe1f731, 300, 300, true, 300, 7, 0.03f),
    KRYPTON("krypton", 0xd66f09, 600, 300, true, 350, 7, 0.04f),
    XENON("xenon", 0x3029f2, 900, 300, true, 400, 6, 0.05f),
    RADON("radon", 0xff26d4, 1500, 300, true, 500, 6, 0.05f),
    OGANESSON("oganesson", 0x0d0085, 2000, 300, true, 600, 4, 0.06f),

    // -------------------------------------------------------------------------
    // Halogens
    // F2(1.70), Cl2(3.21) > air → DOWN (gases)
    // Br2: liquid (3120 kg/m³), I2: solid (~4930 kg/m³), At/Ts: solid (estimated)
    // -------------------------------------------------------------------------
    FLUORINE("fluorine", 0x5ccbed, 200, 300, true, 300, 8, 0.03f),
    CHLORINE("chlorine", 0x265a5a, 800, 300, true, 400, 6, 0.05f),
    BROMINE("bromine", 0x472216, 3000, 300, false, 2000, 6, 0.65f),
    IODINE("iodine", 0x1e0d45, 4000, 300, false, 4000, 4, 0.70f),
    ASTATINE("astatine", 0x4a871e, 6000, 300, false, 5000, 3, 0.75f),
    TENNESSINE("tennessine", 0xab9715, 7000, 300, false, 6000, 3, 0.80f),

    // -------------------------------------------------------------------------
    // Industrial gases
    // H2(0.09), steam(~0.8) < air → UP
    // O2(1.43), N2(1.25), CO2(1.98) > air → DOWN
    // -------------------------------------------------------------------------
    HYDROGEN("hydrogen", 0xb56d92, -1200, 300, true, 100, 8, 0.01f),
    OXYGEN("oxygen", 0x2f5f77, 150, 300, true, 250, 8, 0.02f),
    NITROGEN("nitrogen", 0xb5a979, 50, 300, true, 200, 8, 0.02f),
    CARBON_DIOXIDE("carbon_dioxide", 0x969696, 500, 300, true, 300, 6, 0.03f),
    STEAM("steam", 0xd9d9d9, -200, 600, true, 150, 8, 0.02f),

    // -------------------------------------------------------------------------
    // Industrial liquids
    // -------------------------------------------------------------------------
    OIL("oil", 0x111111, 850, 300, false, 3000, 3, 0.90f),
    FUEL("fuel", 0xEEEE00, 740, 300, false, 1500, 4, 0.50f),
    BIOFUEL("biofuel", 0x44AA44, 850, 300, false, 2500, 4, 0.55f),
    ETHANOL("ethanol", 0xAA6600, 790, 300, false, 700, 8, 0.40f),
    MAGICAL_LIQUID("magical_liquid", 0x44FFFF, 500, 300, false, 800, 6, 0.25f),

    // -------------------------------------------------------------------------
    // Dyes: the port painter stores these (PainterDye). Colours follow PortColor.
    // -------------------------------------------------------------------------
    DYE_WHITE("dye_white", 0xF0F0F0, 1000, 300, false, 1000, 8, 0.30f),
    DYE_ORANGE("dye_orange", 0xEB8844, 1000, 300, false, 1000, 8, 0.30f),
    DYE_MAGENTA("dye_magenta", 0xC354CD, 1000, 300, false, 1000, 8, 0.30f),
    DYE_LIGHT_BLUE("dye_light_blue", 0x6689D3, 1000, 300, false, 1000, 8, 0.30f),
    DYE_YELLOW("dye_yellow", 0xDECF2A, 1000, 300, false, 1000, 8, 0.30f),
    DYE_LIME("dye_lime", 0x41CD34, 1000, 300, false, 1000, 8, 0.30f),
    DYE_PINK("dye_pink", 0xD88198, 1000, 300, false, 1000, 8, 0.30f),
    DYE_GRAY("dye_gray", 0x434343, 1000, 300, false, 1000, 8, 0.30f),
    DYE_LIGHT_GRAY("dye_light_gray", 0xABABAB, 1000, 300, false, 1000, 8, 0.30f),
    DYE_CYAN("dye_cyan", 0x287697, 1000, 300, false, 1000, 8, 0.30f),
    DYE_PURPLE("dye_purple", 0x7B2FBE, 1000, 300, false, 1000, 8, 0.30f),
    DYE_BLUE("dye_blue", 0x253192, 1000, 300, false, 1000, 8, 0.30f),
    DYE_BROWN("dye_brown", 0x51301A, 1000, 300, false, 1000, 8, 0.30f),
    DYE_GREEN("dye_green", 0x3B511A, 1000, 300, false, 1000, 8, 0.30f),
    DYE_RED("dye_red", 0xB3312C, 1000, 300, false, 1000, 8, 0.30f),
    DYE_BLACK("dye_black", 0x1E1B1B, 1000, 300, false, 1000, 8, 0.30f),

    ;

    @Getter
    private final String name;
    @Getter
    private final int color;
    @Getter
    private final int density;
    @Getter
    private final int temperature;
    @Getter
    private final boolean gaseous;
    @Getter
    private final int viscosity;
    @Getter
    private final int quantaPerBlock;
    @Getter
    private final float drag;

    EnumFluidMaterial(String name, int color, int density, int temperature, boolean gaseous, int viscosity,
        int quantaPerBlock, float drag) {
        this.name = name;
        this.color = color;
        this.density = density;
        this.temperature = temperature;
        this.gaseous = gaseous;
        this.viscosity = viscosity;
        this.quantaPerBlock = quantaPerBlock;
        this.drag = drag;
    }
}
