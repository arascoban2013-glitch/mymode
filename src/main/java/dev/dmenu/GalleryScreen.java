package dev.dmenu;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** F2 ekran görüntüleri. */
public class GalleryScreen extends Screen {
    private static final int PER_PAGE = 9;
    private final Screen parent;
    private final List<Path> files = new ArrayList<>();
    private final List<Media> thumbs = new ArrayList<>();
    private int page;
    private Path selected;
    private Media large;

    public GalleryScreen(Screen parent) {
        super(Text.translatable("dmenu.gallery"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        files.clear();
        files.addAll(Media.list(client.runDirectory.toPath().resolve("screenshots")));
        Collections.reverse(files);
        loadPage();
        addDrawableChild(new GlassButton(8, height - 28, 60, 20, Text.translatable("dmenu.back"), this::close));
        addDrawableChild(new GlassButton(width / 2 - 66, height - 28, 30, 20, Text.literal("<"), () -> turn(-1)));
        addDrawableChild(new GlassButton(width / 2 + 36, height - 28, 30, 20, Text.literal(">"), () -> turn(1)));
        addDrawableChild(new GlassButton(width - 128, height - 28, 120, 20, Text.translatable("dmenu.add_background"), this::addToBackgrounds));
    }

    private void turn(int by) {
        int pages = Math.max(1, (files.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.floorMod(page + by, pages);
        select(null);
        loadPage();
    }

    private void loadPage() {
        thumbs.forEach(Media::close);
        thumbs.clear();
        for (int i = page * PER_PAGE; i < Math.min(files.size(), (page + 1) * PER_PAGE); i++) {
            thumbs.add(new Media(files.get(i), 240));
        }
    }

    private void select(Path file) {
        if (large != null) large.close();
        selected = file;
        large = file == null ? null : new Media(file, 1280);
    }

    private void addToBackgrounds() {
        if (selected == null) return;
        try {
            Path target = DungeonsMenu.BACKGROUNDS.resolve(selected.getFileName());
            if (!Files.exists(target)) Files.copy(selected, target);
            Slideshow.reload();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private int cellW() { return (width - 32) / 3; }
    private int cellH() { return (height - 70) / 3; }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        Slideshow.draw(context, width, height);
        context.fill(0, 0, width, height, 0xAA000000);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFFFF);
        if (large != null) {
            large.draw(context, 24, 30, width - 48, height - 66, 0, -1);
            return;
        }
        for (int i = 0; i < thumbs.size(); i++) {
            thumbs.get(i).draw(context, 16 + i % 3 * cellW() + 3, 30 + i / 3 * cellH() + 3, cellW() - 6, cellH() - 6, 0, -1);
        }
        if (files.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("dmenu.no_screenshots"), width / 2, height / 2, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        if (large != null) {
            select(null);
            return true;
        }
        double x = click.x() - 16, y = click.y() - 30;
        if (x < 0 || y < 0 || x >= cellW() * 3 || y >= cellH() * 3) return false;
        int i = page * PER_PAGE + (int) (y / cellH()) * 3 + (int) (x / cellW());
        if (i >= files.size()) return false;
        select(files.get(i));
        return true;
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() {
        thumbs.forEach(Media::close);
        thumbs.clear();
        select(null);
    }
}
