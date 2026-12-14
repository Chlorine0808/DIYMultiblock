package chlorine.diymultiblock;

/**
 * Registry-name definitions for DIY Multiblock!'s blocks, under the diymultiblock: domain.
 */
public enum RegistryNames {

    // spotless: off

    ITEM_INPUT("item_input"),
    ITEM_OUTPUT("item_output"),
    ITEM_OUTPUT_ME("item_output_me"),
    ENERGY_INPUT("energy_input"),
    ENERGY_OUTPUT("energy_output"),
    FLUID_INPUT("fluid_input"),
    FLUID_OUTPUT("fluid_output"),
    FLUID_OUTPUT_ME("fluid_output_me"),
    MANA_INPUT("mana_input"),
    MANA_OUTPUT("mana_output"),
    GAS_INPUT("gas_input"),
    GAS_OUTPUT("gas_output"),
    ESSENTIA_INPUT("essentia_input"),
    ESSENTIA_OUTPUT("essentia_output"),
    ESSENTIA_INPUT_ME("essentia_input_me"),
    VIS_INPUT("vis_input"),
    VIS_OUTPUT("vis_output"),
    REDSTONE_OUTPUT("redstone_output"),
    REDSTONE_INPUT("redstone_input"),
    VIS_BRIDGE("vis_bridge"),
    MACHINE_CONTROLLER("machine_controller"),

    ;
    // spotless: on

    public final String name;

    RegistryNames(String name) {
        this.name = name;
    }

    public String getRegistryName() {
        return Reference.MOD_ID + ":" + name;
    }
}
