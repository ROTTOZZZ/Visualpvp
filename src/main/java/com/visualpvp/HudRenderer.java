package com.visualpvp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;

public final class HudRenderer {
    private HudRenderer() {}

    private static final int GREEN = 0xFF55FF55;
    private static final int YELLOW = 0xFFFFFF55;
    private static final int RED = 0xFFFF5555;
    private static final int GRAY = 0xFFAAAAAA;

    public static void init() {
        HudRenderCallback.EVENT.register(HudRenderer::render);
    }

    /**
     * Overlay in der Farbe des Todes-Stils: leichter Tint ueber dem ganzen Bild,
     * staerkerer "Himmels"-Verlauf im oberen Teil und ein helles Band auf Horizont-Hoehe.
     * (Das ist ein Overlay, kein echter Himmel-Shader.)
     */
    private static void drawFlash(DrawContext ctx) {
        float s = CombatEffects.flashStrength();
        if (s <= 0f) {
            return;
        }
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        int rgb = Config.deathStyle.rgb;

        int tintAlpha = (int) (s * 70);
        ctx.fill(0, 0, w, h, (tintAlpha << 24) | rgb);

        int skyAlpha = (int) (s * 150);
        ctx.fillGradient(0, 0, w, (int) (h * 0.65f), (skyAlpha << 24) | rgb, rgb);

        // Band: nur in der ersten Haelfte stark, schwaecht schnell ab
        float b = Math.max(0f, (s - 0.35f) / 0.65f);
        int bandAlpha = (int) (b * 200);
        if (bandAlpha > 0) {
            int cy = h / 2;
            int half = h / 12;
            int white = 0xFFFFFF;
            ctx.fillGradient(0, cy - half, w, cy, white, (bandAlpha << 24) | white);
            ctx.fillGradient(0, cy, w, cy + half, (bandAlpha << 24) | white, white);
        }
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) {
            return;
        }
        drawFlash(ctx);
        if (!Config.hudEnabled) {
            return;
        }
        TextRenderer tr = mc.textRenderer;

        List<String> texts = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        if (Config.showFps) {
            int fps = mc.getCurrentFps();
            texts.add(fps + " FPS");
            colors.add(fps >= 120 ? GREEN : fps >= 60 ? YELLOW : RED);
        }

        if (Config.showPing) {
            int ping = -1;
            if (mc.getNetworkHandler() != null) {
                PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (entry != null) {
                    ping = entry.getLatency();
                }
            }
            if (ping < 0) {
                texts.add("-- ms");
                colors.add(GRAY);
            } else {
                texts.add(ping + " ms");
                colors.add(ping <= 50 ? GREEN : ping <= 120 ? YELLOW : RED);
            }
        }

        if (Config.showTps) {
            double tps = TpsTracker.get();
            if (tps < 0) {
                texts.add("-- TPS");
                colors.add(GRAY);
            } else {
                texts.add(String.format(Locale.ROOT, "%.1f TPS", tps));
                colors.add(tps >= 19.0 ? GREEN : tps >= 15.0 ? YELLOW : RED);
            }
        }

        if (texts.isEmpty()) {
            return;
        }

        int gap = 8;
        int total = 0;
        for (String t : texts) {
            total += tr.getWidth(t);
        }
        total += gap * (texts.size() - 1);

        int x = 6;
        int y = 6;
        ctx.fill(x - 3, y - 3, x + total + 3, y + tr.fontHeight + 2, 0x90000000);

        int cursor = x;
        for (int i = 0; i < texts.size(); i++) {
            ctx.drawTextWithShadow(tr, texts.get(i), cursor, y, colors.get(i));
            cursor += tr.getWidth(texts.get(i)) + gap;
        }
    }
}
