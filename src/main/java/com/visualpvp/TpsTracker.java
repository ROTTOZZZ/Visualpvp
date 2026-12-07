package com.visualpvp;

/**
 * Der Client kennt die Server-TPS nicht direkt. Der Server schickt aber etwa
 * alle 20 Ticks ein Zeit-Paket. Aus dem Abstand dieser Pakete schaetzen wir die TPS.
 */
public final class TpsTracker {
    private TpsTracker() {}

    private static volatile long lastNanos = -1;
    private static volatile double tps = 20.0;

    public static void onTimePacket() {
        long now = System.nanoTime();
        long last = lastNanos;
        if (last > 0) {
            double sec = (now - last) / 1_000_000_000.0;
            // Das Paket wird pro Empfang zweimal verarbeitet (Netzwerk- und Haupt-Thread): Doppelte ignorieren.
            if (sec < 0.2) {
                return;
            }
            double instant = Math.min(20.0, 20.0 / sec);
            tps = tps * 0.6 + instant * 0.4;
        }
        lastNanos = now;
    }

    /** Geschaetzte TPS, oder -1 wenn noch keine Daten da sind. */
    public static double get() {
        if (lastNanos < 0) {
            return -1;
        }
        return tps;
    }

    public static void reset() {
        lastNanos = -1;
        tps = 20.0;
    }
}
