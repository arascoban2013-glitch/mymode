package dev.dmenu;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Util;

import java.util.IdentityHashMap;
import java.util.Map;

/** Dünya oluşturma ekranı: dönen dünya; bir ayar değişince büyü kitabı gelip onu büyüler. */
public final class CreateWorldFx {
    private final Map<ClickableWidget, String> seen = new IdentityHashMap<>();
    private long due, cast;

    public static void attach(Screen screen) {
        CreateWorldFx fx = new CreateWorldFx();
        ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) -> fx.render(s, context));
    }

    private void render(Screen screen, DrawContext c) {
        long now = Util.getMeasuringTimeMs();
        for (ClickableWidget widget : Screens.getButtons(screen)) {
            boolean typing = widget instanceof TextFieldWidget;
            String value = typing ? ((TextFieldWidget) widget).getText() : widget.getMessage().getString();
            String before = seen.put(widget, value);
            // yazı yazarken her harfte değil, durunca tetiklenir
            if (before != null && !before.equals(value)) due = now + (typing ? 700 : 0);
        }
        if (due != 0 && now >= due) {
            due = 0;
            cast = now;
            MinecraftClient.getInstance().getSoundManager()
                    .play(PositionedSoundInstance.ui(SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 1f));
        }

        float scale = screen.width >= 500 ? 3f : 2f;
        float x = screen.width - 18 * scale - 4;
        float y = screen.height * 0.5f + (float) Math.sin(Util3.seconds()) * 4;
        long age = cast == 0 ? Long.MAX_VALUE : now - cast;
        if (age < 1700 && age > 450) {
            float glow = (float) Math.sin((age - 450) / 1250.0 * Math.PI);
            for (int k = 3; k > 0; k--) {
                int r = (int) (scale * (9 + k * 2.5f));
                c.fill((int) x - r, (int) y - r, (int) x + r, (int) y + r, ((int) (55 * glow) << 24) | 0xC77DFF);
            }
        }
        Tex.planet(c, x, y, scale, "dmenu-new-world", false, 1.3f);
        if (age >= 2100) return;

        float in = Util3.smooth(age / 450f), out = Util3.smooth((age - 1600) / 500f);
        float bookX = x + (screen.width - x + 30) * (1 - in) + out * (screen.width - x + 30);
        float bookY = y - 18 * scale - 14 - 40 * (1 - in) - out * 40 + (float) Math.sin(age / 120.0) * 2;
        if (age > 450 && age < 1600) {
            for (int i = 0; i < 36; i++) { // kitaptan dünyaya akan büyü
                float p = (age * 0.0017f + i * 0.137f) % 1;
                float ex = x + (float) Math.sin(i * 2.4f) * 8 * scale, ey = y + (float) Math.cos(i * 1.7f) * 7 * scale;
                int px = (int) (bookX + (ex - bookX) * p + Math.sin(p * 9 + i) * 4), py = (int) (bookY + (ey - bookY) * p);
                c.fill(px, py, px + 2, py + 2, ((int) (255 * (1 - p * 0.6f)) << 24) | (i % 3 == 0 ? 0xBDF0FF : 0xC77DFF));
            }
        }
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(bookX, bookY);
        m.scale(scale * 0.7f, scale * 0.7f);
        c.drawItem(new ItemStack(Items.ENCHANTED_BOOK), -8, -8);
        m.popMatrix();
    }
}
