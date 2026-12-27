package com.elytra.ui;

import com.elytra.Category;
import com.elytra.Module;
import com.elytra.ModuleManager;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

public class ClickGuiScreen extends Screen {
    private final ModuleManager manager;
    private Category selectedCategory = Category.COMBAT;

    private static final int PANEL_BG = 0xEE0E0E12;
    private static final int PANEL_BORDER = 0xFF2A2A35;
    private static final int ACCENT = 0xFF9B5CFF;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFF8A8A99;
    private static final int MODULE_OFF = 0xEE1A1A22;
    private static final int MODULE_ON = 0xEE2A1A4A;

    public ClickGuiScreen(ModuleManager manager) {
        super(Text.literal("Singularity"));
        this.manager = manager;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x99000000);

        int catX = 40, catY = 50, catW = 130, catH = 240;
        drawPanel(context, catX, catY, catW, catH);

        int y = catY + 14;
        for (Category cat : Category.values()) {
            boolean selected = cat == selectedCategory;
            if (selected) {
                context.fill(catX + 6, y - 4, catX + catW - 6, y + 14, 0x339B5CFF);
                context.fill(catX + 6, y - 4, catX + 8, y + 14, ACCENT);
            }
            context.drawText(this.textRenderer, cat.getName(), catX + 16, y, selected ? ACCENT : TEXT, false);
            y += 28;
        }

        int modX = catX + catW + 12, modY = 50, modW = 190, modH = 22;
        List<Module> modules = manager.getByCategory(selectedCategory);
        int totalH = Math.max(60, modules.size() * (modH + 6) + 12);
        drawPanel(context, modX, modY, modW, totalH);

        int my = modY + 10;
        for (Module m : modules) {
            boolean on = m.isEnabled();
            context.fill(modX + 6, my, modX + modW - 6, my + modH, on ? MODULE_ON : MODULE_OFF);
            drawBorder(context, modX + 6, my, modW - 12, modH, on ? ACCENT : PANEL_BORDER);
            context.drawText(this.textRenderer, m.getName(), modX + 14, my + 7, on ? TEXT : TEXT_DIM, false);
            context.drawText(this.textRenderer, on ? "ON" : "OFF", modX + modW - 40, my + 7, on ? ACCENT : TEXT_DIM, false);
            my += modH + 6;
        }

        context.drawText(this.textRenderer, "Singularity", 40, 28, ACCENT, false);
        context.drawText(this.textRenderer, "v0.1", 40 + this.textRenderer.getWidth("Singularity") + 6, 28, TEXT_DIM, false);

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawPanel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, PANEL_BG);
        drawBorder(context, x, y, w, h, PANEL_BORDER);
    }

    private void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();

        int catX = 40, catY = 50, catW = 130;
        int y = catY + 14;
        for (Category cat : Category.values()) {
            if (mouseX >= catX && mouseX <= catX + catW && mouseY >= y - 4 && mouseY <= y + 14) {
                selectedCategory = cat;
                return true;
            }
            y += 28;
        }

        int modX = catX + catW + 12, modY = 50, modW = 190, modH = 22;
        List<Module> modules = manager.getByCategory(selectedCategory);
        int my = modY + 10;
        for (Module m : modules) {
            if (mouseX >= modX + 6 && mouseX <= modX + modW - 6 && mouseY >= my && mouseY <= my + modH) {
                m.toggle();
                return true;
            }
            my += modH + 6;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
