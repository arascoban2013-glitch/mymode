package dev.dmenu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

public class DungeonsMenu implements ClientModInitializer {
    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("dungeonsmenu");
    public static final Path BACKGROUNDS = DIR.resolve("backgrounds");
    private static final Path CONFIG = DIR.resolve("config.properties");
    public static boolean enabled = true;
    public static int imageSeconds = 10;
    public static String skinUrl = "";

    @Override
    public void onInitializeClient() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Cinematic.pending && client.world != null && client.player != null
                    && client.currentScreen == null && client.getOverlay() == null) {
                client.setScreen(new CinematicScreen());
            }
            if (enabled && client.getOverlay() == null && client.currentScreen instanceof TitleScreen) {
                client.setScreen(new MenuScreen());
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Özel Menü"), b -> {
                    enabled = true;
                    save();
                }).dimensions(4, 4, 80, 20).build());
            }
        });
    }

    private static void load() {
        try {
            Files.createDirectories(BACKGROUNDS);
            if (Files.exists(CONFIG)) {
                Properties p = new Properties();
                try (var in = Files.newInputStream(CONFIG)) { p.load(in); }
                enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
                imageSeconds = Math.max(3, Integer.parseInt(p.getProperty("imageSeconds", "10")));
                skinUrl = p.getProperty("skinUrl", "").trim();
            } else {
                save();
            }
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("imageSeconds", String.valueOf(imageSeconds));
        p.setProperty("skinUrl", skinUrl);
        try (var out = Files.newOutputStream(CONFIG)) {
            p.store(out, "Dungeons Menu");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
