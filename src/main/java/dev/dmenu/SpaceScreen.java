package dev.dmenu;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.LevelSummary;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/** Tek oyunculu: her dünya uzayda bir gezegen. */
public class SpaceScreen extends Screen {
    private static final int PER_PAGE = 6, SIZE = 36;
    private static final float[][] SPOTS = {{.36f, .22f}, {.72f, .30f}, {.40f, .60f}, {.80f, .66f}, {.57f, .42f}, {.90f, .14f}};
    private final Screen parent;
    private CompletableFuture<List<LevelSummary>> worlds;
    private int page;
    private LevelSummary target;
    private long flyStart;
    private boolean launched;
    private final Map<String, String> types = new HashMap<>();

    /** level.dat içinden dünya türünü okur (düz / engebeli / geniş biyom). */
    private String type(String world) {
        return types.computeIfAbsent(world, name -> {
            var file = client.getLevelStorage().getSavesDirectory().resolve(name).resolve("level.dat");
            try (InputStream in = new GZIPInputStream(Files.newInputStream(file))) {
                String data = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
                if (data.contains("minecraft:flat")) return "Düz dünya";
                if (data.contains("minecraft:amplified")) return "Engebeli dünya";
                if (data.contains("minecraft:large_biomes")) return "Geniş biyomlar";
            } catch (java.io.IOException e) {
                e.printStackTrace();
            }
            return "";
        });
    }

