package chlorine.diymultiblock.client.nei.modular.renderer;

import java.awt.Rectangle;
import java.util.List;

import net.minecraft.util.EnumChatFormatting;

import org.lwjgl.opengl.GL11;

import codechicken.lib.gui.GuiDraw;
import vazkii.botania.client.core.handler.HUDHandler;

public class PositionedManaBar implements INEIPositionedRenderer {

    /** Null when only the machine can tell it. */
    public Long amount;
    public boolean perTick;
    public Rectangle position;

    /** The width {@code HUDHandler.renderManaBar} draws at. */
    private static final int BOTANIA_BAR_WIDTH = 102;

    public PositionedManaBar(Long amount, boolean perTick, Rectangle position) {
        this.amount = amount;
        this.perTick = perTick;
        this.position = position;
    }

    @Override
    public void draw() {
        if (amount != null && amount <= 0) {
            return;
        }

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1F, 1F, 1F, 1F);

        // Botania draws its bar 102 pixels wide whatever the room, and leaves the GL colour at the
        // bar's blue, which tinted every texture drawn after it (NR-14).
        GL11.glPushMatrix();
        GL11.glTranslatef(position.x, position.y, 0.0f);
        GL11.glScalef(position.width / (float) BOTANIA_BAR_WIDTH, 1.0f, 1.0f);
        HUDHandler.renderManaBar(0, 0, 0x0000FF, 1.0F, 1, 1);
        GL11.glPopMatrix();
        GL11.glColor4f(1F, 1F, 1F, 1F);

        // Draw amount text
        String amountStr = amountText();
        float scale = 0.5f;
        int realX = position.x + position.width / 2;
        int realY = position.y - 5; // Draw above the bar

        GL11.glPushMatrix();
        GL11.glTranslatef(realX, realY, 0.0f);
        GL11.glScalef(scale, scale, 1.0f);
        GuiDraw.drawStringC(amountStr, 0, 0, 0x0000FF, false);
        GL11.glPopMatrix();
        GL11.glColor4f(1F, 1F, 1F, 1F);

        GL11.glDisable(GL11.GL_BLEND);
    }

    private String amountText() {
        return (amount == null ? "?" : amount.toString()) + (perTick ? " Mana/t" : " Mana");
    }

    @Override
    public Rectangle getPosition() {
        return position;
    }

    @Override
    public void handleTooltip(List<String> currenttip) {
        currenttip.add(EnumChatFormatting.BLUE + "Mana");
        currenttip.add(EnumChatFormatting.GRAY + amountText());
    }
}
