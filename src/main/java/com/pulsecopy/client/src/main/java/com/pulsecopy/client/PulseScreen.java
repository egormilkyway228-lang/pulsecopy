package com.pulsecopy.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.List;

public class PulseScreen extends Screen {
    private int selectedCategory = 0;
    private static final String[] CATEGORIES = {"HUD (12)", "COMBAT (10)", "PARTICLES (10)", "MOVEMENT (10)", "WORLD/MISC (10)"};

    public PulseScreen() {
        super(Text.literal("Pulse Visuals 1.21.11"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int theme = PulseCopyClient.getThemeColor();
        int w = 420;
        int h = 250;
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;

        context.fill(x, y, x + w, y + h, 0xE60E0E14);
        context.fill(x, y, x + w, y + 26, 0xFF161622);
        context.fill(x, y, x + w, y + 2, theme);

        context.drawTextWithShadow(this.textRenderer, "PULSE VISUALS // 52 MODULES", x + 12, y + 9, 0xFFFFFFFF);
        String themeLabel = "Theme: " + PulseCopyClient.getThemeName() + " [Click]";
        int tw = this.textRenderer.getWidth(themeLabel);
        context.drawTextWithShadow(this.textRenderer, themeLabel, x + w - tw - 12, y + 9, theme);

        int tabW = (w - 20) / CATEGORIES.length;
        for (int i = 0; i < CATEGORIES.length; i++) {
            int tx = x + 10 + i * tabW;
            int ty = y + 32;
            boolean active = (i == selectedCategory);
            context.fill(tx, ty, tx + tabW - 3, ty + 18, active ? theme : 0xFF1A1A26);
            context.drawCenteredTextWithShadow(this.textRenderer, CATEGORIES[i], tx + (tabW - 3) / 2, ty + 5, 0xFFFFFFFF);
        }

        List<PulseCopyClient.ModFeature> mods = PulseCopyClient.getByCategory(selectedCategory);
        int colW = (w - 30) / 2;
        for (int i = 0; i < mods.size(); i++) {
            PulseCopyClient.ModFeature mod = mods.get(i);
            int col = i % 2;
            int row = i / 2;
            int bx = x + 10 + col * (colW + 10);
            int by = y + 58 + row * 26;

            int bg = mod.enabled ? 0xFF221C35 : 0xFF161620;
            context.fill(bx, by, bx + colW, by + 22, bg);
            if (mod.enabled) {
                context.fill(bx, by, bx + 3, by + 22, theme);
            }
            context.drawTextWithShadow(this.textRenderer, mod.name, bx + 8, by + 7, mod.enabled ? 0xFFFFFFFF : 0xFFAAAAAA);
            String st = mod.enabled ? "ON" : "OFF";
            context.drawTextWithShadow(this.textRenderer, st, bx + colW - 24, by + 7, mod.enabled ? 0xFF00FF88 : 0xFFFF5555);
        }

        context.fill(x, y + h - 22, x + w, y + h, 0xFF14141E);
        context.drawTextWithShadow(this.textRenderer, "Particles: " + PulseCopyClient.particleMultiplier + "x [Click]", x + 12, y + h - 15, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, "ESC - Close", x + w - 68, y + h - 15, 0xFF888888);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            double mouseX = click.x();
            double mouseY = click.y();
            int w = 420;
            int h = 250;
            int x = (this.width - w) / 2;
            int y = (this.height - h) / 2;

            if (isHovered(mouseX, mouseY, x + w - 150, y, 150, 26)) {
                PulseCopyClient.themeIndex = (PulseCopyClient.themeIndex + 1) % 5;
                return true;
            }

            if (isHovered(mouseX, mouseY, x, y + h - 22, 160, 22)) {
                PulseCopyClient.particleMultiplier = (PulseCopyClient.particleMultiplier % 3) + 1;
                return true;
            }

            int tabW = (w - 20) / CATEGORIES.length;
            for (int i = 0; i < CATEGORIES.length; i++) {
                int tx = x + 10 + i * tabW;
                int ty = y + 32;
                if (isHovered(mouseX, mouseY, tx, ty, tabW - 3, 18)) {
                    selectedCategory = i;
                    return true;
                }
            }

            List<PulseCopyClient.ModFeature> mods = PulseCopyClient.getByCategory(selectedCategory);
            int colW = (w - 30) / 2;
            for (int i = 0; i < mods.size(); i++) {
                int col = i % 2;
                int row = i / 2;
                int bx = x + 10 + col * (colW + 10);
                int by = y + 58 + row * 26;
                if (isHovered(mouseX, mouseY, bx, by, colW, 22)) {
                    mods.get(i).enabled = !mods.get(i).enabled;
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private boolean isHovered(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
