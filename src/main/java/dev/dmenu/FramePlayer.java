package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntFunction;

/** JPG kare dizisini video gibi oynatır; bellekte yalnızca birkaç kare tutar. */
public final class FramePlayer {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "dungeonsmenu-frames");
        t.setDaemon(true);
        return t;
    });
    private static int counter;

    private final IntFunction<Callable<InputStream>> source;
    private final int count, fps;
    private final boolean loop;
    private final Map<Integer, CompletableFuture<NativeImage>> pending = new HashMap<>();
    private Identifier current, previous;
    private int shown = -1, width, height;

    public FramePlayer(IntFunction<Callable<InputStream>> source, int count, int fps, boolean loop) {
        this.source = source;
        this.count = count;
        this.fps = fps;
        this.loop = loop;
    }

    public int totalMs() { return count * 1000 / fps; }
    public int width() { return width; }
    public int height() { return height; }

    private NativeImage load(int index) {
        try (InputStream in = source.apply(index).call()) {
            return Media.toNative(ImageIO.read(in), 1920);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static void discard(CompletableFuture<NativeImage> future) {
        future.thenAccept(image -> {
            if (image != null) image.close();
        });
    }

    /** timeMs anındaki kareyi dokuya yükler. Gösterilecek kare varsa true. */
    public boolean update(long timeMs) {
        int now = (int) (timeMs * fps / 1000);
        now = loop ? now % count : Math.min(count - 1, now);
        Map<Integer, CompletableFuture<NativeImage>> keep = new HashMap<>();
        for (int k = -2; k < 6; k++) {
            int i = loop ? Math.floorMod(now + k, count) : now + k;
            if (i < 0 || i >= count || i == shown) continue;
            CompletableFuture<NativeImage> future = pending.remove(i);
            if (future == null && k >= 0) {
                int index = i;
                future = CompletableFuture.supplyAsync(() -> load(index), POOL);
            }
            if (future != null) keep.put(i, future);
        }
        pending.values().forEach(FramePlayer::discard);
        pending.clear();
        pending.putAll(keep);
        for (int k = 0; k >= -2; k--) {
            int i = loop ? Math.floorMod(now + k, count) : now + k;
            if (i == shown) break;
            var future = pending.get(i);
            if (future == null || !future.isDone()) continue;
            pending.remove(i);
            NativeImage image = future.join();
            if (image == null) continue;
            width = image.getWidth();
            height = image.getHeight();
            Identifier next = Tex.id("frame/" + counter++);
            Tex.register(next, image);
            if (previous != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(previous);
            previous = current; // bu karede hâlâ kullanılıyor olabilir
            current = next;
            shown = i;
            break;
        }
        return current != null;
    }

    /** Alanı kırparak kaplar. */
    public void draw(DrawContext c, int x, int y, int w, int h) {
        if (current == null) return;
        int rw = width, rh = height;
        if ((long) width * h > (long) height * w) rw = Math.max(1, height * w / h);
        else rh = Math.max(1, width * h / w);
        c.drawTexture(RenderPipelines.GUI_TEXTURED, current, x, y, (width - rw) / 2f, (height - rh) / 2f, w, h, rw, rh, width, height, -1);
    }

    public void close() {
        pending.values().forEach(FramePlayer::discard);
        pending.clear();
        if (current != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(current);
        if (previous != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(previous);
        current = previous = null;
        shown = -1;
    }
}
