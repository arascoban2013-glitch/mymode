package dev.dmenu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.option.SkinOptionsScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public class MenuScreen extends Screen {
    private static boolean introDone;
    private static long introStart;

    public MenuScreen() { super(Text.literal("Dungeons Menu")); }

    @Override
    protected void init() {
        Cinematic.pending = false;
        int y = Math.max(56, height / 4);
        int gap = Math.min(32, (height - y - 8) / 6);
        int h = gap - 4;
        y = button(y, gap, h, "Tek Oyunculu", () -> client.setScreen(new SpaceScreen(this)));
        y = button(y, gap, h, "Çok Oyunculu", () -> client.setScreen(new MultiplayerScreen(this)));
        y = button(y, gap, h, "Ayarlar", () -> client.setScreen(new OptionsScreen(this, client.options)));
        if (FabricLoader.getInstance().isModLoaded("modmenu")) y = button(y, gap, h, "Modlar", this::openMods);
        y = button(y, gap, h, "Normal Menü", () -> {
            DungeonsMenu.enabled = false;
            DungeonsMenu.save();
            client.setScreen(new TitleScreen());
        });
        button(y, gap, h, "Çıkış", () -> client.scheduleStop());

        int w = 46, x = width - 5 * (w + 4) - 4;
        square(x, w, "Fotoğraf", () -> client.setScreen(new GalleryScreen(this)));
        square(x += w + 4, w, "Klasör", () -> Util.getOperatingSystem().open(DungeonsMenu.BACKGROUNDS));
        square(x += w + 4, w, "Skin", () -> client.setScreen(new SkinOptionsScreen(this, client.options)));
        square(x += w + 4, w, "Dil", () -> client.setScreen(new LanguageOptionsScreen(this, client.options, client.getLanguageManager())));
        square(x += w + 4, w, "Erişim", () -> client.setScreen(new AccessibilityOptionsScreen(this, client.options)));
    }

    private int button(int y, int gap, int h, String label, Runnable action) {
        addDrawableChild(new GlassButton(12, y, 150, h, label, action));
        return y + gap;
    }

    private void square(int x, int w, String label, Runnable action) {
        addDrawableChild(new GlassButton(x, 6, w, 24, label, action));
    }

    private void openMods() {
        try {
            Object screen = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi")
                    .getMethod("createModsScreen", Screen.class).invoke(null, this);
            client.setScreen((Screen) screen);
        } catch (ReflectiveOperationException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        Slideshow.draw(context, width, height);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!introDone) {
            renderIntro(context);
            return;
        }
        context.fillGradient(0, 0, width, 56, 0xAA000000, 0x00000000);
        context.fillGradient(0, height - 70, width, height, 0x00000000, 0xCC000000);
        Avatar.hero(context, width * 0.72f, height * 0.56f, Math.max(3f, height / 50f), 0);
        super.render(context, mouseX, mouseY, delta);
        title(context, 12 + 75, 32, 2.5f);
    }

    /** Dungeons tarzı açılış: karanlıktan büyüyerek gelen başlık. */
    private void renderIntro(DrawContext context) {
        long now = Util.getMeasuringTimeMs();
        if (introStart == 0) introStart = now;
        float t = Math.min(1f, (now - introStart) / 2500f);
        float ease = 1f - (1f - t) * (1f - t) * (1f - t);
        context.fill(0, 0, width, height, (int) (255 - 120 * ease) << 24);
        title(context, width / 2, height / 2 - 10, 2f + 2f * ease);
        if (t >= 1f && now / 600 % 2 == 0) {
            context.drawCenteredTextWithShadow(textRenderer, "Devam etmek için tıkla", width / 2, height - 40, 0xFFFFFFFF);
        }
    }

    private void title(DrawContext context, int x, int y, float scale) {
        var m = context.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        context.drawCenteredTextWithShadow(textRenderer, "MINECRAFT", 0, -4, 0xFFFFFFFF);
        m.popMatrix();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (!introDone) {
            introDone = true;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (!introDone) {
            introDone = true;
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
