package chlorine.diymultiblock.client.icons;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import chlorine.diymultiblock.common.dump.IconAtlas;
import chlorine.diymultiblock.util.Mods;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Icons of things that are not items: fluids, potion effects, and gases and aspects when their mods are loaded.
 */
@SideOnly(Side.CLIENT)
final class FlatIcons {

    private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");

    private FlatIcons() {}

    static List<IconTarget> all() {
        List<IconTarget> out = new ArrayList<>(fluids());
        out.addAll(potions());
        if (Mods.Mekanism.isLoaded()) out.addAll(MekanismIcons.gases());
        if (Mods.Thaumcraft.isLoaded()) out.addAll(ThaumcraftIcons.aspects());
        return out;
    }

    private static List<IconTarget> fluids() {
        List<IconTarget> out = new ArrayList<>();
        for (Map.Entry<String, Fluid> e : FluidRegistry.getRegisteredFluids()
            .entrySet()) {
            final Fluid fluid = e.getValue();
            out.add(new IconTarget(IconAtlas.kindId("fluid", e.getKey()), () -> {
                IIcon icon = fluid.getStillIcon() != null ? fluid.getStillIcon() : fluid.getIcon();
                if (icon == null) throw new IllegalStateException("no icon");
                drawAtlasIcon(icon, fluid.getColor(new FluidStack(fluid, 1000)));
            }));
        }
        return out;
    }

    /**
     * Potion effects drawn the way the inventory screen draws them: an 18 px cell of the bound sheet, then Forge's
     * renderInventoryEffect. The inventory sheet is bound first because mods such as Thaumcraft bind their own
     * sheet inside getStatusIconIndex.
     */
    private static List<IconTarget> potions() {
        List<IconTarget> out = new ArrayList<>();
        for (final Potion potion : Potion.potionTypes) {
            if (potion == null) continue;
            out.add(new IconTarget(IconAtlas.kindId("potion", String.valueOf(potion.id)), () -> {
                Minecraft mc = Minecraft.getMinecraft();
                if (potion.hasStatusIcon()) {
                    mc.getTextureManager()
                        .bindTexture(INVENTORY);
                    int index = potion.getStatusIconIndex();
                    double u = (index % 8) * 18 / 256.0, v = (198 + (index / 8) * 18) / 256.0;
                    quad(0xFFFFFF, u, v, u + 18 / 256.0, v + 18 / 256.0);
                }
                // The inventory screen puts an effect's icon 6 px right of and 7 px below the point it passes.
                GL11.glPushMatrix();
                GL11.glScalef(16f / 18f, 16f / 18f, 1f);
                GL11.glTranslatef(-6f, -7f, 0f);
                potion.renderInventoryEffect(0, 0, new PotionEffect(potion.id, 0), mc);
                GL11.glPopMatrix();
                GL11.glColor4f(1f, 1f, 1f, 1f);
            }));
        }
        return out;
    }

    /** Draws an icon of the block texture atlas tinted with an RGB colour. */
    static void drawAtlasIcon(IIcon icon, int rgb) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        quad(rgb, icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV());
    }

    /** A flat, unlit 16 by 16 square with the bound texture between the given UVs. */
    static void quad(int rgb, double u0, double v0, double u1, double v1) {
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(0, 16, 0, u0, v1);
        t.addVertexWithUV(16, 16, 0, u1, v1);
        t.addVertexWithUV(16, 0, 0, u1, v0);
        t.addVertexWithUV(0, 0, 0, u0, v0);
        t.draw();
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }
}
