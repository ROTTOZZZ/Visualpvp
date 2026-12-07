package com.visualpvp;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Einstellungs-Menue: Taste Rechte Shift (im Spiel). */
public class SettingsScreen extends Screen {
    private final Screen parent;

    private record Toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {}

    public SettingsScreen(Screen parent) {
        super(Text.literal("Visual PvP"));
        this.parent = parent;
    }

    private static Text label(Toggle t) {
        boolean on = t.get().getAsBoolean();
        return Text.literal(t.name() + ": ")
                .append(Text.literal(on ? "AN" : "AUS").formatted(on ? Formatting.GREEN : Formatting.RED));
    }

    private static Text styleLabel() {
        return Text.literal("Todes-Stil: ").append(Text.literal(Config.deathStyle.label).formatted(Formatting.AQUA));
    }

    @Override
    protected void init() {
        Toggle[] toggles = {
                new Toggle("HUD", () -> Config.hudEnabled, v -> Config.hudEnabled = v),
                new Toggle("FPS", () -> Config.showFps, v -> Config.showFps = v),
                new Toggle("Ping", () -> Config.showPing, v -> Config.showPing = v),
                new Toggle("TPS", () -> Config.showTps, v -> Config.showTps = v),
                new Toggle("Hit-Effekt", () -> Config.hitEffect, v -> Config.hitEffect = v),
                new Toggle("Todes-Animation", () -> Config.deathAnimation, v -> Config.deathAnimation = v),
                new Toggle("Bildschirm-Flash", () -> Config.screenFlash, v -> Config.screenFlash = v),
                new Toggle("Nur Spieler", () -> Config.onlyPlayers, v -> Config.onlyPlayers = v),
                new Toggle("Auch bei mir selbst", () -> Config.effectsOnSelf, v -> Config.effectsOnSelf = v),
        };

        int colW = 150;
        int gap = 10;
        int left = this.width / 2 - colW - gap / 2;
        int right = this.width / 2 + gap / 2;
        int top = 40;
        int row = 24;

        for (int i = 0; i < toggles.length; i++) {
            Toggle t = toggles[i];
            int x = (i % 2 == 0) ? left : right;
            int y = top + (i / 2) * row;
            this.addDrawableChild(ButtonWidget.builder(label(t), button -> {
                t.set().accept(!t.get().getAsBoolean());
                button.setMessage(label(t));
            }).dimensions(x, y, colW, 20).build());
        }

        int styleY = top + ((toggles.length + 1) / 2) * row + 8;
        this.addDrawableChild(ButtonWidget.builder(styleLabel(), button -> {
            Config.deathStyle = Config.deathStyle.next();
            button.setMessage(styleLabel());
        }).dimensions(left, styleY, colW * 2 + gap, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), button -> this.close())
                .dimensions(this.width / 2 - 75, styleY + 34, 150, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 16, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        Config.save();
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }
}
