package com.combatcore.mixin;

import com.combatcore.CombatCoreMod;
import com.combatcore.module.Module;
import com.combatcore.module.combat.HitFlick;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerControllerMP.class)
public class PlayerControllerMPMixin {

	/**
	 * Early intercept so HitFlick can change rotation before the attack packet
	 * is built. If HitFlick handles the attack it cancels the original call.
	 */
	@Inject(
			method = "attackEntity(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/entity/Entity;)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void combatcore$onAttackHead(EntityPlayer player, Entity target, CallbackInfo ci) {
		if (!(player instanceof EntityPlayerSP)) {
			return;
		}
		if (HitFlick.intercepting) {
			// We are already inside the re-issued attack from HitFlick – let it through.
			return;
		}

		HitFlick hitFlick = null;
		for (Module module : CombatCoreMod.MODULES.getModules()) {
			if (module instanceof HitFlick && module.isEnabled()) {
				hitFlick = (HitFlick) module;
				break;
			}
		}

		if (hitFlick != null && hitFlick.tryIntercept((EntityPlayerSP) player, target)) {
			ci.cancel();
			return;
		}
	}

	/**
	 * Existing post-attack hook for W-Tap / S-Tap / Block Hit / Jump Reset.
	 * Still runs for normal attacks and for the re-issued HitFlick attack.
	 */
	@Inject(
			method = "attackEntity(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/entity/Entity;)V",
			at = @At("TAIL")
	)
	private void combatcore$onAttackTail(EntityPlayer player, Entity target, CallbackInfo ci) {
		CombatCoreMod.onAttack(target);
	}
}
