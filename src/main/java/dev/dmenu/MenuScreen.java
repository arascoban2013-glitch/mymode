package dev.dmenu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Ana menü: karakter yok, sağ üstte yalnızca ikonlar. */
public class MenuScreen extends Screen {
    public MenuScreen() { super(Text.literal("Dungeons Menu")); }

    @Override
    protected void init() {
        Cinematic.pending = false;
        int y = Math.max(56, height / 4);
        int gap = Math.min(30, (height - y - 8) / 6);
        int h = gap - 4;
        y = button(y, gap, h, "menu.singleplayer", () -> client.setScreen(new SpaceScreen(this)));
        y = button(y, gap, h, "menu.multiplayer", () -> client.setScreen(new MultiplayerScreen(this)));
        y = button(y, gap, h, "menu.options", () -> client.setScreen(new OptionsScreen(this, client.options)));
        if (FabricLoader.getInstance().isModLoaded("modmenu")) y = button(y, gap, h, "dmenu.mods", this::openMods);
        y = button(y, gap, h, "dmenu.classic_menu", () -> {
            DungeonsMenu.enabled = false;
            DungeonsMenu.save();
            client.setScreen(new TitleScreen());
        });
        button(y, gap, h, "menu.quit", () -> client.scheduleStop());

        int x = width - 5 * 25 - 3;
        addDrawableChild(GlassButton.icon(x, 6, null, Items.PAINTING, Text.translatable("dmenu.gallery"),
                () -> client.setScreen(new GalleryScreen(this))));
        addDrawableChild(GlassButton.icon(x + 25, 6, null, Items.CHEST, Text.translatable("dmenu.folder"),
                () -> Util.getOperatingSystem().open(DungeonsMenu.BACKGROUNDS)));
        addDrawableChild(GlassButton.icon(x + 50, 6, null, Items.PLAYER_HEAD, Text.translatable("dmenu.skin"),
                () -> client.setScreen(new SkinScreen(this))));
        addDrawableChild(GlassButton.icon(x + 75, 6, "language", Items.BOOK, Text.translatable("options.language"),
                () -> client.setScreen(new LanguageOptionsScreen(this, client.options, client.getLanguageManager()))));
        addDrawableChild(GlassButton.icon(x + 100, 6, "accessibility", Items.SPYGLASS, Text.translatable("options.accessibility"),
                () -> client.setScreen(new AccessibilityOptionsScreen(this, client.options))));
    }

    private int button(int y, int gap, int h, String key, Runnable action) {
        addDrawableChild(new GlassButton(12, y, 150, h, Text.translatable(key), action));
        return y + gap;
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
        context.fillGradient(0, 0, width, 50, 0x88000000, 0x00000000);
        context.fillGradient(0, height - 60, width, height, 0x00000000, 0xAA000000);
        super.render(context, mouseX, mouseY, delta);
        var m = context.getMatrices();
        m.pushMatrix();
        m.translate(87, 28);
        m.scale(2.6f, 2.6f);
        context.drawCenteredTextWithShadow(textRenderer, "MINECRAFT", 0, -4, 0xFFBDF0FF);
        m.popMatrix();
        if (Media.ffmpegMissing) {
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("dmenu.need_ffmpeg"), width / 2, height - 14, 0xFFFFD27F);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
