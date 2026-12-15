package dev.chestlog.client;

import dev.chestlog.network.LogS2C;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Das Protokoll-Buch im Look des Vanilla-Buchs (gleiche Textur). */
public class ChestLogBookScreen extends Screen {
    private static final Identifier BOOK_TEXTURE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/gui/book.png");
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    private static final int PAGE_W = 192;
    private static final int PAGE_H = 192;
    private static final int TEXT_W = 114;
    private static final int ROW_H = 18;
    private static final int ROWS_PER_PAGE = 5;

    private static final int BLACK = 0xFF000000;
    private static final int GRAY = 0xFF555555;

    private record Page(String player, long time, List<LogS2C.ItemCount> items, boolean continued, boolean empty) {}

    private final Screen parent;
    private final List<Page> pages = new ArrayList<>();
    private int pageIndex = 0;
    private Button prevButton;
    private Button nextButton;

    public ChestLogBookScreen(Screen parent, List<LogS2C.LogEntry> entries) {
        super(Component.translatable("chestlog.title"));
        this.parent = parent;

        if (entries.isEmpty()) {
            pages.add(new Page("", 0, List.of(), false, true));
        }
        for (LogS2C.LogEntry e : entries) {
            List<LogS2C.ItemCount> items = e.items();
            for (int i = 0; i < Math.max(1, items.size()); i += ROWS_PER_PAGE) {
                pages.add(new Page(e.player(), e.time(),
                        items.subList(i, Math.min(items.size(), i + ROWS_PER_PAGE)), i > 0, false));
            }
        }
    }

    @Override
    protected void init() {
        int left = (this.width - PAGE_W) / 2;
        prevButton = addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1))
                .bounds(left + 36, 164, 20, 20).build());
        nextButton = addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1))
                .bounds(left + 136, 164, 20, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(this.width / 2 - 100, 196, 200, 20).build());
        updateButtons();
    }

    private void turn(int delta) {
        pageIndex = Mth.clamp(pageIndex + delta, 0, pages.size() - 1);
        updateButtons();
    }

    private void updateButtons() {
        prevButton.visible = pageIndex > 0;
        nextButton.visible = pageIndex < pages.size() - 1;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent); // zurueck zur Truhe
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - PAGE_W) / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, left, 2, 0.0F, 0.0F, PAGE_W, PAGE_H, 256, 256);

        int x = left + 36;
        int y = 32;
        Page page = pages.get(pageIndex);

        // "Seite x von y" oben rechts, wie im Vanilla-Buch
        Component indicator = Component.translatable("chestlog.page", pageIndex + 1, pages.size());
        graphics.text(this.font, indicator, left + PAGE_W - 44 - this.font.width(indicator), 18, BLACK, false);

        if (page.empty()) {
            int ty = y;
            for (String line : wrap(Component.translatable("chestlog.empty").getString(), TEXT_W)) {
                graphics.text(this.font, line, x, ty, BLACK, false);
                ty += 9;
            }
            return;
        }

        // Kopf: Spielername (fett) und Datum
        graphics.text(this.font, Component.literal(page.player()).withStyle(ChatFormatting.BOLD), x, y, BLACK, false);
        String date = DATE.format(Instant.ofEpochMilli(page.time()));
        if (page.continued()) {
            date = date + " " + Component.translatable("chestlog.continued").getString();
        }
        graphics.text(this.font, date, x, y + 11, GRAY, false);

        // Items: Icon + "Anzahl x Name"
        ItemStack hovered = null;
        int rowY = y + 30;
        for (LogS2C.ItemCount ic : page.items()) {
            ItemStack stack = stackOf(ic.itemId());
            graphics.item(stack, x, rowY);

            String line = ic.count() + "\u00D7 " + stack.getHoverName().getString();
            graphics.text(this.font, this.font.plainSubstrByWidth(line, TEXT_W - 20), x + 20, rowY + 4, BLACK, false);

            if (mouseX >= x && mouseX <= x + TEXT_W && mouseY >= rowY && mouseY < rowY + ROW_H - 2) {
                hovered = stack;
            }
            rowY += ROW_H;
        }

        if (hovered != null && !hovered.isEmpty()) {
            graphics.setTooltipForNextFrame(this.font.split(hovered.getHoverName(), 200), mouseX, mouseY);
        }
    }

    /** Einfacher Zeilenumbruch nach Woertern. */
    private List<String> wrap(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (this.font.width(candidate) > maxWidth && !current.isEmpty()) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) lines.add(current.toString());
        return lines;
    }

    private static ItemStack stackOf(String id) {
        Identifier identifier = Identifier.tryParse(id);
        Item item = identifier == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(identifier);
        return new ItemStack(item);
    }
}
