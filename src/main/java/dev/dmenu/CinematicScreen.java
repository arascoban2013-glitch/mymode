package dev.dmenu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.World;

public class CinematicScreen extends Screen {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private boolean started, hudWasHidden;
    private int clicks;
    private boolean impact;

    public CinematicScreen() { super(Text.literal("İniş")); }

    @Override
    protected void init() {
        if (started) return;
        started = true;
        hudWasHidden = client.options.hudHidden;
        client.options.hudHidden = true;
        Cinematic.begin();
        client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ITEM_ELYTRA_FLYING, 1.4f));
        var key = client.world.getRegistryKey();
        if (key == World.NETHER) client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_PORTAL_TRAVEL, 1f));
        if (key == World.END) client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_END_PORTAL_SPAWN, 1f));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long age = Cinematic.age();
        var key = client.world.getRegistryKey();
        if (age < 1200 && (key == World.NETHER || key == World.END)) portal(context, key == World.NETHER, age);

        if (age < Cinematic.FLIGHT) { // yıldız gibi düşen kahraman
            float t = age / (float) Cinematic.FLIGHT;
            float x = width / 2f + (float) Math.sin(t * 9) * width / 10 * (1 - t);
            float y = height * (0.3f + 0.3f * t);
            for (int i = 0; i < 40; i++) { // rüzgar çizgileri
                int sx = (i * 97) % width;
                int sy = Math.floorMod((int) (i * 53 - age * (0.5f + i % 4 * 0.15f)), height);
                c(context, sx, sy, 1, 18, 0x55FFFFFF);
            }
            for (int i = 1; i < 22; i++) { // kuyruk
                int size = Math.max(2, 18 - i);
                c(context, (int) x - size / 2, (int) y - i * 9, size, size, ((210 - i * 9) << 24) | (i < 8 ? 0xFFF2B0 : 0xFF9A2E));
            }
            Avatar.hero(context, x, y, 3.2f - 1.8f * t, t * 12.57f);
        } else if (age < Cinematic.FLIGHT + 700) { // çakılma: parlama ve şok dalgası
            float t = (age - Cinematic.FLIGHT) / 700f;
            int alpha = (int) (220 * (1 - t));
            context.fill(0, 0, width, height, (alpha << 24) | 0xFFF2C0);
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI / 18;
                c(context, width / 2 + (int) (Math.cos(a) * t * width / 2), height * 2 / 3 + (int) (Math.sin(a) * t * height / 5), 6, 6, (alpha << 24) | 0xFFC04D);
            }
            if (!impact) {
                impact = true;
                client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_GENERIC_EXPLODE, 1f));
            }
        }

        // setler aşağıdan yukarı: tık tık tık
        int shown = age < Cinematic.FLIGHT ? 0 : (int) Math.min(4, (age - Cinematic.FLIGHT) / 350 + 1);
        for (int i = 0; i < shown; i++) {
            var stack = client.player.getEquippedStack(SLOTS[i]);
            if (stack.isEmpty()) continue;
            int x = width - 40, y = height - 40 - i * 22;
            context.fill(x - 3, y - 3, x + 19, y + 19, 0x99000000);
            context.drawItem(stack, x, y);
        }
        if (shown > clicks) {
            clicks = shown;
            if (!client.player.getEquippedStack(SLOTS[shown - 1]).isEmpty()) {
                client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 0.8f + shown * 0.15f));
            }
        }
        if (age > Cinematic.TOTAL) close();
    }

    private static void c(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + h, color);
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
        client.getSoundManager().stopAll();
        client.options.hudHidden = hudWasHidden;
        Cinematic.stop();
    }
}
