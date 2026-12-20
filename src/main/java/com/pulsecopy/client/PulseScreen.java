package com.pulsecopy.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

public class PulseScreen extends Screen {
    private int selectedCategory = 0; // 0=HUD, 1=Combat, 2=Particles, 3=Movement, 4=Visuals
    private final String[] categories = {"HUD (12)", "COMBAT (10)", "PARTICLES (10)", "MOVEMENT (10)", "WORLD/MISC (10)"};

    public PulseScreen() {
        super(Text.literal("Pulse Visuals"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int theme = PulseCopyClient.getThemeColor();
        int x = this.width / 2 - 220;
        int y = this.height / 2 - 140;
        int w = 440;
        int h = 280;

        // Основной фон окна
        context.fill(x, y, x + w, y + h, 0xEC0E0E14);
        context.fill(x, y, x + w, y + 26, theme);
        context.drawCenteredTextWithShadow(this.textRenderer, "PULSE VISUALS // ULTIMATE 52 MODULES (1.21.11)", this.width / 2, y + 9, 0xFFFFFFFF);

        // Вкладки категорий
        int tabW = w / categories.length;
        for (int i = 0; i < categories.length; i++) {
            int tx = x + i * tabW;
            int ty = y + 26;
            int tabBg = (i == selectedCategory) ? 0xFF252535 : 0xFF15151E;
            context.fill(tx, ty, tx + tabW, ty + 20, tabBg);
            if (i == selectedCategory) {
                context.fill(tx, ty + 18, tx + tabW, ty + 20, theme);
            }
            context.drawCenteredTextWithShadow(this.textRenderer, categories[i], tx + tabW / 2, ty + 6, 0xFFFFFFFF);
        }

        // Список модулей выбранной категории (2 колонки по 6 кнопок)
        List<PulseCopyClient.ModFeature> list = PulseCopyClient.getByCategory(selectedCategory);
        int startY = y + 54;
        int colW = 205;
        for (int i = 0; i < list.size(); i++) {
            PulseCopyClient.ModFeature mod = list.get(i);
            int col = i % 2;
            int row = i / 2;
            int bx = x + 10 + col * (colW + 10);
            int by = startY + row * 28;

            int bg = mod.enabled ? ((theme & 0x00FFFFFF) | 0x55000000) : 0xFF181822;
            context.fill(bx, by, bx + colW, by + 23, bg);
            if (mod.enabled) {
                context.fill(bx, by, bx + 3, by + 23, theme);
            }
            context.drawTextWithShadow(this.textRenderer, mod.name, bx + 8, by + 7, 0xFFFFFFFF);
            context.drawTextWithShadow(this.textRenderer, mod.enabled ? "ON" : "OFF", bx + colW - 24, by + 7, mod.enabled ? 0xFF00FF88 : 0xFFFF5555);
        }

        // Нижняя панель настроек темы и размера HUD
        int footerY = y + h - 26;
        context.fill(x + 10, footerY, x + 215, footerY + 20, theme);
        context.drawCenteredTextWithShadow(this.textRenderer, "Theme: " + PulseCopyClient.getThemeName() + " [Click]", x + 112, footerY + 6, 0xFFFFFFFF);

        context.fill(x + 225, footerY, x + 430, footerY + 20, 0xFF222230);
        context.drawCenteredTextWithShadow(this.textRenderer, "Particle Density: " + PulseCopyClient.particleMultiplier + "x [Click]", x + 327, footerY + 6, 0xFFFFFFFF);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = this.width / 2 - 220;
            int y = this.height / 2 - 140;
            int w = 440;
            int h = 280;

            // Клик по вкладкам
            int tabW = w / categories.length;
            for (int i = 0; i < categories.length; i++) {
                if (hov(mouseX, mouseY, x + i * tabW, y + 26, tabW, 20)) {
                    selectedCategory = i;
                    return true;
                }
            }

            // Клик по модулям
            List<PulseCopyClient.ModFeature> list = PulseCopyClient.getByCategory(selectedCategory);
            int startY = y + 54;
            int colW = 205;
            for (int i = 0; i < list.size(); i++) {
                int col = i % 2;
                int row = i / 2;
                int bx = x + 10 + col * (colW + 10);
                int by = startY + row * 28;
                if (hov(mouseX, mouseY, bx, by, colW, 23)) {
                    list.get(i).enabled = !list.get(i).enabled;
                    return true;
                }
            }

            // Клик по нижней панели
            int footerY = y + h - 26;
            if (hov(mouseX, mouseY, x + 10, footerY, 205, 20)) {
                PulseCopyClient.themeIndex = (PulseCopyClient.themeIndex + 1) % 5;
                return true;
            }
            if (hov(mouseX, mouseY, x + 225, footerY, 205, 20)) {
                PulseCopyClient.particleMultiplier = (PulseCopyClient.particleMultiplier % 3) + 1;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean hov(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}