package net.nexus.mod.modules;

import net.nexus.mod.NexusClient;
import net.minecraft.client.MinecraftClient;

public class MovementManager {
    private static boolean canDoubleJump = false;
    private static boolean hasReleasedJump = true;
    private static float currentSpinYaw = 0.0f;

    public static void handleMovement(MinecraftClient client) {
        // Bunny Hop Loop Processing
        if (NexusClient.bhopEnabled && client.options.jumpKey.isPressed() && client.player.isOnGround()) {
            client.player.jump();
        }

        // Double Jump Cycle Triggers
        if (client.player.isOnGround()) {
            canDoubleJump = NexusClient.doubleJumpEnabled;
            hasReleasedJump = false;
        }
        if (!client.options.jumpKey.isPressed()) {
            hasReleasedJump = true;
        }
        if (NexusClient.doubleJumpEnabled && !NexusClient.bhopEnabled && canDoubleJump && hasReleasedJump && client.options.jumpKey.isPressed()) {
            if (!client.player.isOnGround()) {
                client.player.setVelocity(client.player.getVelocity().x, 0.55, client.player.getVelocity().z);
                canDoubleJump = false;
                hasReleasedJump = false;
            }
        }

        // Silent Spinbot Matrix Transformations
        if (NexusClient.spinning) {
            currentSpinYaw = (currentSpinYaw + 135.0f) % 360.0f;
            client.player.setYaw(currentSpinYaw);
            client.player.setHeadYaw(currentSpinYaw);
            client.player.setBodyYaw(currentSpinYaw);
            client.player.prevYaw = currentSpinYaw;
            client.player.prevHeadYaw = currentSpinYaw;
            client.player.prevBodyYaw = currentSpinYaw;
        }
    }
}
