package dev.dmenu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.util.Random;

/** Kırmızı ekran yerine: bloklar uçup gelir, yazıyı oluşturur. Font henüz yüklenmediği için harfler blok. */
public final class Splash {
    private static final String[][] LETTERS = {
            {"10001", "11011", "10101", "10001", "10001"}, // M
            {"01110", "10001", "10001", "10001", "01110"}, // O
            {"00111", "00010", "00010", "10010", "01100"}, // J
            {"01110", "10001", "11111", "10001", "10001"}, // A
            {"10001", "11001", "10101", "10011", "10001"}, // N
            {"01111", "10000", "10111", "10001", "01110"}, // G
    };
    private static long start;

    public static void draw(DrawContext c) {
        long now = Util.getMeasuringTimeMs();
        if (start == 0) start = now;
        float time = (now - start) / 1000f;
        int width = c.getScaledWindowWidth(), height = c.getScaledWindowHeight();
        c.fillGradient(0, 0, width, height, 0xFF05030C, 0xFF1A0F2E);

        Random r = new Random(3);
        for (int i = 0; i < 60; i++) { // yükselen kıvılcımlar
            int x = r.nextInt(width);
            int y = Math.floorMod((int) (r.nextInt(height) - time * (8 + r.nextInt(20))), height);
            c.fill(x, y, x + 2, y + 2, 0x88FFB347);
        }

        int s = Math.max(3, width / 60);
        int left = (width - (LETTERS.length * 6 - 1) * s) / 2, top = height / 2 - 3 * s;
        for (int l = 0; l < LETTERS.length; l++) {
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 5; col++) {
                    if (LETTERS[l][row].charAt(col) != '1') continue;
                    float t = Math.max(0, Math.min(1, (time - l * 0.12f - r.nextFloat() * 0.5f) / 0.9f));
                    float away = (float) Math.pow(1 - t, 3);
                    int x = left + (l * 6 + col) * s + (int) ((r.nextFloat() - 0.5f) * width * away);
                    int y = top + row * s + (int) ((r.nextFloat() - 0.5f) * height * 1.5f * away);
                    if (t <= 0) continue;
                    c.fill(x - 1, y - 1, x + s + 1, y + s + 1, 0x44FFB347);
                    c.fill(x, y, x + s, y + s, 0xFFFFF1CC);
                    c.fill(x, y + s - s / 3, x + s, y + s, 0xFFFFC04D);
                }
            }
        }
        int line = (int) (Math.min(1, time / 1.8f) * (LETTERS.length * 6) * s / 2);
        c.fill(width / 2 - line, top + 6 * s, width / 2 + line, top + 6 * s + 2, 0xFFFFC04D);
    }
}
