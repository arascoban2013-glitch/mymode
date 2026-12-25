package dev.dmenu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Saf 3B matematik: kutuları döndürür, ekrana paralelkenar yüzler üretir. Minecraft'a bağlı değildir. */
public final class Rig {
    /** 3x4 dönüşüm matrisi; her işlem sağdan çarpılır. */
    public static final class M {
        float a = 1, b, c, x, d, e = 1, f, y, g, h, i = 1, z;

        public M copy() {
            M m = new M();
            m.a = a; m.b = b; m.c = c; m.x = x; m.d = d; m.e = e; m.f = f; m.y = y; m.g = g; m.h = h; m.i = i; m.z = z;
            return m;
        }

        public M move(float px, float py, float pz) {
            x += a * px + b * py + c * pz;
            y += d * px + e * py + f * pz;
            z += g * px + h * py + i * pz;
            return this;
        }

        public M rx(float deg) {
            float s = sin(deg), k = cos(deg), t;
            t = b; b = t * k + c * s; c = c * k - t * s;
            t = e; e = t * k + f * s; f = f * k - t * s;
            t = h; h = t * k + i * s; i = i * k - t * s;
            return this;
        }

        public M ry(float deg) {
            float s = sin(deg), k = cos(deg), t;
            t = a; a = t * k - c * s; c = t * s + c * k;
            t = d; d = t * k - f * s; f = t * s + f * k;
            t = g; g = t * k - i * s; i = t * s + i * k;
            return this;
        }

        public M rz(float deg) {
            float s = sin(deg), k = cos(deg), t;
            t = a; a = t * k + b * s; b = b * k - t * s;
            t = d; d = t * k + e * s; e = e * k - t * s;
            t = g; g = t * k + h * s; h = h * k - t * s;
            return this;
        }

        public float[] at(float px, float py, float pz) {
            return new float[]{a * px + b * py + c * pz + x, d * px + e * py + f * pz + y, g * px + h * py + i * pz + z};
        }

        private static float sin(float deg) { return (float) Math.sin(Math.toRadians(deg)); }
        private static float cos(float deg) { return (float) Math.cos(Math.toRadians(deg)); }
    }

    /** Ekrandaki yüz: sol üst, sağ üst, sol alt köşe ve dokudaki dikdörtgen. */
    public record Face(Object tex, int u, int v, int uw, int vh, int texW, int texH, boolean flip,
                       float x0, float y0, float x1, float y1, float x2, float y2, int color) {}

    private static final class Group {
        float depth;
        final List<Face> faces = new ArrayList<>();
    }

    private final List<Group> groups = new ArrayList<>();
    private Group current;
    private final float cx, cy, scale;
    /** Sonraki yüzlere uygulanan renk çarpanı ve ekran kaydırması (zırh takma efekti). */
    public int tint = 0xFFFFFF;
    public float shiftX, shiftY;
    /** Kameranın uzaklığı (skin pikseli); küçüldükçe perspektif güçlenir. */
    public float lens = 90;
    /** Hücreler arasında ince çizgi kalmasın diye bindirme (piksel). */
    public float seam = 0.35f;

    private float[] project(float[] p) {
        float f = lens / Math.max(lens * 0.3f, lens - p[2]);
        return new float[]{cx + p[0] * f * scale + shiftX, cy - p[1] * f * scale + shiftY};
    }

    private static float[] between(float[] p, float[] q, float[] r, float a, float b) {
        float[] out = new float[3];
        for (int k = 0; k < 3; k++) out[k] = p[k] + (q[k] - p[k]) * a + (r[k] - p[k]) * b;
        return out;
    }

    public Rig(float cx, float cy, float scale) {
        this.cx = cx;
        this.cy = cy;
        this.scale = scale;
    }

    public void group(M m, float px, float py, float pz) {
        current = new Group();
        current.depth = m.at(px, py, pz)[2];
        groups.add(current);
    }

    public List<Face> faces() {
        List<Group> sorted = new ArrayList<>(groups);
        sorted.sort(Comparator.comparingDouble(g -> g.depth));
        List<Face> out = new ArrayList<>();
        for (Group g : sorted) out.addAll(g.faces);
        return out;
    }

