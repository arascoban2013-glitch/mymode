package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/** Altın çerçeveli, üstüne gelince parlayan yarı saydam düğme. */
public class GlassButton extends ClickableWidget {
    private final Runnable action;
    private float glow;

    public GlassButton(int x, int y, int w, int h, String label, Runnable action) {
        super(x, y, w, h, Text.literal(label));
        this.action = action;
    }

    @Override
    protected void renderWidget(DrawContext c, int mouseX, int mouseY, float delta) {
        glow += ((isHovered() ? 1f : 0f) - glow) * 0.25f;
        int x = getX() + (int) (glow * 6), y = getY(), r = x + width, b = y + height;
        c.fillGradient(x, y, r, b, 0x99101018, 0xCC000000);
        int gold = ((0x66 + (int) (glow * 0x99)) << 24) | 0xFFC83D;
        c.fill(x, y, r, y + 1, gold);
        c.fill(x, b - 1, r, b, gold);
        c.fill(x, y, x + 2 + (int) (glow * 3), b, gold);
        c.fill(r - 1, y, r, b, gold);
        if (glow > 0.05f) c.fill(x, y, x + (int) (width * glow), b, 0x22FFC83D);
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                x + width / 2, y + (height - 8) / 2, isHovered() ? 0xFFFFE9A8 : 0xFFFFFFFF);
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1f));
        action.run();
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
