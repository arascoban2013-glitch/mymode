package dev.dmenu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/** Superman pozuyla iniş, çömelme, kalkış, zırhların teker teker takılması. */
public class CinematicScreen extends Screen {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private static final long ARMOR = Cinematic.FLY + 1700, STEP = 450, SNAP = 320;
    private final Identifier[] armor = new Identifier[4], overlay = new Identifier[4];
    private final int[] color = new int[4];
    private boolean started, hudWasHidden, impact;
    private int clicks;
    private PositionedSoundInstance flight;

    public CinematicScreen() { super(Text.literal("İniş")); }

    @Override
    protected void init() {
        if (started) return;
        started = true;
        hudWasHidden = client.options.hudHidden;
        client.options.hudHidden = true;
        loadArmor();
        Cinematic.begin(false);
        flight = PositionedSoundInstance.ui(SoundEvents.ITEM_ELYTRA_FLYING, 1.4f);
        client.getSoundManager().play(flight);
        var key = client.world.getRegistryKey();
        if (key == World.NETHER) client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_PORTAL_TRAVEL, 1f));
        if (key == World.END) client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_END_PORTAL_SPAWN, 1f));
    }

    /** Üzerindeki zırh; hiç yoksa (ayar kapalı değilse) yalnızca sahne için gösterilen set. */
    private void loadArmor() {
        String[] material = new String[4];
        boolean any = false;
        for (int i = 0; i < 4; i++) {
            var stack = client.player.getEquippedStack(SLOTS[i]);
            if (stack.isEmpty()) continue;
            material[i] = material(Registries.ITEM.getId(stack.getItem()).getPath());
            any |= material[i] != null;
        }
        for (int i = 0; i < 4; i++) {
            String name = any ? material[i] : DungeonsMenu.introArmor;
            if (name == null || name.equals("none")) continue;
            String folder = "textures/entity/equipment/" + (i == 1 ? "humanoid_leggings/" : "humanoid/");
            Identifier texture = Identifier.ofVanilla(folder + name + ".png");
            if (!Tex.exists(texture)) continue;
            armor[i] = texture;
            color[i] = name.equals("leather") ? 0xA06540 : 0xFFFFFF;
            Identifier extra = Identifier.ofVanilla(folder + name + "_overlay.png");
            if (Tex.exists(extra)) overlay[i] = extra;
        }
    }

    private static String material(String item) {
        int cut = item.lastIndexOf('_');
        if (cut < 0 || !item.substring(cut + 1).matches("helmet|chestplate|leggings|boots")) return null;
        String name = item.substring(0, cut);
        return name.equals("golden") ? "gold" : name.equals("turtle") ? "turtle_scute" : name;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long age = Cinematic.age();
        var key = client.world.getRegistryKey();
        if (age < 1200 && (key == World.NETHER || key == World.END)) portal(c, key == World.NETHER, age);

        float[] ground = Cinematic.ground(width, height);
        float scale = ground[2], x = ground[0], y = ground[1] - 16 * scale;
        // ayağa kalkınca bakış kahramanın etrafında döner, zırhlar her açıdan görünür
        float orbit = Util3.smooth((age - ARMOR + 500) / 1300f), back = Util3.smooth((age - ARMOR - 1300) / 1100f);
        float yaw = 35 - 80 * orbit + 60 * back;
        float near = Util3.clamp(age / (float) Cinematic.FLY);
        Tex.shadow(c, x, ground[1], 9 * scale * (0.3f + 0.7f * near), (int) (170 * near));
        Figure.Pose stand = Figure.stand(yaw), pose;
        if (age < Cinematic.FLY) { // sol üstten süzülerek gel
            float p = age / (float) Cinematic.FLY;
            float tx = x, ty = y;
            x = flightX(p, tx);
            y = flightY(p, ty);
            scale *= 0.55f + 0.45f * p;
            pose = Figure.fly(90, -34);
            if (p > 0.72f) pose = pose.mix(stand, Util3.smooth((p - 0.72f) / 0.28f));
            for (int i = 1; i < 28; i++) {
                float q = p - i * 0.012f;
                if (q < 0) break;
                int size = Math.max(1, 9 - i / 3);
                int qx = (int) flightX(q, tx), qy = (int) flightY(q, ty);
                c.fill(qx - size / 2, qy - size / 2, qx + size / 2 + 1, qy + size / 2 + 1,
                        ((150 - i * 5) << 24) | (i < 9 ? 0xEAFBFF : 0x6FCBF2));
            }
            for (int i = 0; i < 40; i++) { // rüzgar çizgileri
                int sx = (i * 97) % width;
                int sy = Math.floorMod((int) (i * 53 - age * (0.5f + i % 4 * 0.15f)), height);
                c.fill(sx, sy, sx + 1, sy + 18, 0x44FFFFFF);
            }
        } else {
            long t = age - Cinematic.FLY;
            Figure.Pose squat = Figure.squat(yaw);
            if (t < 130) pose = stand.mix(squat, t / 130f);
            else if (t < 900) pose = squat;
            else pose = squat.mix(stand, Util3.smooth((t - 900) / 800f));
            if (t < 800) shockwave(c, x, ground[1], t / 800f);
            if (!impact) {
                impact = true;
                client.getSoundManager().stop(flight);
                client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_GENERIC_EXPLODE, 1f));
            }
        }

        Figure.Armor[] worn = new Figure.Armor[4];
        int landed = 0;
        for (int i = 0; i < 4; i++) {
            float progress = Util3.clamp((age - ARMOR - i * STEP) / (float) SNAP);
            if (armor[i] != null && progress > 0) worn[i] = new Figure.Armor(armor[i], overlay[i], color[i], progress);
            if (progress >= 1) landed = i + 1;
        }
        if (landed > clicks) {
            clicks = landed;
            if (armor[landed - 1] != null) {
                client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 0.8f + landed * 0.15f));
            }
        }
        Skins.Info skin = Skins.current();
        Rig rig = new Rig(x, y, scale);
        Figure.build(rig, new Figure.Look(skin.texture(), skin.slim(), worn), pose);
        Tex.draw(c, rig);

        long flash = age - (Cinematic.TOTAL - 300);
        if (flash > 0) c.fill(0, 0, width, height, ((int) (150 * Util3.clamp(flash / 300f)) << 24) | 0xEAFBFF);
    }

    @Override
    public void tick() {
        if (started && Cinematic.age() > Cinematic.TOTAL) close();
    }

    private float flightX(float p, float to) {
        float from = -width * 0.08f;
        return from + (to - from) * (1 - (1 - p) * (1 - p));
    }

    private float flightY(float p, float to) {
        float from = -height * 0.1f;
        return from + (to - from) * p * (0.4f + 0.6f * p);
    }

    private void shockwave(DrawContext c, float x, float y, float k) {
        int alpha = (int) (230 * (1 - k));
        if (k < 0.3f) c.fill(0, 0, width, height, ((int) (150 * (1 - k / 0.3f)) << 24) | 0xFFFFFF);
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24;
            int px = (int) (x + Math.cos(a) * k * width * 0.34f);
            int py = (int) (y + Math.sin(a) * k * height * 0.08f - (i % 3) * k * 14);
            int size = 3 + i % 4;
            c.fill(px, py, px + size, py + size, (alpha << 24) | (i % 2 == 0 ? 0xD8C8A8 : 0xBDF0FF));
        }
    }

    private void portal(DrawContext context, boolean nether, long age) {
        int alpha = (int) (255 * (1 - age / 1200f));
        int w = width / 4, h = height / 2, x = width / 2 - w / 2, y = height / 4;
        context.fill(x - 10, y - 10, x + w + 10, y + h + 10, (alpha << 24) | (nether ? 0x1B1029 : 0xC9D89A));
        context.fill(x, y, x + w, y + h, (alpha << 24) | (nether ? 0x8A2BE2 : 0x05010F));
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        close(); // herhangi bir tuş sahneyi geçer
        return true;
    }

    @Override
    public void removed() {
        client.getSoundManager().stop(flight);
        client.options.hudHidden = hudWasHidden;
        Cinematic.stop();
    }
}
