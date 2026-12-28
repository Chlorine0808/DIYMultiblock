package chlorine.diymultiblock.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.gtnewhorizon.gtnhlib.client.model.color.BlockColor;
import com.gtnewhorizon.gtnhlib.client.model.color.IBlockColor;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.modular.IModularBlockTint;
import chlorine.diymultiblock.api.modular.ModularTier;
import chlorine.diymultiblock.common.tier.TierConfigLoader;
import chlorine.diymultiblock.common.tier.TierManager;
import chlorine.diymultiblock.common.tile.StructureTintCache;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.block.BlockDMB;
import chlorine.diymultiblock.core.item.ItemBlockDMB;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.MinecraftHelpers;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Machine Casing block.
 * Block ID corresponds to Design (Plain, Reinforced, etc.)
 * Metadata is the tier, 0-15; the first enabledTierCount (general.cfg) appear in creative and NEI.
 * Plain tier 0 is crafted (MachineryRecipes); every other design and tier comes from the example Assembler.
 */
public class BlockMachineCasing extends BlockDMB implements IModularBlockTint, IBlockColor {

    private static final int TIERS = 16;
    private static final String PLAIN = "plain";

    private String designName = "";
    private final IIcon[] tierIcons = new IIcon[TIERS];
    private IIcon overlayIcon;

    protected BlockMachineCasing(String designName) {
        super("casing_" + designName);
        this.designName = designName;
        setHardness(5.0F);
        setResistance(10.0F);
        this.hasSubtypes = true;
    }

    public static BlockMachineCasing create(String designName) {
        return new BlockMachineCasing(designName);
    }

    @Override
    protected void registerBlockColor() {
        BlockColor.registerBlockColors(this, this);
    }

    @Override
    public int getRenderType() {
        return AbstractPortBlock.portRendererId;
    }

    @Override
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        Integer structureColor = StructureTintCache.get(world, x, y, z);
        if (structureColor != null) {
            return structureColor;
        }
        return MachineryConfig.getDefaultTintColorInt();
    }

    @Override
    public int colorMultiplier(IBlockAccess world, int x, int y, int z, int tintIndex) {
        if (tintIndex == 0) {
            Integer structureColor = StructureTintCache.get(world, x, y, z);
            if (structureColor != null) {
                return structureColor & 0xFFFFFF;
            }
            return MachineryConfig.getDefaultTintColorInt() & 0xFFFFFF;
        }
        return 0xFFFFFF;
    }

    @Override
    public int colorMultiplier(ItemStack stack, int tintIndex) {
        if (tintIndex == 0) {
            return MachineryConfig.getDefaultTintColorInt() & 0xFFFFFF;
        }
        return 0xFFFFFF;
    }

    @Override
    public int getRenderColor(int meta) {
        return MachineryConfig.getDefaultTintColorInt();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        // The icon is picked per tier from metadata rather than per design, so the single
        // blockIcon that super registers is unusable here. getIcon() indexes this array.
        // NOTE: only tier_0_base .. tier_5_base exist; higher tiers log a missing texture.
        for (int i = 0; i < TIERS; i++) {
            tierIcons[i] = reg.registerIcon(Reference.PREFIX_MOD + "modular/tier_" + i + "_base");
        }
        if (!PLAIN.equals(designName)) {
            overlayIcon = reg
                .registerIcon(Reference.PREFIX_MOD + "modularmachineryOverlay/overlay_casing_" + designName);
        }
    }

    /** The design's untinted layer drawn over the tier base, or null for the plain casing. */
    @SideOnly(Side.CLIENT)
    public IIcon getOverlayIcon() {
        return overlayIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (meta < 0 || meta >= tierIcons.length || tierIcons[meta] == null) {
            return null;
        }
        return tierIcons[meta];
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    protected Class<? extends ItemBlock> getItemBlockClass() {
        return ItemBlockMachineCasing.class;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        // Only show enabled tiers in creative tab (default: 6)
        int enabledTiers = TierManager.getEnabledTierCount();
        for (int i = 0; i < enabledTiers && i < TIERS; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    public static class ItemBlockMachineCasing extends ItemBlockDMB {

        public ItemBlockMachineCasing(Block block) {
            super(block);
        }

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            BlockMachineCasing block = (BlockMachineCasing) field_150939_a;
            int meta = stack.getItemDamage();
            ModularTier modularTier = ModularTier.fromMeta(meta);

            // Format: %s (Tier) %s (Design)
            // e.g. "Revolutionary" "Machine Casing"
            String locale = MinecraftHelpers.isClientSide() ? Minecraft.getMinecraft().gameSettings.language : "en_US";
            String tier = TierConfigLoader.INSTANCE.getTierName(modularTier.getMeta(), locale);

            String design = LangHelpers.localize("machinery.design." + block.designName);
            return LangHelpers.localize("machinery.casing.format", tier, design);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return super.getUnlocalizedName() + ".tier_" + stack.getItemDamage();
        }
    }
}
