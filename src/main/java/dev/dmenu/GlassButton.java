package dev.dmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Allay mavisi düğme; yazılı ya da ikonlu. */
public class GlassButton extends ClickableWidget {
    private final Runnable action;
    private Identifier sprite;
    private ItemStack item;
    private float glow;

    public GlassButton(int x, int y, int w, int h, Text label, Runnable action) {
        super(x, y, w, h, label);
        this.action = action;
    }

    /** Yalnızca ikon; adı üstüne gelince görünür. sprite kaynakta yoksa eşya çizilir. */
    public static GlassButton icon(int x, int y, String sprite, Item fallback, Text name, Runnable action) {
        GlassButton button = new GlassButton(x, y, 22, 22, name, action);
        Identifier id = sprite == null ? null : Identifier.ofVanilla("textures/gui/sprites/icon/" + sprite + ".png");
        if (id != null && Tex.exists(id)) button.sprite = id;
        else button.item = new ItemStack(fallback);
        button.setTooltip(Tooltip.of(name));
        return button;
    }

    @Override
    protected void renderWidget(DrawContext c, int mouseX, int mouseY, float delta) {
        glow += ((isHovered() ? 1f : 0f) - glow) * 0.25f;
        boolean icon = sprite != null || item != null;
        int x = getX() + (icon ? 0 : (int) (glow * 6)), y = getY(), r = x + width, b = y + height;
        c.fillGradient(x, y, r, b, isHovered() ? 0xF05FCBF2 : 0xD83C9FD4, isHovered() ? 0xF0318FCB : 0xD8246A9F);
        int edge = isHovered() ? 0xFFF0FCFF : 0xFFA9E4FF;
        c.fill(x, y, r, y + 1, edge);
        c.fill(x, b - 1, r, b, 0xFF12456B);
        c.fill(x, y, x + 1, b, edge);
        c.fill(r - 1, y, r, b, 0xFF12456B);
        c.fill(x + 2, y + 2, r - 2, y + 3, 0x66FFFFFF);
        if (sprite != null) {
            c.drawTexture(RenderPipelines.GUI_TEXTURED, sprite, x + (width - 15) / 2, y + (height - 15) / 2, 0, 0, 15, 15, 15, 15, 15, 15, -1);
        } else if (item != null) {
            c.drawItem(item, x + (width - 16) / 2, y + (height - 16) / 2);
        } else {
            c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                    x + width / 2, y + (height - 8) / 2, 0xFFFFFFFF);
        }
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
