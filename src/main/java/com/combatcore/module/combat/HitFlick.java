package com.combatcore.module.combat;

import com.combatcore.module.Module;
import com.combatcore.module.setting.BooleanSetting;
import com.combatcore.module.setting.ModeSetting;
import com.combatcore.module.setting.NumberSetting;
import com.combatcore.util.RotationUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Silently flicks rotation on attack so knockback is pushed sideways
 * (or toward a void). 1.8.9 port of the modern "Hit Flick" idea.
 *
 * Modes:
 *   LEFT / RIGHT / RANDOM  – fixed or random side offset
 *   STRAFE / STRAFE_INV    – follow or invert A/D
 *   VOID                  – scan for the best yaw that sends the target over an edge
 *
 * Improved VOID: optional "smart void" that reads the target's velocity and
 * prefers trajectories that push against their movement, so a player sprinting
 * toward you is less likely to land back on the bridge.
 */
public class HitFlick extends Module {

	public static final String[] MODE_NAMES = {
			"LEFT", "RIGHT", "RANDOM", "STRAFE", "STRAFE_INV", "VOID"
	};

	private static final int MODE_LEFT = 0;
	private static final int MODE_RIGHT = 1;
	private static final int MODE_RANDOM = 2;
	private static final int MODE_STRAFE = 3;
	private static final int MODE_STRAFE_INV = 4;
	private static final int MODE_VOID = 5;

	private static final float VOID_YAW_STEP = 2.0F;
	private static final int VOID_YAW_STEPS = 180;
	private static final double VOID_PATH_STEP = 0.15;
	private static final double MIN_VOID_RUN = 0.45;

	private final ModeSetting mode = addSetting(new ModeSetting("Mode", MODE_RIGHT, MODE_NAMES));
	private final NumberSetting angleMin = addSetting(new NumberSetting("Angle min", 85, 10, 180, "°"));
	private final NumberSetting angleMax = addSetting(new NumberSetting("Angle max", 95, 10, 180, "°"));
	private final NumberSetting voidCheckDist = addSetting(new NumberSetting("Void dist", 2, 1, 5, "b"));
	private final NumberSetting voidDepth = addSetting(new NumberSetting("Void depth", 6, 2, 32));
	private final BooleanSetting smartVoid = addSetting(new BooleanSetting("Smart void", true));
	private final BooleanSetting requireSprint = addSetting(new BooleanSetting("Require sprint", true));
	private final NumberSetting cooldownMs = addSetting(new NumberSetting("Cooldown", 250, 0, 2000, "ms"));
	private final NumberSetting chance = addSetting(new NumberSetting("Chance", 100, 0, 100, "%"));

	private final Random random = new Random();
	private long lastFlickTime = 0L;

	/** Set by the mixin when this module decides to handle the attack itself. */
	public static boolean intercepting = false;

	public HitFlick() {
		super("Hit Flick", "Combat",
				"Flicks rotation on hit to displace knockback sideways or into void");
	}

	@Override
	public void onEnable() {
		lastFlickTime = 0L;
		intercepting = false;
	}

	@Override
	public void onDisable() {
		intercepting = false;
		RotationUtil.clear();
	}

	/**
	 * Called from the attack mixin at HEAD.
	 * Returns true if this module will handle the attack (caller should cancel the original).
	 */
	public boolean tryIntercept(EntityPlayerSP player, Entity target) {
		if (!isEnabled() || !(target instanceof EntityLivingBase)) {
			return false;
		}
		if (requireSprint.get() && !player.isSprinting()) {
			return false;
		}

		long now = System.currentTimeMillis();
		if (now - lastFlickTime < cooldownMs.getValue()) {
			return false;
		}
		if (random.nextInt(100) >= chance.getValue()) {
			return false;
		}

		float baseYaw = getBaseYaw(player, target);
		Float flickYaw = resolveFlickYaw(player, (EntityLivingBase) target, baseYaw);
		if (flickYaw == null) {
			return false;
		}

		lastFlickTime = now;
		intercepting = true;

		// Apply silent-ish rotation, perform attack, restore
		float oldYaw = player.rotationYaw;
		float oldPitch = player.rotationPitch;

		RotationUtil.setAndSend(player, flickYaw.floatValue(), oldPitch);

		try {
			// The original attackEntity call is cancelled; we re-issue it here
			// while looking at the flicked angle so the server uses that direction.
			Minecraft.getMinecraft().playerController.attackEntity(player, target);
			player.swingItem();
		} finally {
			RotationUtil.setAndSend(player, oldYaw, oldPitch);
			intercepting = false;
		}

		return true;
	}

