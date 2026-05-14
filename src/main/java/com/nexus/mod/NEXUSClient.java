package net.nexus.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class NexusClient implements ClientModInitializer {

    // Feature Toggles
    public static boolean killAuraEnabled = false;
    public static boolean triggerbotEnabled = false;
    public static boolean bowAimbotEnabled = false;
    public static boolean autoEatEnabled = false;
    public static boolean autoArmorEnabled = false;
    public static boolean fastMineEnabled = false;
    public static boolean doubleJumpEnabled = false;
    public static boolean bhopEnabled = false;
    public static boolean flightEnabled = false;
    public static boolean spinning = false;
    public static boolean fullbrightEnabled = false;
    public static boolean fovRingEnabled = true;

    // Local Vectors
    private static boolean canDoubleJump = false;
    private static boolean hasReleasedJump = true;
    private static float currentSpinYaw = 0.0f;
    private static float realClientYaw = 0.0f;
    private static float realClientPitch = 0.0f;
    private static final float AIM_FOV_DEGREES = 35.0f;

    private static KeyBinding guiOpenKey;

    @Override
    public void onInitializeClient() {
        // TLauncher standard key binding hook setup (Right Shift mapped safely)
        guiOpenKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.nexus.opengui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.nexus"
        ));

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            realClientYaw = client.player.getYaw();
            realClientPitch = client.player.getPitch();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null || client.interactionManager == null) return;

            if (guiOpenKey.wasPressed()) {
                client.setScreen(new NexusGuiScreen());
            }

            // 🐇 Bunny Hop (B-Hop) Execution
            if (bhopEnabled && client.options.jumpKey.isPressed() && client.player.isOnGround()) {
                client.player.jump();
            }

            // ⛏️ Fast Block Breaker Delay Bypass
            if (fastMineEnabled) {
                ((IMinecraftClientAccessor) client).setBlockBreakCooldown(0);
            }

            // 💡 Fullbright System Engine Spoof
            if (fullbrightEnabled) {
                client.options.getGamma().setValue(1000.0); // Forces structural maximum illumination value
            } else if (client.options.getGamma().getValue() > 1.0) {
                client.options.getGamma().setValue(1.0); // Restores baseline standard
            }

            // 🍖 Offline-Safe Auto-Eat Processing
            if (autoEatEnabled && client.player.getHungerManager().getFoodLevel() <= 15) {
                for (int slot = 0; slot < 9; slot++) {
                    ItemStack stack = client.player.getInventory().getStack(slot);
                    if (!stack.isEmpty() && stack.getItem().isFood()) {
                        client.player.getInventory().selectedSlot = slot;
                        client.options.useKey.setPressed(true); // Automatically simulates hold click execution
                        break;
                    }
                }
            } else if (autoEatEnabled) {
                client.options.useKey.setPressed(false);
            }

            // 🛡️ Auto Armor Inventory Slot Sorting
            if (autoArmorEnabled && client.player.currentScreenHandler != null) {
                for (int i = 9; i < 45; i++) { // Loops through general storage rows
                    ItemStack itemStack = client.player.getInventory().getStack(i < 36 ? i : i - 36);
                    if (!itemStack.isEmpty() && itemStack.getItem() instanceof ArmorItem armorItem) {
                        int equipmentSlotIndex = 3 - armorItem.getSlotType().getEntitySlotId(); // Maps to slot coordinates
                        ItemStack currentEquipped = client.player.getInventory().getArmorStack(equipmentSlotIndex);
                        
                        if (currentEquipped.isEmpty()) {
                            int targetSlotId = i < 36 ? i : i + 36; 
                            client.interactionManager.clickSlot(client.player.currentScreenHandler.syncId, targetSlotId, 0, SlotActionType.QUICK_MOVE, client.player);
                        }
                    }
                }
            }

            // ✈️ Flight System Mechanics
            if (flightEnabled) {
                double travelSpeed = 0.22;
                Vec3d vector = client.player.getVelocity();
                double vertVel = client.options.jumpKey.isPressed() ? travelSpeed : (client.options.sneakKey.isPressed() ? -travelSpeed : 0.0);
                client.player.setVelocity(vector.x, vertVel, vector.z);
            }

            // 🎯 Multi-target Combat Tracking Calculations
            if (killAuraEnabled || triggerbotEnabled) {
                LivingEntity target = getClosestTargetInFOV(client);
                if (target != null) {
                    double dx = target.getX() - client.player.getX();
                    double dy = (target.getY() + target.getStandingEyeHeight() * 0.75) - (client.player.getY() + client.player.getStandingEyeHeight());
                    double dz = target.getZ() - client.player.getZ();
                    double dXZ = MathHelper.sqrt((float) (dx * dx + dz * dz));

                    float tYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
                    float tPitch = (float) (-Math.toDegrees(Math.atan2(dy, dXZ)));

                    realClientYaw = realClientYaw + (MathHelper.wrapDegrees(tYaw - realClientYaw) * 0.40f);
                    realClientPitch = realClientPitch + (tPitch - realClientPitch) * 0.40f;
                    realClientPitch = MathHelper.clamp(realClientPitch, -90.0f, 90.0f);

                    if (triggerbotEnabled && client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.ENTITY) {
                        Entity hit = ((EntityHitResult) client.crosshairTarget).getEntity();
                        if (hit == target && client.player.getAttackCooldownProgress(0.0f) >= 1.0f) {
                            client.interactionManager.attackEntity(client.player, target);
                            client.player.swingHand(Hand.MAIN_HAND);
                        }
                    }
                }
            }

            // 🌪️ Network Packet Spoof Rotation (Silent Spinbot)
            if (spinning) {
                currentSpinYaw = (currentSpinYaw + 145.0f) % 360.0f;
                client.player.setYaw(currentSpinYaw);
                client.player.setHeadYaw(currentSpinYaw);
                client.player.setBodyYaw(currentSpinYaw);
                client.player.prevYaw = currentSpinYaw;
                client.player.prevHeadYaw = currentSpinYaw;
                client.player.prevBodyYaw = currentSpinYaw;
            }
        });

        // Local Display Adjustment Lock
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            client.player.setYaw(realClientYaw);
            client.player.setPitch(realClientPitch);
        });

        // 🎨 HUD Interface Render System (Active ArrayList Displays)
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.currentScreen instanceof NexusGuiScreen) return;

            int screenWidth = client.getWindow().getScaledWidth();
            List<String> enabledModules = new ArrayList<>();

            // Catalog actively running tasks
            if (spinning) enabledModules.add("Silent Spin");
            if (flightEnabled) enabledModules.add("Flight Mod");
            if (killAuraEnabled) enabledModules.add("Kill Aura");
            if (autoEatEnabled) enabledModules.add("Auto Eat");
            if (autoArmorEnabled) enabledModules.add("Auto Armor");
            if (fastMineEnabled) enabledModules.add("Speed Mine");
            if (bhopEnabled) enabledModules.add("Bunny Hop");
            if (fullbrightEnabled) enabledModules.add("Fullbright");

            // Sort arrays explicitly by character length to match your Meteor reference
            enabledModules.sort((str1, str2) -> Integer.compare(str2.length(), str1.length()));

            // Render output tracking blocks onto screen profiles
            int currentY = 8;
            for (String moduleName : enabledModules) {
                int stringWidth = client.textRenderer.getWidth(moduleName);
                drawContext.fill(screenWidth - stringWidth - 12, currentY - 2, screenWidth - 4, currentY + 10, 0x70000000);
                drawContext.drawText(client.textRenderer, moduleName, screenWidth - stringWidth - 8, currentY, 0xFFE040FB, true);
                currentY += 12;
            }

            if (fovRingEnabled) {
                int radius = (int) (AIM_FOV_DEGREES * (screenWidth / (float) client.options.getFov().getValue()));
                draw2DCircle(drawContext, screenWidth / 2, client.getWindow().getScaledHeight() / 2, radius, 0x60D4AF37);
            }
        });
    }

    private LivingEntity getClosestTargetInFOV(MinecraftClient client) {
        LivingEntity closestTarget = null;
        double closestDistance = 4.5;
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity livingTarget) || !livingTarget.isAlive() || livingTarget == client.player || !(livingTarget instanceof Monster)) continue;
            double dist = client.player.distanceTo(livingTarget);
            if (dist < closestDistance) {
                Vec3d lookDir = client.player.getRotationVec(1.0f);
                Vec3d targetDir = new Vec3d(livingTarget.getX() - client.player.getX(), livingTarget.getY() - client.player.getY(), livingTarget.getZ() - client.player.getZ()).normalize();
                double dot = lookDir.dotProduct(targetDir);
                double angle = Math.toDegrees(Math.acos(MathHelper.clamp(dot, -1.0, 1.0)));
                if (angle <= AIM_FOV_DEGREES) { closestDistance = dist; closestTarget = livingTarget; }
            }
        }
        return closestTarget;
    }

    private void draw2DCircle(net.minecraft.client.gui.DrawContext context, int cx, int cy, int radius, int color) {
        int segments = 36; double increment = 2.0 * Math.PI / segments; int prevX = cx + radius; int prevY = cy;
        for (int i = 1; i <= segments; i++) {
            double rad = i * increment;
            int nextX = cx + (int) (Math.cos(rad) * radius); int nextY = cy + (int) (Math.sin(rad) * radius);
            context.drawLine(prevX, prevY, nextX, nextY, color);
            prevX = nextX; prevY = nextY;
        }
    }
}
