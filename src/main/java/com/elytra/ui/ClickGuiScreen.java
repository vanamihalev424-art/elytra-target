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

    private long openTime = 0;

    // Полупрозрачные цвета
    private static final int OVERLAY = 0x77000000;
    private static final int PANEL_BG = 0xB80C0C12;
    private static final int PANEL_BG_TOP = 0xCC15151F;
    private static final int PANEL_BORDER = 0x44FFFFFF;
    private static final int ACCENT = 0xFF9B5CFF;
    private static final int ACCENT_SOFT = 0x339B5CFF;
    private static final int ACCENT_HOVER = 0x559B5CFF;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFF8A8A99;
    private static final int TEXT_MUTED = 0xFF555566;
    private static final int MODULE_OFF = 0x9914141C;
    private static final int MODULE_ON = 0xAA2A1A4A;
    private static final int MODULE_HOVER = 0x33FFFFFF;

    private static final int CAT_X = 40;
    private static final int CAT_Y = 50;
    private static final int CAT_W = 140;
    private static final int CAT_H = 280;
    private static final int CAT_ITEM_H = 30;

    private static final int MOD_X = CAT_X + CAT_W + 12;
    private static final int MOD_Y = 50;
    private static final int MOD_W = 240;
    private static final int MOD_H = 26;
    private static final int MOD_GAP = 6;

    public ClickGuiScreen(ModuleManager manager) {
        super(Text.literal("Singularity"));
        this.manager = manager;
    }

    @Override
    public void init() {
        openTime = System.currentTimeMillis();
    }

    private float getOpenProgress() {
        long elapsed = System.currentTimeMillis() - openTime;
        float p = Math.min(1f, elapsed / 220f);
        return 1f - (1f - p) * (1f - p); // ease-out
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        float progress = getOpenProgress();
        int alphaMask = (int) (progress * 255) << 24;

        // Затемнение фона с анимацией
        context.fill(0, 0, this.width, this.height, (OVERLAY & 0x00FFFFFF) | alphaMask);

        // Заголовок
        drawHeader(context, progress);

        // Левая панель — категории
        drawGlassPanel(context, CAT_X, CAT_Y, CAT_W, CAT_H, progress);
        drawCategories(context, mouseX, mouseY);

        // Правая панель — модули
        List<Module> modules = manager.getByCategory(selectedCategory);
        int totalH = Math.max(80, modules.size() * (MOD_H + MOD_GAP) + 28);
        drawGlassPanel(context, MOD_X, MOD_Y, MOD_W, totalH, progress);
        drawModules(context, modules, mouseX, mouseY);

        // Подвал
        drawFooter(context, modules);

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawHeader(DrawContext context, float progress) {
        int titleColor = applyAlpha(ACCENT, progress);
        int versionColor = applyAlpha(TEXT_DIM, progress);

        context.drawText(this.textRenderer, "Singularity", CAT_X, 26, titleColor, false);
        int titleWidth = this.textRenderer.getWidth("Singularity");
        context.drawText(this.textRenderer, "v0.1", CAT_X + titleWidth + 8, 26, versionColor, false);

        // Декоративная линия под заголовком
        context.fill(CAT_X, 42, CAT_X + CAT_W + 12 + MOD_W, 43, applyAlpha(ACCENT_SOFT, progress));
    }

    private void drawGlassPanel(DrawContext context, int x, int y, int w, int h, float progress) {
        int bg = applyAlpha(PANEL_BG, progress);
        int bgTop = applyAlpha(PANEL_BG_TOP, progress);
        int border = applyAlpha(PANEL_BORDER, progress);

        context.fill(x, y, x + w, y + h, bg);
        context.fillGradient(x, y, x + w, y + h / 2, bgTop, 0x00000000);

        drawRoundedBorder(context, x, y, w, h, border);
    }

    private void drawCategories(DrawContext context, int mouseX, int mouseY) {
        int y = CAT_Y + 16;
        for (Category cat : Category.values()) {
            boolean selected = cat == selectedCategory;
            boolean hovered = isHovered(mouseX, mouseY, CAT_X + 6, y - 6, CAT_W - 12, CAT_ITEM_H - 4);

            if (selected) {
                context.fill(CAT_X + 6, y - 6, CAT_X + CAT_W - 6, y + CAT_ITEM_H - 10, ACCENT_SOFT);
                context.fill(CAT_X + 6, y - 6, CAT_X + 8, y + CAT_ITEM_H - 10, ACCENT);
            } else if (hovered) {
                context.fill(CAT_X + 6, y - 6, CAT_X + CAT_W - 6, y + CAT_ITEM_H - 10, ACCENT_HOVER);
            }

            String label = getCategoryIcon(cat) + "  " + cat.getName();
            context.drawText(this.textRenderer, label, CAT_X + 16, y, selected ? ACCENT : (hovered ? TEXT : TEXT_DIM), false);

            y += CAT_ITEM_H;
        }
    }

    private String getCategoryIcon(Category cat) {
        return switch (cat) {
            case COMBAT -> "⚔";
            case MOVEMENT -> "➤";
            case VISUAL -> "◉";
            case PLAYER -> "☺";
            case MISC -> "⚙";
        };
    }

    private void drawModules(DrawContext context, List<Module> modules, int mouseX, int mouseY) {
        if (modules.isEmpty()) {
            context.drawText(this.textRenderer, "No modules in this category", MOD_X + 16, MOD_Y + 18, TEXT_MUTED, false);
            return;
        }

        int my = MOD_Y + 14;
        for (Module m : modules) {
            boolean on = m.isEnabled();
            boolean hovered = isHovered(mouseX, mouseY, MOD_X + 8, my, MOD_W - 16, MOD_H);

            int bg = on ? MODULE_ON : MODULE_OFF;
            context.fill(MOD_X + 8, my, MOD_X + MOD_W - 8, my + MOD_H, bg);

            if (hovered) {
                context.fill(MOD_X + 8, my, MOD_X + MOD_W - 8, my + MOD_H, MODULE_HOVER);
            }

            drawRoundedBorder(context, MOD_X + 8, my, MOD_W - 16, MOD_H, on ? ACCENT : PANEL_BORDER);

            context.drawText(this.textRenderer, m.getName(), MOD_X + 18, my + 9, on ? TEXT : TEXT_DIM, false);

            String state = on ? "ON" : "OFF";
            int stateColor = on ? ACCENT : TEXT_MUTED;
            int stateWidth = this.textRenderer.getWidth(state);
            context.drawText(this.textRenderer, state, MOD_X + MOD_W - 20 - stateWidth, my + 9, stateColor, false);

            my += MOD_H + MOD_GAP;
        }
    }

    private void drawFooter(DrawContext context, List<Module> modules) {
        int enabled = 0;
        for (Module m : modules) if (m.isEnabled()) enabled++;

        String footer = "Modules: " + modules.size() + "   Enabled: " + enabled + "   Right-click: close";
        context.drawText(this.textRenderer, footer, CAT_X, this.height - 24, TEXT_MUTED, false);
    }

    private void drawRoundedBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);

        // Псевдо-скругление углов
        context.fill(x, y, x + 2, y + 2, 0x00000000);
        context.fill(x + w - 2, y, x + w, y + 2, 0x00000000);
        context.fill(x, y + h - 2, x + 2, y + h, 0x00000000);
        context.fill(x + w - 2, y + h - 2, x + w, y + h, 0x00000000);
    }

    private boolean isHovered(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private int applyAlpha(int color, float progress) {
        int a = (color >>> 24) & 0xFF;
        int newA = (int) (a * progress);
        return (color & 0x00FFFFFF) | (newA << 24);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        if (button == 1) { // ПКМ — закрыть
            this.close();
            return true;
        }

        // Клик по категориям
        int y = CAT_Y + 16;
        for (Category cat : Category.values()) {
            if (isHovered(mouseX, mouseY, CAT_X + 6, y - 6, CAT_W - 12, CAT_ITEM_H - 4)) {
                selectedCategory = cat;
                return true;
            }
            y += CAT_ITEM_H;
        }

        // Клик по модулям
        List<Module> modules = manager.getByCategory(selectedCategory);
        int my = MOD_Y + 14;
        for (Module m : modules) {
            if (isHovered(mouseX, mouseY, MOD_X + 8, my, MOD_W - 16, MOD_H)) {
                m.toggle();
                return true;
            }
            my += MOD_H + MOD_GAP;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
