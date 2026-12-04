package com.example.pixhack;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class PixHackScreen extends Screen {
    public PixHackScreen() {
        super(Text.literal("PIX HACK v1.6"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 102;
        int w = 224;
        int half = 110;

        // ==========================================
        // BEREICH 1: KILLAURA (EINSTELLBAR)
        // ==========================================
        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("KillAura: " + (PixHackClient.killAuraEnabled ? "§cAN" : "§7AUS")),
            btn -> {
                PixHackClient.killAuraEnabled = !PixHackClient.killAuraEnabled;
                btn.setMessage(Text.literal("KillAura: " + (PixHackClient.killAuraEnabled ? "§cAN" : "§7AUS")));
            }
        ).dimensions(cx - w / 2, top, w, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Immer Critten: " + (PixHackClient.killAuraAlwaysCrit ? "§eAN" : "§7AUS")),
            btn -> {
                PixHackClient.killAuraAlwaysCrit = !PixHackClient.killAuraAlwaysCrit;
                btn.setMessage(Text.literal("Immer Critten: " + (PixHackClient.killAuraAlwaysCrit ? "§eAN" : "§7AUS")));
            }
        ).dimensions(cx - w / 2, top + 24, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Ziel: §b" + PixHackClient.getTargetModeLabel()),
            btn -> {
                PixHackClient.killAuraTargetMode = (PixHackClient.killAuraTargetMode + 1) % 3;
                btn.setMessage(Text.literal("Ziel: §b" + PixHackClient.getTargetModeLabel()));
            }
        ).dimensions(cx + 2, top + 24, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Reichweite: §a" + PixHackClient.KILLAURA_RANGES[PixHackClient.killAuraRangeIndex] + "m"),
            btn -> {
                PixHackClient.killAuraRangeIndex = (PixHackClient.killAuraRangeIndex + 1) % PixHackClient.KILLAURA_RANGES.length;
                btn.setMessage(Text.literal("Reichweite: §a" + PixHackClient.KILLAURA_RANGES[PixHackClient.killAuraRangeIndex] + "m"));
            }
        ).dimensions(cx - w / 2, top + 48, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Rotation: §d" + PixHackClient.getRotateModeLabel()),
            btn -> {
                PixHackClient.killAuraRotateMode = (PixHackClient.killAuraRotateMode + 1) % 3;
                btn.setMessage(Text.literal("Rotation: §d" + PixHackClient.getRotateModeLabel()));
            }
        ).dimensions(cx + 2, top + 48, half, 20).build());

        // ==========================================
        // BEREICH 2: FLIEGEN (EINSTELLBAR)
        // ==========================================
        int flyTop = top + 92;

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Fliegen: " + (PixHackClient.flyEnabled ? "§aAN" : "§7AUS")),
            btn -> {
                PixHackClient.flyEnabled = !PixHackClient.flyEnabled;
                btn.setMessage(Text.literal("Fliegen: " + (PixHackClient.flyEnabled ? "§aAN" : "§7AUS")));
            }
        ).dimensions(cx - w / 2, flyTop, w, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Modus: §b" + PixHackClient.getFlyModeLabel()),
            btn -> {
                PixHackClient.flyMode = (PixHackClient.flyMode + 1) % 3;
                btn.setMessage(Text.literal("Modus: §b" + PixHackClient.getFlyModeLabel()));
            }
        ).dimensions(cx - w / 2, flyTop + 24, w, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Tempo: §e" + PixHackClient.getFlySpeedLabel()),
            btn -> {
                PixHackClient.flySpeedIndex = (PixHackClient.flySpeedIndex + 1) % 3;
                btn.setMessage(Text.literal("Tempo: §e" + PixHackClient.getFlySpeedLabel()));
            }
        ).dimensions(cx - w / 2, flyTop + 48, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("NoFall: " + (PixHackClient.flyNoFall ? "§aAN" : "§7AUS")),
            btn -> {
                PixHackClient.flyNoFall = !PixHackClient.flyNoFall;
                btn.setMessage(Text.literal("NoFall: " + (PixHackClient.flyNoFall ? "§aAN" : "§7AUS")));
            }
        ).dimensions(cx + 2, flyTop + 48, half, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x88000000);
        int cx = this.width / 2;
        int top = this.height / 2 - 126;

        context.fill(cx - 126, top, cx + 126, top + 206, 0xDD12081F);
        context.drawStrokedRectangle(cx - 126, top, 252, 206, 0xFFB84DFF);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int top = this.height / 2 - 126;

        context.drawCenteredTextWithShadow(this.textRenderer, "§5§lPIX §d§lHACK §7v1.6 (1.21.11)", cx, top + 8, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, "§c--- KillAura Einstellungen ---", cx, top + 22, 0xFFFF5555);
        context.drawCenteredTextWithShadow(this.textRenderer, "§a--- Fliegen Einstellungen ---", cx, top + 102, 0xFF55FF55);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
