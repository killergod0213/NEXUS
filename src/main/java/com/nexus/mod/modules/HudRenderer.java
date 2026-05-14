package net.nexus.mod.modules;

import net.nexus.mod.NexusClient;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;

public class HudRenderer {
    public static void register() {
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null) return;

            int widgetX = 60, widgetY = 60;
            long time = System.currentTimeMillis();

            // Calculate Dynamic RGB Color Waves Smoothly
            int r = (int) (Math.sin(time * 0.003) * 127 + 128);
            int g = (int) (Math.sin(time * 0.003 + 2.0) * 127 + 128);
            int b = (int) (Math.sin(time * 0.003 + 4.0) * 127 + 128);
            int rgb = (r << 16) | (g << 8) | b;

            // Background & Borders Display Engine
            drawContext.fill(widgetX - 35, widgetY - 35, widgetX + 65, widgetY + 45, 0x90000000);
            drawContext.drawBorder(widgetX - 35, widgetY - 35, 100, 80, rgb);
            
            // Text Matrix Stack Drawer
            drawContext.drawText(client.textRenderer, "NEXUS v2", widgetX - 22, widgetY - 28, rgb, true);
            drawContext.drawText(client.textRenderer, "SPIN: " + (NexusClient.spinning ? "ON" : "OFF"), widgetX - 22, widgetY - 10, 0xFFFFFFFF, true);
            drawContext.drawText(client.textRenderer, "BHOP: " + (NexusClient.bhopEnabled ? "ON" : "OFF"), widgetX - 22, widgetY + 5, 0xFFFFFFFF, true);
            drawContext.drawText(client.textRenderer, "AIM:  " + (NexusClient.triggerbotEnabled ? "ON" : "OFF"), widgetX - 22, widgetY + 20, 0xFFFFFFFF, true);
        });
    }
}