	private float getBaseYaw(EntityPlayerSP player, Entity target) {
		double dx = target.posX - player.posX;
		double dz = target.posZ - player.posZ;
		return (float) (Math.atan2(-dx, dz) * (180.0 / Math.PI));
	}

	private Float resolveFlickYaw(EntityPlayerSP player, EntityLivingBase target, float baseYaw) {
		int m = mode.getIndex();

		if (m == MODE_VOID) {
			return chooseVoidYaw(player, target, baseYaw);
		}

		float lo = Math.min(angleMin.getValue(), angleMax.getValue());
		float hi = Math.max(angleMin.getValue(), angleMax.getValue());
		float angle = lo + random.nextFloat() * (hi - lo);

		float side;
		KeyBinding left = Minecraft.getMinecraft().gameSettings.keyBindLeft;
		KeyBinding right = Minecraft.getMinecraft().gameSettings.keyBindRight;
		boolean leftDown = left != null && left.isKeyDown();
		boolean rightDown = right != null && right.isKeyDown();

		switch (m) {
			case MODE_LEFT:
				side = -1.0F;
				break;
			case MODE_RIGHT:
				side = 1.0F;
				break;
			case MODE_RANDOM:
				side = random.nextBoolean() ? -1.0F : 1.0F;
				break;
			case MODE_STRAFE:
				if (leftDown && !rightDown) {
					side = -1.0F;
				} else if (rightDown && !leftDown) {
					side = 1.0F;
				} else {
					return null; // not strafing
				}
				break;
			case MODE_STRAFE_INV:
				if (leftDown && !rightDown) {
					side = 1.0F;
				} else if (rightDown && !leftDown) {
					side = -1.0F;
				} else {
					return null;
				}
				break;
			default:
				side = 1.0F;
		}

		return Float.valueOf(baseYaw + side * angle);
	}

	// -------------------------------------------------------------------------
	// VOID mode + smart movement bias
	// -------------------------------------------------------------------------

	private Float chooseVoidYaw(EntityPlayerSP player, EntityLivingBase target, float baseYaw) {
		VoidTrajectory best = null;

		// Target velocity (horizontal)
		double tVelX = target.motionX;
		double tVelZ = target.motionZ;
		double tSpeed = Math.sqrt(tVelX * tVelX + tVelZ * tVelZ);
		boolean approaching = false;
		double approachDot = 0.0;

		if (smartVoid.get() && tSpeed > 0.05) {
			// Direction from target to player
			double toPlayerX = player.posX - target.posX;
			double toPlayerZ = player.posZ - target.posZ;
			double toPlayerLen = Math.sqrt(toPlayerX * toPlayerX + toPlayerZ * toPlayerZ);
			if (toPlayerLen > 0.01) {
				toPlayerX /= toPlayerLen;
				toPlayerZ /= toPlayerLen;
				// Positive dot = target is moving toward the player
				approachDot = (tVelX * toPlayerX + tVelZ * toPlayerZ) / tSpeed;
				approaching = approachDot > 0.25;
			}
		}

		for (int step = 0; step < VOID_YAW_STEPS; step++) {
			float candidateYaw = -180.0F + step * VOID_YAW_STEP;
			VoidTrajectory traj = scoreVoidTrajectory(player, target, candidateYaw, baseYaw);
			if (traj == null) {
				continue;
			}

			double score = traj.baseScore;

			if (smartVoid.get() && approaching) {
				// Knockback direction is the opposite of the look direction in 1.8
				// (server applies KB away from the attacker's facing).
				// We want the KB vector to have a component *against* the target's velocity
				// (i.e. push them more "backwards" relative to how they are running).
				double kbX = -MathHelper.sin(candidateYaw * (float) Math.PI / 180.0F);
				double kbZ = MathHelper.cos(candidateYaw * (float) Math.PI / 180.0F);
				// Dot of KB direction with target velocity (normalized)
				double kbAgainstVel = -(kbX * tVelX + kbZ * tVelZ) / tSpeed;
				// Strong bonus when the push opposes their movement
				score += kbAgainstVel * 3.5;
				// Extra bonus if the void is more "behind" them than pure side
				float facingDev = Math.abs(MathHelper.wrapAngleTo180_float(candidateYaw - baseYaw));
				if (facingDev > 100.0F && facingDev < 160.0F) {
					score += 1.2;
				}
			}

			if (best == null || score > best.finalScore) {
				traj.finalScore = score;
				best = traj;
			}
		}

		return best == null ? null : Float.valueOf(best.yaw);
	}

