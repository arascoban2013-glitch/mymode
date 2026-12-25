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
    private static final int PER_PAGE = 6, SIZE = 44;
    private static final float[][] SPOTS = {{.36f, .22f}, {.72f, .30f}, {.40f, .60f}, {.80f, .66f}, {.57f, .42f}, {.90f, .14f}};
    private final Screen parent;
    private CompletableFuture<List<LevelSummary>> worlds;
    private int page;
    private LevelSummary target;
    private long flyStart;
    private boolean launched;
    private String starting;
    private final Map<String, String> types = new HashMap<>();

    /** level.dat içinden dünya türünü okur (düz / engebeli / geniş biyom). */
    private String type(String world) {
        return types.computeIfAbsent(world, name -> {
            var file = client.getLevelStorage().getSavesDirectory().resolve(name).resolve("level.dat");
            try (InputStream in = new GZIPInputStream(Files.newInputStream(file))) {
                String data = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
                if (data.contains("minecraft:flat")) return "dmenu.type.flat";
                if (data.contains("minecraft:amplified")) return "dmenu.type.amplified";
                if (data.contains("minecraft:large_biomes")) return "dmenu.type.large";
            } catch (java.io.IOException e) {
                e.printStackTrace();
            }
            return "";
        });
    }

    public SpaceScreen(Screen parent) {
        super(Text.translatable("dmenu.worlds"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var storage = client.getLevelStorage();
        worlds = CompletableFuture.supplyAsync(storage::getLevelList, Util.getMainWorkerExecutor())
                .thenCompose(storage::loadSummaries);
        addDrawableChild(new GlassButton(width / 2 - 155, height - 26, 150, 20, Text.translatable("dmenu.manage_worlds"),
                () -> client.setScreen(new SelectWorldScreen(this))));
        addDrawableChild(new GlassButton(width / 2 + 5, height - 26, 100, 20, Text.translatable("gui.back"), this::close));
        addDrawableChild(new GlassButton(width / 2 + 110, height - 26, 45, 20, Text.literal(">>"), () -> page++));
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

    private float px(int i) { return SPOTS[i][0] * width; }
    private float py(int i) {
        return SPOTS[i][1] * (height - 40) + (float) Math.sin(Util3.seconds() * 0.8f + i * 1.7f) * 4;
    }

    private boolean over(int i, double x, double y) {
        return Math.abs(x - px(i)) < SIZE / 2.0 && Math.abs(y - py(i)) < SIZE / 2.0;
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
        Tex.sun(c, width - 46, 44, 116);
        Tex.moon(c, 46, 40, 84);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        long now = Util.getMeasuringTimeMs();
        var list = visible();
        LevelSummary hovered = null;
        float hx = 0, hy = 0;
        float planetScale = Math.max(1.8f, Math.min(2.6f, height / 100f));
        for (int i = 0; i < list.size(); i++) {
            LevelSummary w = list.get(i);
            float x = px(i), y = py(i);
            Tex.planet(c, x, y, planetScale, w.getName(), incompatible(w), i);
            if (!type(w.getName()).isEmpty()) spellBook(c, (int) x, (int) (y - SIZE / 2 - 10 + Math.sin(now / 300.0) * 3), now);
            if (target == null && over(i, mouseX, mouseY)) {
                hovered = w;
                hx = x;
                hy = y;
            }
        }

        float time = Util3.seconds();
        float ax = width * 0.13f, ay = height * 0.5f + (float) Math.sin(time * 0.9f) * 4;
        float scale = Math.max(2.4f, height / 68f);
        Figure.Pose pose = Figure.idle(12 + 40 * (float) Math.sin(time * 0.35f), time);
        if (target != null) {
            int i = list.indexOf(target);
            long age = now - flyStart;
            float tx = i < 0 ? width / 2f : px(i), ty = i < 0 ? height / 2f : py(i);
            float sx = ax - 14, sy = ay + 8;
            if (age < 550) { // önce eğil, güç topla
                float p = Util3.smooth(age / 550f);
                ax -= 14 * p;
                ay += 8 * p;
                pose = pose.mix(Figure.crouchLean(70), p);
            } else { // sonra Superman gibi fırla
                if (!launched) {
                    launched = true;
                    client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f));
                }
                float t = Math.min(1f, (age - 550) / 1100f);
                ax = path(sx, tx, t, 0);
                ay = path(sy, ty, t, 40);
                float angle = (float) Math.toDegrees(Math.atan2(ay - path(sy, ty, t + 0.02f, 40), path(sx, tx, t + 0.02f, 0) - ax));
                pose = Figure.crouchLean(70).mix(Figure.fly(90, angle - 10), t / 0.18f);
                for (int k = 1; k < 30; k++) {
                    float q = Math.max(0, t - k * 0.018f);
                    int qx = (int) path(sx, tx, q, 0), qy = (int) path(sy, ty, q, 40);
                    int size = Math.max(1, 8 - k / 4);
                    c.fill(qx, qy, qx + size, qy + size, ((240 - k * 8) << 24) | (k < 10 ? 0xDFF8FF : 0x3C9FD4));
                }
                scale *= 1 - 0.75f * t;
            }
            if (age >= 1650) {
                starting = target.getName();
                target = null;
                client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1f));
            }
        }
        Skins.Info skin = Skins.current();
        Rig rig = new Rig(ax, ay, scale);
        Figure.build(rig, new Figure.Look(skin.texture(), skin.slim(), null), pose);
        Tex.draw(c, rig);

        if (hovered != null) {
            String type = type(hovered.getName());
            Text[] lines = {Text.literal(hovered.getDisplayName()), hovered.getGameMode().getTranslatableName(),
                    Text.literal(new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(hovered.getLastPlayed()))),
                    Text.translatable(incompatible(hovered) ? "dmenu.incompatible" : type.isEmpty() ? "dmenu.click_to_fly" : type)};
            int w = 0;
            for (Text line : lines) w = Math.max(w, textRenderer.getWidth(line));
            int x = Math.max(2, Math.min(width - w - 10, (int) hx - w / 2 - 4));
            int y = Math.max(2, (int) hy - SIZE / 2 - 50);
            c.fill(x, y, x + w + 8, y + 46, 0xEE06121C);
            c.fill(x, y, x + w + 8, y + 1, 0xFFA9E4FF);
            for (int i = 0; i < lines.length; i++) c.drawTextWithShadow(textRenderer, lines[i], x + 4, y + 4 + i * 10, 0xFFFFFFFF);
        }
    }

    @Override
    public void tick() {
        if (starting == null) return;
        String name = starting;
        starting = null;
        Cinematic.pending = true;
        client.createIntegratedServerLoader().start(name, () -> {
            Cinematic.pending = false;
            client.setScreen(this);
        });
    }

    /** Başlangıçtan hedefe hızlanan, yay çizen yol. */
    private static float path(float from, float to, float t, float arc) {
        return from + (to - from) * t * t - (float) Math.sin(t * Math.PI) * arc;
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
        if (target != null || starting != null) return true;
        if (super.mouseClicked(click, doubled)) return true;
        var list = visible();
        for (int i = 0; i < list.size(); i++) {
            if (over(i, click.x(), click.y())) {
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
