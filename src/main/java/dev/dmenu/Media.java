package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.w3c.dom.Node;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** PNG, JPG, GIF veya video (ffmpeg ile karelere ayrılır). Arka planda çözülür. */
public class Media {
    private record Raw(NativeImage image, int delayMs) {}
    private static int counter;

    private static final int VIDEO_FPS = 24;
    public static boolean ffmpegMissing;

    private final CompletableFuture<List<Raw>> future;
    private CompletableFuture<List<Path>> extracted;
    private FramePlayer video;
    private final List<Identifier> ids = new ArrayList<>();
    private final List<Integer> delays = new ArrayList<>();
    private int width, height, totalMs;
    private boolean closed;

    public Media(Path file, int maxWidth) {
        if (isVideo(file)) {
            extracted = CompletableFuture.supplyAsync(() -> extract(file));
            future = CompletableFuture.completedFuture(List.of());
        } else {
            future = CompletableFuture.supplyAsync(() -> decode(file, maxWidth));
        }
    }

    public boolean isDone() { return extracted == null ? future.isDone() : extracted.isDone(); }
    public int totalMs() { return video != null ? video.totalMs() : totalMs; }

    private static boolean isVideo(Path file) {
        return file.getFileName().toString().toLowerCase(java.util.Locale.ROOT).matches(".*\\.(mp4|webm|mkv|mov|avi)");
    }

    private static String ffmpeg() {
        for (String name : new String[]{"ffmpeg.exe", "ffmpeg"}) {
            Path local = DungeonsMenu.DIR.resolve(name);
            if (java.nio.file.Files.isRegularFile(local)) return local.toString();
        }
        return "ffmpeg";
    }

    /** Videoyu bir kez config/dungeonsmenu/cache altına JPG karelerine açar (en fazla 60 sn). */
    private static List<Path> extract(Path file) {
        try {
            String key = file.getFileName().toString().replaceAll("[^A-Za-z0-9]", "_") + "-" + java.nio.file.Files.size(file);
            Path dir = DungeonsMenu.DIR.resolve("cache").resolve(key);
            Path done = dir.resolve("done");
            if (!java.nio.file.Files.exists(done)) {
                java.nio.file.Files.createDirectories(dir);
                Process process = new ProcessBuilder(ffmpeg(), "-y", "-nostdin", "-i", file.toString(), "-an", "-t", "60",
                        "-vf", "fps=" + VIDEO_FPS + ",scale='min(1280,iw)':-2", "-q:v", "4", dir.resolve("%05d.jpg").toString())
                        .redirectErrorStream(true).redirectOutput(dir.resolve("ffmpeg.log").toFile()).start();
                if (process.waitFor() != 0) return List.of();
                java.nio.file.Files.createFile(done);
            }
            try (var files = java.nio.file.Files.list(dir)) {
                return files.filter(p -> p.toString().endsWith(".jpg")).sorted().toList();
            }
        } catch (IOException e) {
            e.printStackTrace();
            ffmpegMissing = true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return List.of();
    }

    private static List<Raw> decode(Path file, int maxWidth) {
        List<Raw> out = new ArrayList<>();
        try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) return out;
            ImageReader reader = readers.next();
            reader.setInput(in);
            if (!reader.getFormatName().equalsIgnoreCase("gif")) {
                out.add(new Raw(toNative(reader.read(0), maxWidth), 0));
            } else {
                int count = reader.getNumImages(true);
                int step = Math.max(1, (count + 149) / 150); // en fazla 150 kare
                Node screen = child(reader.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0"), "LogicalScreenDescriptor");
                BufferedImage canvas = new BufferedImage(num(screen, "logicalScreenWidth"),
                        num(screen, "logicalScreenHeight"), BufferedImage.TYPE_INT_ARGB);
                int delay = 0;
                for (int i = 0; i < count; i++) {
                    BufferedImage frame = reader.read(i);
                    Node meta = reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                    Node pos = child(meta, "ImageDescriptor");
                    Node control = child(meta, "GraphicControlExtension");
                    int x = num(pos, "imageLeftPosition"), y = num(pos, "imageTopPosition");
                    Graphics2D g = canvas.createGraphics();
                    g.drawImage(frame, x, y, null);
                    delay += control == null ? 100 : Math.max(20, num(control, "delayTime") * 10);
                    if (i % step == step - 1 || i == count - 1) {
                        out.add(new Raw(toNative(canvas, Math.min(maxWidth, 640)), delay));
                        delay = 0;
                    }
                    if (control != null && control.getAttributes().getNamedItem("disposalMethod")
                            .getNodeValue().equals("restoreToBackgroundColor")) {
                        g.setComposite(AlphaComposite.Clear);
                        g.fillRect(x, y, frame.getWidth(), frame.getHeight());
                    }
                    g.dispose();
                }
            }
            reader.dispose();
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
        }
        return out;
    }