	private VoidTrajectory scoreVoidTrajectory(
			EntityPlayerSP player,
			EntityLivingBase target,
			float yaw,
			float baseYaw
	) {
		World world = player.worldObj;
		double rad = Math.toRadians(yaw);
		double dirX = -Math.sin(rad);
		double dirZ = Math.cos(rad);
		double maxDist = voidCheckDist.getValue();
		int probeDepth = Math.min(voidDepth.getValue() + 12, 64);

		double firstVoidDist = Double.NaN;
		int voidSamples = 0;
		double totalDepth = 0.0;
		double distance = VOID_PATH_STEP;

		while (distance <= maxDist + 1.0e-6) {
			double ox = dirX * distance;
			double oz = dirZ * distance;
			AxisAlignedBB projected = target.getEntityBoundingBox().offset(ox, 0.0, oz);

			if (!world.getCollidingBoundingBoxes(target, projected.contract(0.03, 0.0, 0.03)).isEmpty()) {
				break;
			}

			int drop = projectedDrop(world, projected, probeDepth);
			if (drop >= voidDepth.getValue()) {
				if (Double.isNaN(firstVoidDist)) {
					firstVoidDist = distance;
				}
				voidSamples++;
				totalDepth += drop;
			} else if (!Double.isNaN(firstVoidDist)) {
				break;
			}

			distance += VOID_PATH_STEP;
		}

		if (Double.isNaN(firstVoidDist)) {
			return null;
		}
		double voidRun = voidSamples * VOID_PATH_STEP;
		if (voidRun < MIN_VOID_RUN) {
			return null;
		}

		float facingDev = Math.abs(MathHelper.wrapAngleTo180_float(yaw - baseYaw));
		double baseScore =
				4.0 / (firstVoidDist + 0.25) +
						voidRun * 2.0 +
						(totalDepth / voidSamples) * 0.05 -
						facingDev * 0.001;

		VoidTrajectory t = new VoidTrajectory();
		t.yaw = yaw;
		t.baseScore = baseScore;
		t.finalScore = baseScore;
		return t;
	}

	private int projectedDrop(World world, AxisAlignedBB box, int maxDepth) {
		double inset = Math.min(0.08, Math.min(box.maxX - box.minX, box.maxZ - box.minZ) * 0.15);
		AxisAlignedBB probe = new AxisAlignedBB(
				box.minX + inset, box.minY - 0.08, box.minZ + inset,
				box.maxX - inset, box.minY + 0.01, box.maxZ - inset
		);

		for (int depth = 0; depth < maxDepth; depth++) {
			AxisAlignedBB moved = probe.offset(0.0, -depth, 0.0);
			if (!world.getCollidingBoundingBoxes(null, moved).isEmpty()) {
				return depth;
			}
		}
		return maxDepth;
	}

	private static final class VoidTrajectory {
		float yaw;
		double baseScore;
		double finalScore;
	}
}
