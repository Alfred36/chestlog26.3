package dev.chestlog.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Kleiner Button mit dem originalen Minecraft-Buch als Icon. */
public class BookButton extends AbstractButton {
    private final ItemStack icon = new ItemStack(Items.BOOK);
    private final Runnable action;

    public BookButton(int x, int y, Runnable action) {
        super(x, y, 20, 20, Component.translatable("chestlog.title"));
        this.action = action;
        setTooltip(Tooltip.create(Component.translatable("chestlog.title")));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        String sprite = !active ? "widget/button_disabled" : isHovered() ? "widget/button_highlighted" : "widget/button";
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace(sprite),
                getX(), getY(), width, height, ARGB.white(this.alpha));
        graphics.item(icon, getX() + 2, getY() + 2);
    }
}
