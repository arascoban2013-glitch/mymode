package dev.dmenu;

/** Oyuncu modeli: deri katmanları, dizli bacaklar, zırh ve pozlar. Minecraft'a bağlı değildir. */
public final class Figure {
    /** Açılar derece. Pozitif eğilme öne doğrudur; kol için -90 ileri, -180 baş üstü. */
    public record Pose(float yaw, float pitch, float roll, float lean, float headPitch, float headYaw,
                       float armR, float armRout, float armL, float armLout,
                       float legR, float kneeR, float legL, float kneeL, float legOut) {
        public Pose mix(Pose o, float t) {
            t = Math.max(0, Math.min(1, t));
            return new Pose(l(yaw, o.yaw, t), l(pitch, o.pitch, t), l(roll, o.roll, t), l(lean, o.lean, t),
                    l(headPitch, o.headPitch, t), l(headYaw, o.headYaw, t), l(armR, o.armR, t), l(armRout, o.armRout, t),
                    l(armL, o.armL, t), l(armLout, o.armLout, t), l(legR, o.legR, t), l(kneeR, o.kneeR, t),
                    l(legL, o.legL, t), l(kneeL, o.kneeL, t), l(legOut, o.legOut, t));
        }

        private static float l(float a, float b, float t) { return a + (b - a) * t; }
    }

    public static Pose stand(float yaw) {
        return new Pose(yaw, 4, 0, 0, 0, 0, 0, 6, 0, 6, 0, 0, 0, 0, 1);
    }

    /** Boşlukta süzülür gibi: kollar ve bacaklar hafifçe salınır. */
    public static Pose idle(float yaw, float time) {
        float s = (float) Math.sin(time * 1.3f), h = (float) Math.sin(time * 0.5f);
        return new Pose(yaw, 4, 0, 0, 2 * s, 9 * h, -3 * s, 7 + 2 * s, 3 * s, 7 + 2 * s, -5, 9, 3, 5, 2);
    }

    /** Superman: gövde yatay, kollar ileride. */
    public static Pose fly(float yaw, float roll) {
        return new Pose(yaw, 80, roll, 0, -62, 0, -176, 4, -172, 4, 6, 8, 2, 4, 1);
    }

    /** Gerçek çömelme: dizler bükülür, gövde dik kalır. */
    public static Pose squat(float yaw) {
        return new Pose(yaw, 4, 0, 8, -6, 0, -48, 14, -48, 14, -78, 142, -70, 136, 7);
    }

    /** Fırlamadan önce eğilme. */
    public static Pose crouchLean(float yaw) {
        return new Pose(yaw, 4, 0, 30, -24, 0, 42, 14, 42, 14, -55, 100, -45, 90, 5);
    }

    /** Yukarı uçuş: dimdik, bir kol havada. */
    public static Pose rise(float yaw) {
        return new Pose(yaw, 8, 0, 0, -18, 0, -178, 3, 8, 10, 4, 10, -12, 46, 1);
    }

    /** Takılan zırh parçası; progress 0..1 parçanın yerine oturma durumu. */
    public record Armor(Object tex, Object overlay, int color, float progress) {}

    /** slot: 0 bot, 1 pantolon, 2 göğüslük, 3 miğfer. leggings dokusu pantolon içindir. */
    public record Look(Object skin, boolean slim, Armor[] armor) {}

    public static void build(Rig rig, Look look, Pose p) {
        Rig.M root = new Rig.M().rz(p.roll).ry(p.yaw).rx(p.pitch);
        float hipY = -16 + Math.max(2.5f, Math.max(drop(p.legR, p.kneeR), drop(p.legL, p.kneeL)));
        Rig.M hip = root.copy().move(0, hipY, 0);
        Rig.M torso = hip.copy().rx(p.lean);

        leg(rig, look, hip, p.legR, p.kneeR, -p.legOut, -2, 0, 16, 0, 32, false);
        leg(rig, look, hip, p.legL, p.kneeL, p.legOut, 2, 16, 48, 0, 48, true);

        rig.group(torso, 0, 6, 0);
        skin(rig, torso, look, 16, 16, 8, 12, 4, -4, 0, -2, 0);
        skin(rig, torso, look, 16, 32, 8, 12, 4, -4, 0, -2, 0.3f);
        armor(rig, torso, look, 1, true, 16, 16, 8, 12, 4, 0, 12, -4, 0, -2, 4, 12, 2, 0.5f, false);
        armor(rig, torso, look, 2, false, 16, 16, 8, 12, 4, 0, 12, -4, 0, -2, 4, 12, 2, 1.0f, false);

        Rig.M head = torso.copy().move(0, 12, 0).ry(p.headYaw).rx(p.headPitch);
        rig.group(head, 0, 4, 0);
        skin(rig, head, look, 0, 0, 8, 8, 8, -4, 0, -4, 0);
        skin(rig, head, look, 32, 0, 8, 8, 8, -4, 0, -4, 0.5f);
        armor(rig, head, look, 3, false, 0, 0, 8, 8, 8, 0, 8, -4, 0, -4, 4, 8, 4, 1.05f, false);

        int aw = look.slim ? 3 : 4;
        arm(rig, look, torso.copy().move(-4 - aw / 2f, 10, 0).rx(p.armR).rz(-p.armRout), aw, 40, 16, 40, 32, false);
        arm(rig, look, torso.copy().move(4 + aw / 2f, 10, 0).rx(p.armL).rz(p.armLout), aw, 32, 48, 48, 48, true);
    }

