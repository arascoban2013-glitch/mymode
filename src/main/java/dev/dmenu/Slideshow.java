package dev.dmenu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.List;

/** Klasördeki dosyaları sırayla gösterir; geçişte ekran kararır, yenisi gelir. */
public final class Slideshow {
    private static final long FADE = 800;
    private static Media current, next;
    private static long start;
    private static int index;
    private static List<Path> files = List.of();
    private static long scanned;

    public static void reload() {
        if (current != null) current.close();
        if (next != null) next.close();
        current = next = null;
        scanned = 0;
        index = 0;
    }

    public static void draw(DrawContext context, int width, int height) {
        long now = Util.getMeasuringTimeMs();
        if (scanned == 0 || now - scanned > 2000) {
            files = Media.list(DungeonsMenu.BACKGROUNDS);
            scanned = now;
        }
        context.fill(0, 0, width, height, 0xFF10141C);
        if (files.isEmpty()) return;
        if (current == null) {
            current = new Media(files.get(index % files.size()), 1280);
            start = now;
        }
        if (files.size() > 1 && next == null) next = new Media(files.get((index + 1) % files.size()), 1280);

        long age = now - start;
        current.draw(context, 0, 0, width, height, age);
        long length = Math.max(DungeonsMenu.imageSeconds * 1000L, current.totalMs());

        float dark = age < FADE ? 1f - age / (float) FADE : 0f;
        if (next != null && next.isDone() && age > length) {
            dark = Math.min(1f, (age - length) / (float) FADE);
            if (age > length + FADE) {
                current.close();
                current = next;
                next = null;
                index++;
                start = now;
                dark = 1f;
            }
        }
        context.fill(0, 0, width, height, (int) (dark * 255) << 24);
    }
}
