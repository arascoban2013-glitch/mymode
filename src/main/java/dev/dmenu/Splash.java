package dev.dmenu;

import net.minecraft.client.gui.DrawContext;

/** Kırmızı yükleme ekranı yerine siyah zemin; video hemen ardından siyahtan başlar. */
public final class Splash {
    public static void draw(DrawContext c) {
        int width = c.getScaledWindowWidth(), height = c.getScaledWindowHeight();
        c.fill(0, 0, width, height, 0xFF000000);
        for (int i = 0; i < 3; i++) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(Util3.seconds() * 5 - i));
            int x = width / 2 - 14 + i * 12, y = height - 30;
            c.fill(x, y, x + 5, y + 5, (int) (60 + 195 * pulse) << 24 | 0x7FD8FF);
        }
    }
}