    /** Kalçadan ayağa dikey mesafe. */
    private static float drop(float thigh, float knee) {
        return (float) (6 * Math.cos(Math.toRadians(thigh)) + 6 * Math.cos(Math.toRadians(thigh + knee)));
    }

    private static void arm(Rig rig, Look look, Rig.M m, int w, int u, int v, int ou, int ov, boolean left) {
        float h = w / 2f;
        rig.group(m, 0, -4, 0);
        rig.box(m, look.skin, u, v, w, 12, 4, 0, 12, -h, -10, -2, h, 2, 2, 0, 64, 64, false, true);
        rig.box(m, look.skin, ou, ov, w, 12, 4, 0, 12, -h, -10, -2, h, 2, 2, 0.25f, 64, 64, false, true);
        armor(rig, m, look, 2, false, 40, 16, 4, 12, 4, 0, 12, -2, -10, -2, 2, 2, 2, 1.0f, left);
    }

    private static void leg(Rig rig, Look look, Rig.M hip, float thigh, float knee, float out, float x,
                            int u, int v, int ou, int ov, boolean left) {
        Rig.M up = hip.copy().move(x, 0, 0).rz(out).rx(thigh);
        Rig.M low = up.copy().move(0, -6, 0).rx(knee);
        for (int part = 0; part < 2; part++) {
            Rig.M m = part == 0 ? up : low;
            int s0 = part * 6, s1 = s0 + 6;
            rig.group(m, 0, -3, 0);
            rig.box(m, look.skin, u, v, 4, 12, 4, s0, s1, -2, -6, -2, 2, 0, 2, 0, 64, 64, false, true);
            rig.box(m, look.skin, ou, ov, 4, 12, 4, s0, s1, -2, -6, -2, 2, 0, 2, 0.25f, 64, 64, false, true);
            armor(rig, m, look, 1, true, 0, 16, 4, 12, 4, s0, s1, -2, -6, -2, 2, 0, 2, 0.5f, left);
            armor(rig, m, look, 0, false, 0, 16, 4, 12, 4, s0, s1, -2, -6, -2, 2, 0, 2, 1.0f, left);
        }
    }

    private static void skin(Rig rig, Rig.M m, Look look, int u, int v, int w, int h, int d,
                             float x, float y, float z, float grow) {
        rig.box(m, look.skin, u, v, w, h, d, 0, h, x, y, z, x + w, y + h, z + d, grow, 64, 64, false, true);
    }

    private static void armor(Rig rig, Rig.M m, Look look, int slot, boolean legs, int u, int v, int w, int h, int d,
                              int s0, int s1, float x0, float y0, float z0, float x1, float y1, float z1,
                              float grow, boolean mirror) {
        Armor a = look.armor == null ? null : look.armor[slot];
        if (a == null || a.progress <= 0) return;
        float away = 1 - Math.min(1, a.progress);
        float[][] from = {{-30, 14}, {30, 6}, {-34, -8}, {0, -34}};
        rig.shiftX = from[slot][0] * away * away * 3;
        rig.shiftY = from[slot][1] * away * away * 3;
        rig.tint = a.color;
        rig.box(m, a.tex, u, v, w, h, d, s0, s1, x0, y0, z0, x1, y1, z1, grow, 64, 32, mirror, true);
        if (a.overlay != null) {
            rig.tint = 0xFFFFFF;
            rig.box(m, a.overlay, u, v, w, h, d, s0, s1, x0, y0, z0, x1, y1, z1, grow + 0.02f, 64, 32, mirror, true);
        }
        rig.tint = 0xFFFFFF;
        rig.shiftX = rig.shiftY = 0;
    }

    /** 16'lık küp dünya, etrafında dönen bulut kabuğu ve küçük bulutlar. time saniye. */
    public static void planet(Rig rig, Object earth, Object clouds, float time, float phase) {
        float pitch = 24 + 12 * (float) Math.sin(time * 0.23f + phase);
        float yaw = time * 16 + phase * 57;
        Rig.M m = new Rig.M().rx(pitch).ry(yaw);
        rig.lens = 58;
        rig.seam = 0.9f;
        rig.group(m, 0, 0, 0);
        rig.box(m, earth, 0, 0, 16, 16, 16, 0, 16, -8, -8, -8, 8, 8, 8, 0, 64, 32, false, true);
        Rig.M c = new Rig.M().rx(pitch).ry(yaw * 1.7f + 40);
        rig.seam = 0; // yarı saydam bulutta bindirme çizgi yapar
        rig.box(c, clouds, 0, 0, 16, 16, 16, 0, 16, -8, -8, -8, 8, 8, 8, 1.1f, 64, 32, false, true);
        for (int k = 0; k < 3; k++) { // yörüngedeki bulutlar (beyaz doku: clouds'un (0,0) köşesi)
            Rig.M o = new Rig.M().rz(14 - k * 9).rx(14).ry(time * (24 + k * 5) + k * 127).move(0, k * 4 - 4, 15);
            rig.group(o, 0, 0, 0);
            rig.box(o, clouds, 0, 0, 3, 3, 3, 0, 3, -3, -1, -1.5f, 3, 1, 1.5f, 0, 64, 32, false, true);
            rig.box(o, clouds, 0, 0, 3, 3, 3, 0, 3, -1, 0.5f, -1, 2, 2, 1, 0, 64, 32, false, true);
        }
        rig.seam = 0.35f;
    }
}
