package dev.dmenu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class DungeonsMenu implements ClientModInitializer {
    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("dungeonsmenu");
    public static final Path BACKGROUNDS = DIR.resolve("backgrounds");
    private static final Path CONFIG = DIR.resolve("config.properties");
    public static boolean enabled = true;
    public static int imageSeconds = 10;
    public static String skinInput = "";
    public static String skinModel = "auto";
    /** Üzerinde zırh yoksa iniş sahnesinde gösterilen set; "none" kapatır. */
    public static String introArmor = "diamond";
    public static float windVolume = 0.5f;

    private boolean restored, wasInWorld;

    @Override
    public void onInitializeClient() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!restored) {
                restored = true;
                Skins.restore();
            }
            if (Cinematic.pending && client.world != null && client.player != null
                    && client.currentScreen == null && client.getOverlay() == null) {
                client.setScreen(new CinematicScreen());
            }
            if (client.world != null) IntroScreen.done = true;
            if (client.world != null && client.isInSingleplayer()) wasInWorld = true;
            if (enabled && client.getOverlay() == null && client.currentScreen instanceof TitleScreen) {
                if (!IntroScreen.done) {
                    client.setScreen(new IntroScreen());
                } else if (wasInWorld) { // dünyadan çıkınca tek oyunculu menüsüne dön
                    wasInWorld = false;
                    client.setScreen(new SpaceScreen(new MenuScreen()));
                } else {
                    client.setScreen(new MenuScreen());
                }
            }
            Sounds.wind(enabled && IntroScreen.done && client.world == null && client.getOverlay() == null);
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.translatable("dmenu.custom_menu"), b -> {
                    enabled = true;
                    save();
                }).dimensions(4, 4, 80, 20).build());
            }
            if (!enabled) return;
            if (screen instanceof CreateWorldScreen) CreateWorldFx.attach(screen);
            if (screen instanceof GameMenuScreen && client.isInSingleplayer()) replaceQuit(screen);
        });
    }

    /** "Kaydet ve çık" düğmesinin yerine, önce uçuş sahnesini oynatan bir kopya koyar. */
    private static void replaceQuit(Screen screen) {
        List<ClickableWidget> buttons = Screens.getButtons(screen);
        for (ClickableWidget quit : new ArrayList<>(buttons)) {
            if (quit.getMessage().getContent() instanceof TranslatableTextContent text && text.getKey().equals("menu.returnToMenu")) {
                quit.visible = false;
                buttons.add(ButtonWidget.builder(quit.getMessage(),
                                b -> net.minecraft.client.MinecraftClient.getInstance().setScreen(new ExitScreen(quit)))
                        .dimensions(quit.getX(), quit.getY(), quit.getWidth(), quit.getHeight()).build());
            }
        }
    }

    private static void load() {
        try {
            Files.createDirectories(BACKGROUNDS);
            if (Files.exists(CONFIG)) {
                Properties p = new Properties();
                try (var in = Files.newInputStream(CONFIG)) { p.load(in); }
                enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
                imageSeconds = Math.max(3, Integer.parseInt(p.getProperty("imageSeconds", "10")));
                skinInput = p.getProperty("skinInput", p.getProperty("skinUrl", "")).trim();
                skinModel = p.getProperty("skinModel", "auto");
                introArmor = p.getProperty("introArmor", "diamond").trim();
                windVolume = Float.parseFloat(p.getProperty("windVolume", "0.5"));
            }
            save();
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("imageSeconds", String.valueOf(imageSeconds));
        p.setProperty("skinInput", skinInput);
        p.setProperty("skinModel", skinModel);
        p.setProperty("introArmor", introArmor);
        p.setProperty("windVolume", String.valueOf(windVolume));
        try (var out = Files.newOutputStream(CONFIG)) {
            p.store(out, "Dungeons Menu");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
