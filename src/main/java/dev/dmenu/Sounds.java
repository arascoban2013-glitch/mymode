package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.random.Random;

public final class Sounds {
    private static final class Clip extends MovingSoundInstance {
        Clip(String name, SoundCategory category, float volume, float pitch, boolean loop) {
            super(SoundEvent.of(Tex.id(name)), category, Random.create());
            this.volume = volume;
            this.pitch = pitch;
            this.repeat = loop;
            this.repeatDelay = 0;
            this.relative = true;
            this.attenuationType = SoundInstance.AttenuationType.NONE;
        }

        @Override
        public void tick() {}
    }

    private static Clip wind, intro;
    private static int windWait;

    private static void play(Clip clip) { MinecraftClient.getInstance().getSoundManager().play(clip); }

    public static void hover() { play(new Clip("hover", SoundCategory.MASTER, 0.35f, 1f, false)); }

    public static void intro() {
        intro = new Clip("intro", SoundCategory.MASTER, 1f, 1f, false);
        play(intro);
    }

    public static void stopIntro() {
        if (intro != null) MinecraftClient.getInstance().getSoundManager().stop(intro);
        intro = null;
    }

    /** Her tikte çağrılır: menülerde rüzgar döner, dünyada susar. */
    public static void wind(boolean on) {
        var manager = MinecraftClient.getInstance().getSoundManager();
        if (!on || DungeonsMenu.windVolume <= 0) {
            if (wind != null) manager.stop(wind);
            wind = null;
        } else if (--windWait <= 0 && (wind == null || !manager.isPlaying(wind))) {
            wind = new Clip("wind", SoundCategory.AMBIENT, DungeonsMenu.windVolume, 1f, true);
            manager.play(wind);
            windWait = 40;
        }
    }
}
