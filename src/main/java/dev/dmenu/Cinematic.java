package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

/** Gökyüzünden yıldız gibi düşüş, ardından oyuncunun önüne iniş. */
public final class Cinematic {
    public record Shot(double x, double y, double z, float yaw, float pitch, boolean body) {}
    public static final long FLIGHT = 4200, TOTAL = 7000;
    public static boolean pending;
    private static long start;

    public static void begin() {
        pending = false;
        start = Util.getMeasuringTimeMs();
    }

    public static void stop() { start = 0; }

    public static long age() { return Util.getMeasuringTimeMs() - start; }

    public static Shot shot() {
        var player = MinecraftClient.getInstance().player;
        if (start == 0 || player == null) return null;
        long age = age();
        if (age < FLIGHT) { // yukarıdan aşağı bakarak düşüş; gövde gizli, düşen figürü ekran çiziyor
            double t = age / (double) FLIGHT;
            double height = 4 + 140 * (1 - t * t);
            float yaw = player.getYaw() + (float) ((1 - t) * 120);
            return new Shot(player.getX(), player.getY() + height, player.getZ(), yaw, 90f, false);
        }
        double angle = Math.toRadians(player.getYaw());
        double shake = age < FLIGHT + 500 ? Math.sin(age / 18.0) * 0.25 * (1 - (age - FLIGHT) / 500.0) : 0;
        double x = player.getX() - Math.sin(angle) * 4;
        double z = player.getZ() + Math.cos(angle) * 4;
        return new Shot(x, player.getY() + 2.2 + shake, z, player.getYaw() + 180f, 14f, true);
    }
}
