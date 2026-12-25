package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Doku yardımcıları, 3B yüzlerin ekrana çizimi, dünya/güneş/ay dokuları. */
public final class Tex {
    private static final Map<String, Identifier> CACHE = new HashMap<>();

    public static Identifier id(String path) { return Identifier.of("dungeonsmenu", path); }

    public static void register(Identifier id, NativeImage image) {
        MinecraftClient.getInstance().getTextureManager()
                .registerTexture(id, new NativeImageBackedTexture(() -> id.toString(), image));
    }

    private static Identifier register(String path, int w, int h, int[] argb) {
        NativeImage image = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) image.setColorArgb(x, y, argb[y * w + x]);
        Identifier id = id(path);
        register(id, image);
        return id;
    }

    public static boolean exists(Identifier id) {
        return MinecraftClient.getInstance().getResourceManager().getResource(id).isPresent();
    }

    public static void draw(DrawContext c, Rig rig) {
        for (Rig.Face f : rig.faces()) {
            var m = c.getMatrices();
            m.pushMatrix();
            m.mul(new Matrix3x2f((f.x1() - f.x0()) / f.uw(), (f.y1() - f.y0()) / f.uw(),
                    (f.x2() - f.x0()) / f.vh(), (f.y2() - f.y0()) / f.vh(), f.x0(), f.y0()));
            c.drawTexture(RenderPipelines.GUI_TEXTURED, (Identifier) f.tex(), 0, 0,
                    f.flip() ? f.u() + f.uw() : f.u(), f.v(), f.uw(), f.vh(),
                    f.flip() ? -f.uw() : f.uw(), f.vh(), f.texW(), f.texH(), f.color());
            m.popMatrix();
        }
    }

    /** Ayak altındaki yumuşak gölge. */
    public static void shadow(DrawContext c, float x, float y, float radius, int alpha) {
        for (int ring = 0; ring < 3; ring++) {
            float rx = radius * (1 - ring * 0.24f), ry = rx * 0.24f;
            for (int dy = (int) -ry; dy <= ry; dy++) {
                int half = (int) (rx * Math.sqrt(Math.max(0, 1 - dy * dy / Math.max(1f, ry * ry))));
                c.fill((int) x - half, (int) y + dy, (int) x + half, (int) y + dy + 1, (alpha / 3) << 24);
            }
        }
    }

    public static void planet(DrawContext c, float x, float y, float scale, String name, boolean gray, float phase) {
        Identifier earth = CACHE.computeIfAbsent("earth:" + name + gray,
                k -> register("earth/" + CACHE.size(), 64, 32, Art.earth(name.hashCode(), gray)));
        Identifier clouds = CACHE.computeIfAbsent("clouds", k -> register("clouds", 64, 32, Art.clouds(7)));
        Rig rig = new Rig(x, y, scale);
        Figure.planet(rig, earth, clouds, Util3.seconds(), phase);
        draw(c, rig);
    }

    /** Oyundaki güneş ve ay dokuları; siyah zemin saydama çevrilir. */
    private static Identifier celestial(String key, String... candidates) {
        return CACHE.computeIfAbsent(key, k -> {
            for (String path : candidates) {
                Identifier source = Identifier.ofVanilla(path);
                var resource = MinecraftClient.getInstance().getResourceManager().getResource(source);
                if (resource.isEmpty()) continue;
                try (InputStream in = resource.get().getInputStream()) {
                    BufferedImage image = ImageIO.read(in);
                    boolean sheet = image.getWidth() == image.getHeight() * 2; // ay evreleri: ilk kare dolunay
                    int w = sheet ? image.getWidth() / 4 : image.getWidth(), h = sheet ? image.getHeight() / 2 : image.getHeight();
                    int[] px = new int[w * h];
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            int color = image.getRGB(x, y);
                            int alpha = Math.min(color >>> 24, Math.max(color >> 16 & 255, Math.max(color >> 8 & 255, color & 255)));
                            px[y * w + x] = alpha << 24 | color & 0xFFFFFF;
                        }
                    }
                    return register(k, w, h, px);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            return null;
        });
    }

    private static void quad(DrawContext c, Identifier id, int x, int y, int size) {
        if (id != null) c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x - size / 2, y - size / 2, 0, 0, size, size, 32, 32, 32, 32, -1);
    }

    public static void sun(DrawContext c, int x, int y, int size) {
        quad(c, celestial("sun", "textures/environment/celestial/sun.png", "textures/environment/sun.png"), x, y, size);
    }

    public static void moon(DrawContext c, int x, int y, int size) {
        quad(c, celestial("moon", "textures/environment/celestial/moon/full_moon.png", "textures/environment/moon_phases.png"), x, y, size);
    }
}