    private static Node child(Node node, String name) {
        for (Node c = node.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c.getNodeName().equals(name)) return c;
        }
        return null;
    }

    private static int num(Node node, String attribute) {
        return Integer.parseInt(node.getAttributes().getNamedItem(attribute).getNodeValue());
    }

    static NativeImage toNative(BufferedImage src, int maxWidth) {
        int w = Math.min(src.getWidth(), maxWidth);
        int h = Math.max(1, src.getHeight() * w / src.getWidth());
        BufferedImage scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        NativeImage image = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) image.setColorArgb(x, y, scaled.getRGB(x, y));
        }
        return image;
    }

    private void upload() {
        if (closed || !ids.isEmpty() || !future.isDone()) return;
        for (Raw raw : future.join()) {
            Identifier id = Identifier.of("dungeonsmenu", "media/" + counter++);
            width = raw.image().getWidth();
            height = raw.image().getHeight();
            MinecraftClient.getInstance().getTextureManager()
                    .registerTexture(id, new NativeImageBackedTexture(() -> id.toString(), raw.image()));
            ids.add(id);
            delays.add(raw.delayMs());
            totalMs += raw.delayMs();
        }
    }

    /** Alanı kırparak kaplar; pan 0..1 görüntüyü soldan sağa kaydırır. */
    public void draw(DrawContext context, int x, int y, int w, int h, long timeMs, float pan) {
        if (extracted != null) {
            if (video == null && !closed && extracted.isDone() && !extracted.join().isEmpty()) {
                List<Path> frames = extracted.join();
                video = new FramePlayer(i -> () -> java.nio.file.Files.newInputStream(frames.get(i)), frames.size(), VIDEO_FPS, true);
            }
            if (video != null && video.update(timeMs)) video.draw(context, x, y, w, h);
            return;
        }
        upload();
        if (ids.isEmpty()) return;
        int frame = 0;
        if (totalMs > 0) {
            long t = timeMs % totalMs;
            while (frame < ids.size() - 1 && t >= delays.get(frame)) t -= delays.get(frame++);
        }
        int regionW = width, regionH = height;
        if ((long) width * h > (long) height * w) regionW = Math.max(1, height * w / h);
        else regionH = Math.max(1, width * h / w);
        if (pan >= 0) { // biraz yakınlaştır ki kayacak pay kalsın
            regionW = Math.max(1, (int) (regionW * 0.9f));
            regionH = Math.max(1, (int) (regionH * 0.9f));
        }
        float u = (width - regionW) * (pan >= 0 ? pan : 0.5f);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, ids.get(frame), x, y,
                u, (height - regionH) / 2f, w, h, regionW, regionH, width, height, -1);
    }

    public void close() {
        if (closed) return;
        closed = true;
        if (video != null) video.close();
        video = null;
        if (ids.isEmpty()) {
            future.thenAccept(list -> list.forEach(r -> r.image().close()));
        } else {
            ids.forEach(MinecraftClient.getInstance().getTextureManager()::destroyTexture);
            ids.clear();
        }
    }

    public static List<Path> list(Path dir) {
        try (var files = java.nio.file.Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().toLowerCase(java.util.Locale.ROOT)
                    .matches(".*\\.(png|jpe?g|gif|mp4|webm|mkv|mov|avi)")).sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }
}
