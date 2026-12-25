package dev.dmenu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.Random;

/** Dünyadan çıkış: eğil, yukarı uç, sonra oyunun kendi "kaydet ve çık" düğmesini çalıştır. */
public class ExitScreen extends Screen {
    private final ClickableWidget quit;
    private boolean started, hudWasHidden, launched, left;

    public ExitScreen(ClickableWidget quit) {
        super(Text.literal("Çıkış"));
        this.quit = quit;
    }

    @Override
    protected void init() {
        if (started) return;
        started = true;
        hudWasHidden = client.options.hudHidden;
        client.options.hudHidden = true;
        Cinematic.begin(true);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        if (left) return;
        long age = Cinematic.age();
        float[] ground = Cinematic.ground(width, height);
        float scale = ground[2], x = ground[0], y = ground[1] - 16 * scale;
        float height0 = 1 - Util3.clamp((age - 900) / 600f); // yükseldikçe gölge küçülür
        Tex.shadow(c, ground[0], ground[1], 9 * scale * (0.3f + 0.7f * height0), (int) (170 * height0));
        float turn = 35 + 25 * Util3.smooth(age / 900f);
        Figure.Pose stand = Figure.stand(turn), crouch = Figure.crouchLean(turn), pose;
        if (age < 450) {
            pose = stand.mix(crouch, Util3.smooth(age / 450f));
        } else if (age < 900) { // güç topla: ayaklara doğru çekilen ışıklar
            pose = crouch;
            x += (float) Math.sin(age / 14.0) * 1.2f;
            float k = (age - 450) / 450f;
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                int px = (int) (x + Math.cos(a) * (1 - k) * 70), py = (int) (ground[1] + Math.sin(a) * (1 - k) * 24);
                c.fill(px, py, px + 3, py + 3, 0xCCBDF0FF);
            }
        } else {
            float k = (age - 900) / 1100f;
            pose = crouch.mix(Figure.rise(turn + 120 * k), (age - 900) / 160f); // dönerek yükselir
            y -= k * k * height * 1.3f;
            for (int i = 0; i < 36; i++) { // iz
                int size = Math.max(2, 10 - i / 4);
                int py = (int) (y + 16 * scale + i * 7);
                if (py > ground[1]) break;
                c.fill((int) x - size / 2, py, (int) x + size / 2, py + size,
                        ((200 - i * 5) << 24) | (i < 10 ? 0xEAFBFF : 0x6FCBF2));
            }
            if (age < 1500) { // kalkış toz halkası
                float d = (age - 900) / 600f;
                for (int i = 0; i < 32; i++) {
                    double a = i * Math.PI / 16;
                    int px = (int) (ground[0] + Math.cos(a) * d * width * 0.2f), py = (int) (ground[1] + Math.sin(a) * d * height * 0.05f);
                    c.fill(px, py, px + 4, py + 4, ((int) (220 * (1 - d)) << 24) | 0xD8C8A8);
                }
            }
            if (!launched) {
                launched = true;
                client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f));
            }
        }
        Skins.Info skin = Skins.current();
        Rig rig = new Rig(x, y, scale);
        Figure.build(rig, new Figure.Look(skin.texture(), skin.slim(), null), pose);
        Tex.draw(c, rig);

        if (age > 1800) { // uzaya geçiş
            float dark = Util3.clamp((age - 1800) / 600f);
            c.fill(0, 0, width, height, ((int) (255 * dark) << 24) | 0x0B0D17);
            Random stars = new Random(7);
            for (int i = 0; i < 120; i++) {
                int sx = stars.nextInt(width), sy = stars.nextInt(height);
                c.fill(sx, sy, sx + 1, sy + 1, ((int) (230 * dark) << 24) | 0xFFFFFF);
            }
        }
    }

    /** Ayrılma işlemi çizim sırasında değil tikte yapılır. */
    @Override
    public void tick() {
        if (started && !left && Cinematic.age() > Cinematic.LEAVE) leave();
    }

    private void leave() {
        if (left) return;
        left = true;
        client.options.hudHidden = hudWasHidden;
        Cinematic.stop();
        quit.onClick(null, false);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        leave();
        return true;
    }

    @Override
    public void removed() {
        if (started) client.options.hudHidden = hudWasHidden;
        Cinematic.stop();
    }
}
