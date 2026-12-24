package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Oyuncunun skini, kahraman duruşunda. config'de skinUrl varsa o kullanılır. */
public final class Avatar {
    private static final Identifier ID = Identifier.of("dungeonsmenu", "avatar");
    private static CompletableFuture<Path> download;
    private static Supplier<SkinTextures> session;
    private static boolean loaded, failed;

    private static Identifier texture() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!failed && DungeonsMenu.skinUrl.startsWith("https://")) {
            if (download == null) {
                download = CompletableFuture.supplyAsync(() -> {
                    Path file = DungeonsMenu.DIR.resolve("skin.png");
                    try (InputStream in = URI.create(DungeonsMenu.skinUrl).toURL().openStream()) {
                        Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    return file;
                });
            }
            if (!loaded && download.isDone()) {
                try (InputStream in = Files.newInputStream(download.join())) {
                    NativeImage image = NativeImage.read(in);
                    client.getTextureManager().registerTexture(ID, new NativeImageBackedTexture(() -> "avatar", image));
                    loaded = true;
                } catch (Exception e) {
                    failed = true;
                }
            }
            if (loaded) return ID;
        }
        if (session == null) session = client.getSkinProvider().supplySkinTextures(client.getGameProfile(), false);
        return session.get().body().texturePath();
    }

    /** (x, y) gövdenin ortası, s bir skin pikseli, spin radyan. */
    public static void hero(DrawContext c, float x, float y, float s, float spin) {
        Identifier skin = texture();
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.rotate(spin);
        m.scale(s, s);
        // pelerin
        c.fill(-7, -9, 7, 9, 0xFF7A1020);
        c.fill(-9, 3, 9, 15, 0xFF5E0A18);
        limb(c, skin, -2, 5, 4, 20, 0.14f, -2);   // bacaklar açık
        limb(c, skin, 2, 5, 20, 52, -0.14f, -2);
        limb(c, skin, -5, -6, 44, 20, 0.38f, -3); // kollar yanda
        limb(c, skin, 5, -6, 36, 52, -0.38f, -1);
        part(c, skin, -4, -7, 20, 20, 8, 12);
        part(c, skin, -4, -15, 8, 8, 8, 8);
        part(c, skin, -4, -15, 40, 8, 8, 8);      // şapka katmanı
        c.fill(2, -15, 4, 5, 0x44FFE08A);         // yüzüne ve gövdesine vuran ışık
        c.fill(3, -15, 4, 5, 0x77FFF2C0);
        m.popMatrix();
    }

    private static void limb(DrawContext c, Identifier skin, int px, int py, int u, int v, float angle, int dx) {
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(px, py);
        m.rotate(angle);
        part(c, skin, dx, 0, u, v, 4, 12);
        m.popMatrix();
    }

    private static void part(DrawContext c, Identifier skin, int x, int y, int u, int v, int w, int h) {
        c.drawTexture(RenderPipelines.GUI_TEXTURED, skin, x, y, u, v, w, h, w, h, 64, 64, -1);
    }
}
