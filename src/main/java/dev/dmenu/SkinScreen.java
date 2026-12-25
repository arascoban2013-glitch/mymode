package dev.dmenu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Oyuncu adı ya da skin linki yazılır; yanda 3B önizleme döner. */
public class SkinScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget field;

    public SkinScreen(Screen parent) {
        super(Text.translatable("dmenu.skin"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = Math.min(230, width * 3 / 5 - 10), x = width - w - 10, y = height / 2 - 50;
        String typed = field == null ? DungeonsMenu.skinInput : field.getText();
        field = new TextFieldWidget(textRenderer, x, y, w, 20, title);
        field.setMaxLength(256);
        field.setText(typed);
        field.setPlaceholder(Text.translatable("dmenu.skin.hint"));
        addDrawableChild(field);
        addDrawableChild(new GlassButton(x, y + 26, w, 20, Text.translatable("dmenu.skin.apply"),
                () -> Skins.load(field.getText())));
        addDrawableChild(new GlassButton(x, y + 50, w, 20, model(), () -> {
            DungeonsMenu.skinModel = switch (DungeonsMenu.skinModel) {
                case "auto" -> "wide";
                case "wide" -> "slim";
                default -> "auto";
            };
            Skins.load(field.getText());
            clearAndInit();
        }));
        addDrawableChild(new GlassButton(x, y + 74, w, 20, Text.translatable("dmenu.skin.reset"), () -> {
            field.setText("");
            Skins.load("");
        }));
        addDrawableChild(new GlassButton(x, y + 98, w, 20, Text.translatable("gui.back"), this::close));
    }

    private static Text model() {
        return Text.translatable("dmenu.skin.model." + DungeonsMenu.skinModel);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        c.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFBDF0FF);
        c.drawCenteredTextWithShadow(textRenderer, Text.translatable("dmenu.skin.note"), width / 2, height - 14, 0xFFB8C4CC);
        if (!Skins.status.isEmpty()) {
            c.drawCenteredTextWithShadow(textRenderer, Text.translatable(Skins.status), width / 2, 28, 0xFFFFE9A8);
        }
        float time = Util3.seconds();
        Skins.Info skin = Skins.current();
        Rig rig = new Rig(width * 0.2f, height * 0.52f + (float) Math.sin(time * 0.9f) * 3, Math.max(2.5f, height / 55f));
        Figure.build(rig, new Figure.Look(skin.texture(), skin.slim(), null), Figure.idle(time * 24 % 360, time));
        Tex.draw(c, rig);
    }

    @Override
    public void close() { client.setScreen(parent); }
}
