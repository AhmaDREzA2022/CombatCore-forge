package com.combatcore.mixin;

import com.combatcore.module.combat.HitFlick;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suppresses the vanilla click swing when HitFlick defers the actual attack. */
@Mixin(EntityLivingBase.class)
public abstract class EntityLivingBaseMixin {
    @Inject(method = "swingItem()V", at = @At("HEAD"), cancellable = true)
    private void combatcore$suppressDeferredSwing(CallbackInfo ci) {
        if ((Object) this == Minecraft.getMinecraft().thePlayer
                && HitFlick.consumeSuppressedSwing()) {
            ci.cancel();
        }
    }
}