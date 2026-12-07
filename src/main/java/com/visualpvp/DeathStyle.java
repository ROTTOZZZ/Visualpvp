package com.visualpvp;

/** Eigene, originale Todes-Animationen. Mit der Taste J im Spiel durchschalten. */
public enum DeathStyle {
    /** Lichtstrahl in den Himmel + leuchtender Geist (Kombination aus BEAM und GHOST) */
    ASCENSION("Ascension", 0x7FC8FF),
    /** Blau-weisser Lichtstrahl, der in den Himmel schiesst und zu Funken zerfaellt */
    BEAM("Light beam", 0x9FD8FF),
    /** Leuchtende Geister-Silhouette, die von weiss zu blau verblasst */
    GHOST("Ghost", 0xBFE6FF),
    SHOCKWAVE("Shockwave", 0xA020F0),
    LIGHTNING("Lightning", 0x6AA8FF),
    SOUL_RISE("Soul rise", 0x3FE0E0),
    IMPLODE("Implode", 0xC01030),
    SUPERNOVA("Supernova", 0xFFB020);

    public final String label;
    /** Farbe fuer Bildschirm-Flash und Himmels-Tint (RGB) */
    public final int rgb;

    DeathStyle(String label, int rgb) {
        this.label = label;
        this.rgb = rgb;
    }

    public DeathStyle next() {
        DeathStyle[] all = values();
        return all[(ordinal() + 1) % all.length];
    }
}
