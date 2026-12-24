package dev.dmenu;

import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix3x2f;

import java.util.Random;

/** Izometrik piksel küp: dünyalar, güneş ve ay. */
public final class CubeArt {
    private static final int N = 8;

    public static void cube(DrawContext c, float cx, float cy, float size, long seed, int base, int patch, boolean clouds, int glow) {
        for (int k = 3; k > 0; k--) {
            int r = (int) (size * (1 + k * 0.14f));
            c.fill((int) cx - r, (int) cy - r, (int) cx + r, (int) cy + r, (0x0C << 24) | glow);
        }
        float w = size, h = size / 2;
        face(c, w / N, h / N, -w / N, h / N, cx, cy - size, seed, base, patch, clouds, 1.15f); // üst
        face(c, w / N, h / N, 0, size / N, cx - w, cy - h, seed + 1, base, patch, clouds, 0.9f); // sol
        face(c, w / N, -h / N, 0, size / N, cx, cy, seed + 2, base, patch, clouds, 0.65f); // sağ
    }

    private static void face(DrawContext c, float ax, float ay, float bx, float by, float ox, float oy,
                             long seed, int base, int patch, boolean clouds, float light) {
        var m = c.getMatrices();
        m.pushMatrix();
        m.mul(new Matrix3x2f(ax, ay, bx, by, ox, oy));
        Random r = new Random(seed);
        boolean[][] land = new boolean[N][N];
        for (int k = 0; k < 5; k++) {
            int x = r.nextInt(N), y = r.nextInt(N), w = 1 + r.nextInt(3), h = 1 + r.nextInt(3);
            for (int i = x; i < Math.min(N, x + w); i++)
                for (int j = y; j < Math.min(N, y + h); j++) land[i][j] = true;
        }
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                int color = land[i][j] ? patch : base;
                if (clouds && r.nextInt(9) == 0) color = 0xF4F8FF;
                c.fill(i, j, i + 1, j + 1, shade(color, light * (0.93f + r.nextFloat() * 0.14f)));
            }
        }
        m.popMatrix();
    }

    private static int shade(int color, float f) {
        int r = Math.min(255, (int) ((color >> 16 & 255) * f));
        int g = Math.min(255, (int) ((color >> 8 & 255) * f));
        int b = Math.min(255, (int) ((color & 255) * f));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
