package cpw.mods.inventorysorter.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;










public class SortButton extends Button {

    public static final int SIZE = 10;

    private static final int TEXTURE_WIDTH = SIZE;
    private static final int TEXTURE_HEIGHT = SIZE * 3;

    




    private static final ResourceLocation TEXTURE =
            new ResourceLocation("inventorysorter", "textures/gui/sort_button.png");

    public SortButton(int x, int y, OnPress onPress) {
        super(x, y, SIZE, SIZE, Component.translatable("inventorysorter.gui.sort"), onPress, Button.DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        
        
        int v = this.isHovered() ? SIZE : 0;
        guiGraphics.blit(TEXTURE, this.getX(), this.getY(), 0.0F, (float) v,
                SIZE, SIZE, TEXTURE_WIDTH, TEXTURE_HEIGHT);

        RenderSystem.disableBlend();
    }
}
