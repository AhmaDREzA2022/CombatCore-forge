package com.combatcore.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.network.play.client.C03PacketPlayer;

/**
 * Minimal rotation helper for 1.8.9.
 * Sets the client's rotation and sends a look packet so the server
 * sees the new facing for the next attack / interaction.
 */
public final class RotationUtil {

	private RotationUtil() {
	}

	public static void setAndSend(EntityPlayerSP player, float yaw, float pitch) {
		player.rotationYaw = yaw;
		player.rotationPitch = pitch;
		player.rotationYawHead = yaw;
		// Keep render angles in sync so the camera doesn't jump for one frame
		player.prevRotationYaw = yaw;
		player.prevRotationPitch = pitch;

		Minecraft mc = Minecraft.getMinecraft();
		if (mc.getNetHandler() != null) {
			mc.getNetHandler().addToSendQueue(
					new C03PacketPlayer.C05PacketPlayerLook(yaw, pitch, player.onGround)
			);
		}
	}

	public static void clear() {
		// Nothing persistent to clear in this simple implementation.
		// The attack path always restores the original yaw/pitch itself.
	}
}
