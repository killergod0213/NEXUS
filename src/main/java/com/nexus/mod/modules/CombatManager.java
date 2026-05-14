package net.nexus.mod.modules;

import net.nexus.mod.NexusClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class CombatManager {
    private static final double AIM_RANGE = 4.5;
    private static final float AIM_FOV_DEGREES = 35.0f;
    private static final float AIM_SMOOTHING = 0.35f;

    public static void handleCombat(MinecraftClient client) {
        LivingEntity target = getClosestTargetInFOV(client);
        if (target == null) return;

        // Calculate Target Position Vectors
        double diffX = target.getX() - client.player.getX();
        double diffY = (target.getY() + target.getStandingEyeHeight() * 0.75) - (client.player.getY() + client.player.getStandingEyeHeight());
        double diffZ = target.getZ() - client.player.getZ();
        double diffXZ = MathHelper.sqrt((float) (diffX * diffX + diffZ * diffZ));

        float targetYaw = (float) (Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0);
        float targetPitch = (float) (-Math.toDegrees(Math.atan2(diffY, diffXZ)));

        // Interpolate Angles Smoothly
        NexusClient.realClientYaw += MathHelper.wrapDegrees(targetYaw - NexusClient.realClientYaw) * AIM_SMOOTHING;
        NexusClient.realClientPitch += (targetPitch - NexusClient.realClientPitch) * AIM_SMOOTHING;
        NexusClient.realClientPitch = MathHelper.clamp(NexusClient.realClientPitch, -90.0f, 90.0f);

        // Auto Attack Verification Engine (Triggerbot)
        if (NexusClient.triggerbotEnabled && client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.ENTITY) {
            Entity hitEntity = ((EntityHitResult) client.crosshairTarget).getEntity();
            if (hitEntity == target && client.player.getAttackCooldownProgress(0.0f) >= 1.0f) {
                client.interactionManager.attackEntity(client.player, target);
                client.player.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    private static LivingEntity getClosestTargetInFOV(MinecraftClient client) {
        LivingEntity closest = null;
        double closestDist = AIM_RANGE;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof Monster monster) || !monster.isAlive()) continue;

            double dist = client.player.distanceTo(monster);
            if (dist > closestDist) continue;

            // FOV Conical Boundary Check Calculations
            Vec3d playerLook = client.player.getRotationVec(1.0f);
            Vec3d targetDir = new Vec3d(monster.getX() - client.player.getX(), monster.getEyeY() - client.player.getEyeY(), monster.getZ() - client.player.getZ()).normalize();
            double dotProduct = playerLook.dotProduct(targetDir);
            double angleDegrees = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dotProduct))));

            if (angleDegrees <= AIM_FOV_DEGREES) {
                closestDist = dist;
                closest = monster;
            }
        }
        return closest;
    }
}
