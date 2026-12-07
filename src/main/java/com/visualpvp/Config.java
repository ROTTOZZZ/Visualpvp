package com.visualpvp;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Einstellungen. Werden ueber das Menue (Rechte Shift-Taste) geaendert und in
 * config/visualpvp.properties gespeichert.
 */
public final class Config {
    private Config() {}

    // HUD
    public static boolean hudEnabled = true;
    public static boolean showFps = true;
    public static boolean showPing = true;
    public static boolean showTps = true;

    // Effekte
    public static boolean hitEffect = true;
    public static boolean deathAnimation = true;
    /** Aktueller Stil, im Spiel mit J oder im Menue umschaltbar */
    public static DeathStyle deathStyle = DeathStyle.ASCENSION;
    /** Bildschirm-Flash plus Himmels-Tint (Overlay), wenn in der Naehe jemand stirbt */
    public static boolean screenFlash = true;

    /** true = nur Spieler, false = auch Mobs */
    public static boolean onlyPlayers = true;
    /** Effekte auch fuer dich selbst */
    public static boolean effectsOnSelf = true;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("visualpvp.properties");
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(path)) {
            p.load(r);
        } catch (IOException e) {
            return;
        }
        hudEnabled = bool(p, "hudEnabled", hudEnabled);
        showFps = bool(p, "showFps", showFps);
        showPing = bool(p, "showPing", showPing);
        showTps = bool(p, "showTps", showTps);
        hitEffect = bool(p, "hitEffect", hitEffect);
        deathAnimation = bool(p, "deathAnimation", deathAnimation);
        screenFlash = bool(p, "screenFlash", screenFlash);
        onlyPlayers = bool(p, "onlyPlayers", onlyPlayers);
        effectsOnSelf = bool(p, "effectsOnSelf", effectsOnSelf);
        try {
            deathStyle = DeathStyle.valueOf(p.getProperty("deathStyle", deathStyle.name()));
        } catch (IllegalArgumentException ignored) {
            // unbekannter Stil: Standard behalten
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("hudEnabled", String.valueOf(hudEnabled));
        p.setProperty("showFps", String.valueOf(showFps));
        p.setProperty("showPing", String.valueOf(showPing));
        p.setProperty("showTps", String.valueOf(showTps));
        p.setProperty("hitEffect", String.valueOf(hitEffect));
        p.setProperty("deathAnimation", String.valueOf(deathAnimation));
        p.setProperty("screenFlash", String.valueOf(screenFlash));
        p.setProperty("onlyPlayers", String.valueOf(onlyPlayers));
        p.setProperty("effectsOnSelf", String.valueOf(effectsOnSelf));
        p.setProperty("deathStyle", deathStyle.name());
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Visual PvP");
        } catch (IOException ignored) {
            // Speichern ist nicht kritisch
        }
    }

    private static boolean bool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v);
    }
}
