package dev.dmenu;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipInputStream;

/** Açılışta bir kez oynayan Mojang Studios videosu. */
public class IntroScreen extends Screen {
    public static boolean done;
    private static final int FPS = 30;
    private final FramePlayer player;
    private long start, opened;
    private boolean ended;

    public IntroScreen() {
        super(Text.literal("Intro"));
        List<byte[]> frames = frames();
        player = new FramePlayer(i -> () -> new ByteArrayInputStream(frames.get(i)), Math.max(1, frames.size()), FPS, false);
        if (frames.isEmpty()) ended = true;
    }

    /** Kareler jar içinde tek bir zip dosyasında (GitHub'a az dosya yüklensin diye). */
    private static List<byte[]> frames() {
        List<byte[]> frames = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(IntroScreen.class.getResourceAsStream("/assets/dungeonsmenu/intro.zip"))) {
            while (zip.getNextEntry() != null) frames.add(zip.readAllBytes());
        } catch (IOException | NullPointerException e) {
            e.printStackTrace();
        }
        return frames;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        if (opened == 0) opened = now;
        c.fill(0, 0, width, height, 0xFF000000);
        long age = start == 0 ? 0 : now - start;
        if (!ended && player.update(age)) {
            if (start == 0) {
                start = now;
                Sounds.intro();
            }
            int w = Math.min(width, height * 16 / 9), h = w * 9 / 16;
            player.draw(c, (width - w) / 2, (height - h) / 2, w, h);
        }
        ended |= age > player.totalMs() + 200 || start == 0 && now - opened > 5000;
    }

    @Override
    public void tick() {
        client.getMusicTracker().stop();
        if (ended) finish();
    }

    private void finish() {
        done = true;
        client.setScreen(new MenuScreen());
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        Sounds.stopIntro();
        finish();
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Sounds.stopIntro();
        finish();
        return true;
    }

    @Override
    public void removed() { player.close(); }
}
