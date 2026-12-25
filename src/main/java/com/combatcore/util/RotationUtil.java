package com.combatcore.util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.network.play.client.C03PacketPlayer;

/** Applies Hit Flick's server-facing yaw while keeping the local camera fixed. */
public final class RotationUtil{
 private RotationUtil(){}
 /** Turn the rendered head and send the temporary server-facing yaw. */
 public static void applyHeadFlick(EntityPlayerSP player,float yaw){
  player.rotationYawHead=yaw;
  sendLook(player,yaw,player.rotationPitch);
 }
 /** Restore the original rendered head and server-facing yaw. */
 public static void restoreHeadFlick(EntityPlayerSP player,float yaw,float pitch,float headYaw){
  player.rotationYawHead=headYaw;
  sendLook(player,yaw,pitch);
 }
 private static void sendLook(EntityPlayerSP player,float yaw,float pitch){
  Minecraft mc=Minecraft.getMinecraft();
  if(mc.getNetHandler()!=null)mc.getNetHandler().addToSendQueue(
    new C03PacketPlayer.C05PacketPlayerLook(yaw,pitch,player.onGround));
 }
}
