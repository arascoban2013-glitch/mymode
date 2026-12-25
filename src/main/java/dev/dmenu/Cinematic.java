package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

/** Kamera: dünyaya girerken yukarıdan iniş, çıkarken göğe doğru bakış. */
public final class Cinematic {
    public record Shot(double x, double y, double z, float yaw, float pitch, boolean body) {}
    public static final long FLY = 2600, TOTAL = 7300, LEAVE = 2500;
    private static final double BACK = 4, UP = 2.2, PITCH = 14;
    public static boolean pending;
    private static long start;
    private static boolean leaving;

    public static void begin(boolean exit) {
        pending = false;
        leaving = exit;
        start = Util.getMeasuringTimeMs();
    }

    public static void stop() { start = 0; }

    public static long age() { return Util.getMeasuringTimeMs() - start; }

    public static Shot shot() {
        var player = MinecraftClient.getInstance().player;
        if (start == 0 || player == null) return null;
        long age = age();
        double up = UP, pitch = PITCH, shake = 0;
        if (!leaving && age < FLY) { // yüksekten alçalan kamera
            float p = Util3.smooth(age / (float) FLY);
            up += 36 * (1 - p);
            pitch += 30 * (1 - p);
        } else if (!leaving && age < FLY + 450) {
            shake = Math.sin(age / 18.0) * 0.22 * (1 - (age - FLY) / 450.0);
        } else if (leaving) { // uçan kahramanı takip ederek yukarı bak
            pitch -= 55 * Util3.smooth((age - 900) / 1300f);
        }
        double angle = Math.toRadians(player.getYaw());
        double x = player.getX() - Math.sin(angle) * BACK;
        double z = player.getZ() + Math.cos(angle) * BACK;
        return new Shot(x, player.getY() + up + shake, z, player.getYaw() + 180f, (float) pitch, false);
    }

    /** Ekranda ayakların geleceği nokta ve bir skin pikselinin boyu: {x, y, ölçek}. */
    public static float[] ground(int width, int height) {
        double fov = MinecraftClient.getInstance().options.getFov().getValue();
        double tan = Math.tan(Math.toRadians(fov) / 2), a = Math.toRadians(PITCH);
        double forward = BACK * Math.cos(a) + UP * Math.sin(a), above = BACK * Math.sin(a) - UP * Math.cos(a);
        float feet = (float) (height / 2.0 * (1 - above / forward / tan));
        float block = (float) (height / 2.0 / tan / forward);
        return new float[]{width / 2f, feet, block * 2.1f / 32f};
    }
}