    public SpaceScreen(Screen parent) {
        super(Text.literal("Dünyalar"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var storage = client.getLevelStorage();
        worlds = CompletableFuture.supplyAsync(storage::getLevelList, Util.getMainWorkerExecutor())
                .thenCompose(storage::loadSummaries);
        addDrawableChild(new GlassButton(width / 2 - 155, height - 26, 150, 20, "Yeni / Düzenle / Sil",
                () -> client.setScreen(new SelectWorldScreen(this))));
        addDrawableChild(new GlassButton(width / 2 + 5, height - 26, 100, 20, "Geri", this::close));
        addDrawableChild(new GlassButton(width / 2 + 110, height - 26, 45, 20, ">>", () -> page++));
    }

    private List<LevelSummary> visible() {
        if (worlds == null || !worlds.isDone() || worlds.isCompletedExceptionally()) return List.of();
        List<LevelSummary> all = new ArrayList<>(worlds.join());
        all.sort((a, b) -> Long.compare(b.getLastPlayed(), a.getLastPlayed()));
        if (page * PER_PAGE >= all.size()) page = 0;
        return all.subList(page * PER_PAGE, Math.min(all.size(), (page + 1) * PER_PAGE));
    }

    private static boolean incompatible(LevelSummary w) {
        return w.isLocked() || w.requiresConversion() || !w.isVersionAvailable() || w.wouldBeDowngraded();
    }

    private int px(int i) { return (int) (SPOTS[i][0] * width) - SIZE / 2; }
    private int py(int i) {
        return (int) (SPOTS[i][1] * (height - 40)) - SIZE / 2 + (int) (Math.sin(Util.getMeasuringTimeMs() / 700.0 + i) * 3);
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0xFF0B0D17);
        long now = Util.getMeasuringTimeMs();
        Random stars = new Random(7);
        for (int i = 0; i < 120; i++) {
            int x = stars.nextInt(width), y = stars.nextInt(height);
            int alpha = (int) (150 + 100 * Math.sin(now / 400.0 + i));
            c.fill(x, y, x + 1, y + 1, (alpha << 24) | (i % 6 == 0 ? 0xFFE066 : 0xFFFFFF));
        }
        CubeArt.cube(c, width - 34, 34, 18, 11, 0xFFB52E, 0xFFE867, false, 0xFFB52E); // güneş
        CubeArt.cube(c, 90, 32, 11, 23, 0xC9CCD6, 0x9A9DAA, false, 0xAAB4FF); // ay
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        long now = Util.getMeasuringTimeMs();
        var list = visible();
        LevelSummary hovered = null;
        int hx = 0, hy = 0;
        for (int i = 0; i < list.size(); i++) {
            LevelSummary w = list.get(i);
            int x = px(i), y = py(i);
            boolean gray = incompatible(w);
            float cx = x + SIZE / 2f, cy = y + SIZE / 2f;
            CubeArt.cube(c, cx, cy, SIZE * 0.6f, w.getName().hashCode(), gray ? 0x777777 : 0x6FB4F5,
                    gray ? 0x9A9A9A : 0x8FCB2E, true, gray ? 0x555555 : 0x6FB4F5);
            if (!type(w.getName()).isEmpty()) spellBook(c, (int) cx, y - 14 + (int) (Math.sin(now / 300.0) * 3), now);
            if (target == null && mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE) {
                hovered = w;
                hx = x;
                hy = y;
            }
        }

        float ax = width * 0.13f, ay = height * 0.46f, scale = Math.max(3f, height / 60f), spin = 0;
        if (target != null) {
            int i = list.indexOf(target);
            long age = now - flyStart;
            float tx = i < 0 ? width / 2f : px(i) + SIZE / 2f, ty = i < 0 ? height / 2f : py(i) + SIZE / 2f;
            if (age < 600) { // önce azıcık geri çekil
                float p = (float) Math.sin(age / 600f * Math.PI / 2);
                ax -= 28 * p;
                ay += 14 * p;
                spin = -0.3f * p;
            } else { // sonra kayan yıldız gibi fırla
                if (!launched) {
                    launched = true;
                    client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f));
                }
                float t = Math.min(1f, (age - 600) / 1100f), e = t * t;
                float sx = ax - 28, sy = ay + 14;
                ax = sx + (tx - sx) * e;
                ay = sy + (ty - sy) * e - (float) Math.sin(t * Math.PI) * 40;
                for (int k = 1; k < 30; k++) {
                    float q = Math.max(0, t - k * 0.018f), qe = q * q;
                    int qx = (int) (sx + (tx - sx) * qe);
                    int qy = (int) (sy + (ty - sy) * qe - Math.sin(q * Math.PI) * 40);
                    int size = Math.max(1, 8 - k / 4);
                    c.fill(qx, qy, qx + size, qy + size, ((240 - k * 8) << 24) | (k < 10 ? 0xFFF2B0 : 0xFF9A2E));
                }
                scale *= 1 - 0.85f * t;
                spin = 1.2f * t;
            }
            if (age >= 1700) {
                String name = target.getName();
                target = null;
                client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1f));
                Cinematic.pending = true;
                client.createIntegratedServerLoader().start(name, () -> {
                    Cinematic.pending = false;
                    client.setScreen(this);
                });
                return;
            }
        }
        Avatar.hero(c, ax, ay, scale, spin);

        if (hovered != null) {
            String[] lines = {hovered.getDisplayName(), hovered.getGameMode().getTranslatableName().getString(),
                    new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(hovered.getLastPlayed())),
                    incompatible(hovered) ? "Uyumsuz sürüm" : type(hovered.getName()).isEmpty() ? "Tıkla ve uç!" : type(hovered.getName())};
            int w = 0;
            for (String line : lines) w = Math.max(w, textRenderer.getWidth(line));
            int x = Math.max(2, Math.min(width - w - 10, hx + SIZE / 2 - w / 2 - 4));
            int y = Math.max(2, hy - 50);
            c.fill(x, y, x + w + 8, y + 46, 0xEE000000);
            for (int i = 0; i < lines.length; i++) c.drawTextWithShadow(textRenderer, lines[i], x + 4, y + 4 + i * 10, 0xFFFFFFFF);
        }
    }

    private void spellBook(DrawContext c, int x, int y, long now) {
        c.fill(x - 10, y - 6, x + 10, y + 7, 0xFF6B2FA0);
        c.fill(x - 8, y - 5, x - 1, y + 4, 0xFFF3E9C8);
        c.fill(x + 1, y - 5, x + 8, y + 4, 0xFFF3E9C8);
        for (int k = 0; k < 8; k++) { // dünyaya inen büyü parçacıkları
            int fall = (int) ((now / 30 + k * 7) % 26);
            int sx = x - 12 + (k * 11) % 24;
            c.fill(sx, y + 8 + fall, sx + 2, y + 10 + fall, ((255 - fall * 8) << 24) | 0xC77DFF);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (target != null) return true;
        if (super.mouseClicked(click, doubled)) return true;
        var list = visible();
        for (int i = 0; i < list.size(); i++) {
            int x = px(i), y = py(i);
            if (click.x() >= x && click.x() < x + SIZE && click.y() >= y && click.y() < y + SIZE) {
                if (incompatible(list.get(i))) { // vanilla uyarıları için klasik liste
                    client.setScreen(new SelectWorldScreen(this));
                } else {
                    target = list.get(i);
                    flyStart = Util.getMeasuringTimeMs();
                    launched = false;
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void close() { client.setScreen(parent); }
}
