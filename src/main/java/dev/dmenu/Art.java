package dev.dmenu;

/** Küp dünya ve bulut dokuları (64x32 kutu düzeni). Minecraft'a bağlı değildir. */
public final class Art {
    public static int[] earth(long seed, boolean gray) {
        int[] out = new int[64 * 32];
        for (int face = 0; face < 6; face++) {
            int[] t = Rig.uv(face, 0, 0, 16, 16, 16);
            float[][] c = Rig.corners(face, -8, 8, -8, 8, -8, 8);
            for (int px = 0; px < 16; px++) {
                for (int py = 0; py < 16; py++) {
                    float[] p = new float[3];
                    for (int k = 0; k < 3; k++) {
                        p[k] = c[0][k] + (c[1][k] - c[0][k]) * (px + 0.5f) / 16 + (c[2][k] - c[0][k]) * (py + 0.5f) / 16;
                    }
                    float land = noise(p, 8f, seed) * 0.8f + noise(p, 3.5f, seed + 1) * 0.2f;
                    float detail = noise(p, 2f, seed + 2);
                    int color;
                    if (p[1] + detail * 5 > 9.6f && noise(p, 4f, seed + 5) > 0.3f) color = detail > 0.5f ? 0xD6D6DA : 0xC4C4CA; // kutup
                    else if (land > 0.52f && noise(p, 5f, seed + 3) > 0.66f) color = detail > 0.5f ? 0xDDC36E : 0xCDB15A; // çöl
                    else if (land > 0.50f) color = detail > 0.55f ? 0x2FBF2F : detail > 0.35f ? 0x20A322 : 0x158A1B;
                    else color = land > 0.43f ? 0x45BFE0 : detail > 0.5f ? 0x2E9FD0 : 0x2890C4;
                    if (gray) {
                        int g = ((color >> 16 & 255) + (color >> 8 & 255) + (color & 255)) / 3;
                        color = g << 16 | g << 8 | g;
                    }
                    out[(t[1] + py) * 64 + t[0] + px] = 0xFF000000 | color;
                }
            }
        }
        return out;
    }

    public static int[] clouds(long seed) {
        int[] out = new int[64 * 32];
        for (int face = 0; face < 6; face++) {
            int[] t = Rig.uv(face, 0, 0, 16, 16, 16);
            float[][] c = Rig.corners(face, -8, 8, -8, 8, -8, 8);
            for (int px = 0; px < 16; px++) {
                for (int py = 0; py < 16; py++) {
                    float[] p = new float[3];
                    for (int k = 0; k < 3; k++) {
                        p[k] = c[0][k] + (c[1][k] - c[0][k]) * (px + 0.5f) / 16 + (c[2][k] - c[0][k]) * (py + 0.5f) / 16;
                    }
                    p[1] *= 2.4f; // yatay şeritler
                    if (noise(p, 5f, seed + 9) > 0.73f) out[(t[1] + py) * 64 + t[0] + px] = 0xB0FFFFFF;
                }
            }
        }
        for (int y = 0; y < 8; y++) for (int x = 0; x < 12; x++) out[y * 64 + x] = 0xFFF4F8FF; // küçük bulutların dokusu
        return out;
    }

    private static float noise(float[] p, float size, long seed) {
        float x = p[0] / size + 40, y = p[1] / size + 40, z = p[2] / size + 40;
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        float fx = smooth(x - ix), fy = smooth(y - iy), fz = smooth(z - iz);
        float sum = 0;
        for (int k = 0; k < 8; k++) {
            int dx = k & 1, dy = k >> 1 & 1, dz = k >> 2 & 1;
            long h = seed * 0x9E3779B97F4A7C15L + (ix + dx) * 73856093L + (iy + dy) * 19349663L + (iz + dz) * 83492791L;
            h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33;
            float v = (h >>> 40) / (float) (1 << 24);
            sum += v * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
        }
        return sum;
    }

    private static float smooth(float t) { return t * t * (3 - 2 * t); }
}
