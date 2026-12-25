package dev.dmenu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Skin: hesaptaki, ya da oyuncu adı / link ile seçilen. Seçilen skin yalnızca bu bilgisayarda görünür. */
public final class Skins {
    public record Info(Identifier texture, boolean slim) {}
    private record Download(BufferedImage image, boolean slim) {}

    private static Info custom;
    private static Supplier<SkinTextures> session;
    private static int counter;
    public static String status = "";

    public static Info current() {
        if (custom != null) return custom;
        MinecraftClient client = MinecraftClient.getInstance();
        if (session == null) session = client.getSkinProvider().supplySkinTextures(client.getGameProfile(), false);
        SkinTextures textures = session.get();
        return new Info(textures.body().texturePath(), textures.model() == PlayerSkinType.SLIM);
    }

    public static SkinTextures override(SkinTextures original) {
        Info info = custom;
        if (info == null) return original;
        return new SkinTextures(new AssetInfo.TextureAssetInfo(info.texture(), info.texture()), original.cape(),
                original.elytra(), info.slim() ? PlayerSkinType.SLIM : PlayerSkinType.WIDE, original.secure());
    }

    private static boolean slim(boolean detected) {
        return DungeonsMenu.skinModel.equals("auto") ? detected : DungeonsMenu.skinModel.equals("slim");
    }

    public static void load(String input) {
        DungeonsMenu.skinInput = input.trim();
        DungeonsMenu.save();
        if (DungeonsMenu.skinInput.isEmpty()) {
            custom = null;
            status = "dmenu.skin.account";
            return;
        }
        status = "dmenu.skin.loading";
        String wanted = DungeonsMenu.skinInput;
        CompletableFuture.supplyAsync(() -> fetch(wanted)).thenAccept(found -> MinecraftClient.getInstance().execute(() -> {
            if (!wanted.equals(DungeonsMenu.skinInput)) return;
            if (found == null) {
                status = "dmenu.skin.error";
                return;
            }
            apply(found.image(), slim(found.slim()));
            try {
                ImageIO.write(found.image(), "png", DungeonsMenu.DIR.resolve("skin.png").toFile());
                Files.writeString(DungeonsMenu.DIR.resolve("skin.slim"), String.valueOf(found.slim()));
            } catch (IOException e) {
                e.printStackTrace();
            }
            status = "dmenu.skin.ok";
        }));
    }

    /** Açılışta önbellekteki skini geri yükler. */
    public static void restore() {
        if (DungeonsMenu.skinInput.isEmpty()) return;
        try {
            Path png = DungeonsMenu.DIR.resolve("skin.png"), flag = DungeonsMenu.DIR.resolve("skin.slim");
            if (Files.exists(png) && Files.exists(flag)) {
                BufferedImage image = ImageIO.read(png.toFile());
                if (image != null) {
                    apply(image, slim(Files.readString(flag).equals("true")));
                    return;
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        load(DungeonsMenu.skinInput);
    }

    private static void apply(BufferedImage source, boolean slim) {
        BufferedImage skin = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = skin.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.dispose();
        if (source.getHeight() == 32) { // eski biçim: sol kol ve bacak sağın aynası
            boolean solidHat = true;
            for (int x = 32; x < 64; x++) for (int y = 0; y < 16; y++) solidHat &= (skin.getRGB(x, y) >>> 24) > 127;
            if (solidHat) for (int x = 32; x < 64; x++) for (int y = 0; y < 16; y++) skin.setRGB(x, y, 0);
            mirror(skin, 0, 16, 16, 48);
            mirror(skin, 40, 16, 32, 48);
        }
        Identifier id = Tex.id("skin/" + counter++);
        Tex.register(id, Media.toNative(skin, 64));
        custom = new Info(id, slim);
    }

    private static void mirror(BufferedImage image, int su, int sv, int du, int dv) {
        for (int face = 0; face < 6; face++) {
            int[] from = Rig.uv(face == 2 ? 3 : face == 3 ? 2 : face, su, sv, 4, 12, 4);
            int[] to = Rig.uv(face, du, dv, 4, 12, 4);
            for (int x = 0; x < to[2]; x++) {
                for (int y = 0; y < to[3]; y++) image.setRGB(to[0] + x, to[1] + y, image.getRGB(from[0] + from[2] - 1 - x, from[1] + y));
            }
        }
    }

    private static Download fetch(String input) {
        try {
            if (input.startsWith("https://") || input.startsWith("http://")) {
                String url = input;
                Matcher namemc = Pattern.compile("namemc\\.com/skin/([0-9a-f]+)").matcher(input);
                Matcher mineskin = Pattern.compile("(?:minesk\\.in|mineskin\\.org(?:/skins)?)/([0-9a-fA-F-]{6,36})").matcher(input);
                if (namemc.find()) url = "https://s.namemc.com/i/" + namemc.group(1) + ".png";
                else if (mineskin.find()) url = "https://api.mineskin.org/v2/skins/" + mineskin.group(1);
                byte[] data = get(url);
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(data));
                if (image == null) { // sayfa ya da JSON: içindeki doku adresini bul
                    Matcher m = Pattern.compile("textures\\.minecraft\\.net/texture/[0-9a-f]+")
                            .matcher(new String(data, StandardCharsets.UTF_8));
                    if (!m.find()) return null;
                    image = ImageIO.read(new ByteArrayInputStream(get("https://" + m.group())));
                }
                return check(image, null);
            }
            if (!input.matches("[A-Za-z0-9_]{1,16}")) return null;
            String id = json(get("https://api.mojang.com/users/profiles/minecraft/" + input)).get("id").getAsString();
            JsonObject profile = json(get("https://sessionserver.mojang.com/session/minecraft/profile/" + id));
            String value = profile.getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
            JsonObject skin = json(Base64.getDecoder().decode(value)).getAsJsonObject("textures").getAsJsonObject("SKIN");
            boolean slim = skin.has("metadata") && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
            byte[] png = get(skin.get("url").getAsString().replace("http://", "https://"));
            return check(ImageIO.read(new ByteArrayInputStream(png)), slim);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static Download check(BufferedImage image, Boolean slim) {
        if (image == null || image.getWidth() != 64 || image.getHeight() != 64 && image.getHeight() != 32) return null;
        boolean thin = slim != null ? slim : image.getHeight() == 64 && image.getRGB(54, 20) >>> 24 == 0;
        return new Download(image, thin);
    }

    private static byte[] get(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
        connection.setRequestProperty("User-Agent", "DungeonsMenu/0.4");
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        try (InputStream in = connection.getInputStream()) {
            return in.readNBytes(4 << 20);
        }
    }

    private static JsonObject json(byte[] data) {
        return JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
