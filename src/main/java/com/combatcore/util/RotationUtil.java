package com.combatcore.util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.network.play.client.C03PacketPlayer;

/** Keeps the local head animation separate from the server-facing attack rotation. */
public final class RotationUtil{
 private RotationUtil(){}
 /** Changes only the rendered head; no network rotation is sent yet. */
 public static void setHeadFlick(EntityPlayerSP player,float yaw){
  player.rotationYawHead=yaw;
 }
 /** Sends a look packet. Call immediately before the attack packet. */
 public static void sendLook(EntityPlayerSP player,float yaw,float pitch){
  Minecraft mc=Minecraft.getMinecraft();
  if(mc.getNetHandler()!=null)mc.getNetHandler().addToSendQueue(
    new C03PacketPlayer.C05PacketPlayerLook(yaw,pitch,player.onGround));
 }
 /** Restores the local rendered head without sending another packet. */
 public static void restoreHeadFlick(EntityPlayerSP player,float headYaw){
  player.rotationYawHead=headYaw;
 }
}