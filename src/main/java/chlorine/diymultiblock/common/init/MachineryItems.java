package chlorine.diymultiblock.common.init;

import net.minecraft.item.ItemStack;

import chlorine.diymultiblock.common.item.ItemFluidCanister;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.common.item.ItemMaterialPart;
import chlorine.diymultiblock.common.item.ItemPortPainter;
import chlorine.diymultiblock.common.item.ItemScanner;
import chlorine.diymultiblock.common.item.ItemStructureWand;
import chlorine.diymultiblock.common.item.ItemWrench;
import chlorine.diymultiblock.core.item.ItemDMB;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.registry.GameRegistry;
import lombok.Getter;

public enum MachineryItems {

    // spotless: off
    MACHINE_BLUEPRINT(new ItemMachineBlueprint()),
    INGOT(new ItemMaterialPart("ingot")),
    PLATE(new ItemMaterialPart("plate")),
    GEAR(new ItemMaterialPart("gear")),
    DUST(new ItemMaterialPart("dust")),
    WRENCH(new ItemWrench()),
    STRUCTURE_WAND(new ItemStructureWand()),
    FLUID_CANISTER(new ItemFluidCanister()),
    PORT_PAINTER(new ItemPortPainter()),
    SCANNER(new ItemScanner()),;
    // spotless: on

    public static final MachineryItems[] VALUES = values();

    public static void preInit() {
        for (MachineryItems item : VALUES) {
            try {
                GameRegistry.registerItem(item.getItem(), item.getName());
                Logger.info("Successfully initialized " + item.name());
            } catch (Exception e) {
                Logger.error("Failed to initialize item: +" + item.name());
            }
        }
    }

    @Getter
    private final ItemDMB item;

    MachineryItems(ItemDMB item) {
        this.item = item;
    }

    public String getName() {
        return getItem().getName();
    }

    public ItemStack newItemStack() {
        return newItemStack(1);
    }

    public ItemStack newItemStack(int count) {
        return newItemStack(count, 0);
    }

    public ItemStack newItemStack(int count, int meta) {
        return new ItemStack(this.getItem(), count, meta);
    }
}