    private void cells(Object tex, int[] t, int texW, int texH, boolean flip, float[] p, float[] q, float[] r, int color) {
        int nx = (t[2] + 3) / 4, ny = (t[3] + 3) / 4;
        for (int i = 0; i < nx; i++) {
            int c0 = i * t[2] / nx, c1 = (i + 1) * t[2] / nx;
            float a0 = c0 / (float) t[2], a1 = c1 / (float) t[2];
            if (flip) {
                float from = 1 - a1;
                a1 = 1 - a0;
                a0 = from;
            }
            for (int j = 0; j < ny; j++) {
                int r0 = j * t[3] / ny, r1 = (j + 1) * t[3] / ny;
                float b0 = r0 / (float) t[3], b1 = r1 / (float) t[3];
                float[] tl = project(between(p, q, r, a0, b0));
                float[] tr = project(between(p, q, r, a1, b0));
                float[] bl = project(between(p, q, r, a0, b1));
                grow(tl, tr);
                grow(tl, bl);
                current.faces.add(new Face(tex, t[0] + c0, t[1] + r0, c1 - c0, r1 - r0, texW, texH, flip,
                        tl[0], tl[1], tr[0], tr[1], bl[0], bl[1], color));
            }
        }
    }

    private void grow(float[] from, float[] to) {
        float dx = to[0] - from[0], dy = to[1] - from[1], len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001f) return;
        to[0] += dx / len * seam;
        to[1] += dy / len * seam;
    }

    /** Yüz sırası: ön, arka, sağ(-x), sol(+x), üst, alt. Dönen: sol üst, sağ üst, sol alt. */
    public static float[][] corners(int face, float x0, float x1, float y0, float y1, float z0, float z1) {
        return switch (face) {
            case 0 -> new float[][]{{x0, y1, z1}, {x1, y1, z1}, {x0, y0, z1}};
            case 1 -> new float[][]{{x1, y1, z0}, {x0, y1, z0}, {x1, y0, z0}};
            case 2 -> new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z0}};
            case 3 -> new float[][]{{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z1}};
            case 4 -> new float[][]{{x0, y1, z0}, {x1, y1, z0}, {x0, y1, z1}};
            default -> new float[][]{{x0, y0, z1}, {x1, y0, z1}, {x0, y0, z0}};
        };
    }

    /** Minecraft kutu doku düzeni: (u,v) başlangıç, w/h/d parçanın boyutu. */
    public static int[] uv(int face, int u, int v, int w, int h, int d) {
        return switch (face) {
            case 0 -> new int[]{u + d, v + d, w, h};
            case 1 -> new int[]{u + d + w + d, v + d, w, h};
            case 2 -> new int[]{u, v + d, d, h};
            case 3 -> new int[]{u + d + w, v + d, d, h};
            case 4 -> new int[]{u + d, v, w, d};
            default -> new int[]{u + d + w, v, w, d};
        };
    }

    /**
     * Kutu çizer. s0..s1 dikey doku dilimi (diz için bacağı ikiye bölmekte kullanılır),
     * grow kutuyu şişirir, mirror sol uzuv zırhı içindir.
     */
    public void box(M m, Object tex, int u, int v, int w, int h, int d, int s0, int s1,
                    float x0, float y0, float z0, float x1, float y1, float z1,
                    float grow, int texW, int texH, boolean mirror, boolean lit) {
        x0 -= grow; y0 -= grow; z0 -= grow; x1 += grow; y1 += grow; z1 += grow;
        for (int face = 0; face < 6; face++) {
            float[][] c = corners(face, x0, x1, y0, y1, z0, z1);
            float[] p = m.at(c[0][0], c[0][1], c[0][2]);
            float[] q = m.at(c[1][0], c[1][1], c[1][2]);
            float[] r = m.at(c[2][0], c[2][1], c[2][2]);
            float[] sp = project(p), sq = project(q), sr = project(r);
            if ((sq[0] - sp[0]) * (sr[1] - sp[1]) - (sq[1] - sp[1]) * (sr[0] - sp[0]) <= 0.05f * scale * scale * uv(face, u, v, w, h, d)[2] * (s1 - s0) * (face < 4 ? 1 : 0.5f)) continue; // arka ya da incecik yüz
            int source = mirror && face == 2 ? 3 : mirror && face == 3 ? 2 : face;
            int[] t = uv(source, u, v, w, h, d);
            if (face < 4) {
                t[1] += s0;
                t[3] = s1 - s0;
            }
            float light = 1f;
            if (lit) { // normal = (sol alt - sol üst) x (sağ üst - sol üst)
                float ux = q[0] - p[0], uy = q[1] - p[1], uz = q[2] - p[2];
                float vx = r[0] - p[0], vy = r[1] - p[1], vz = r[2] - p[2];
                float nx = vy * uz - vz * uy, ny = vz * ux - vx * uz, nz = vx * uy - vy * ux;
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                float dot = (-0.35f * nx + 0.65f * ny + 0.68f * nz) / Math.max(0.001f, len);
                light = Math.min(1f, 0.66f + 0.4f * Math.max(0, dot));
            }
            int red = (int) ((tint >> 16 & 255) * light), green = (int) ((tint >> 8 & 255) * light), blue = (int) ((tint & 255) * light);
            cells(tex, t, texW, texH, mirror, p, q, r, 0xFF000000 | red << 16 | green << 8 | blue);
        }
    }
}
