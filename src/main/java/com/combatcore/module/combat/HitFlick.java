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

/** Defers an attack one player tick so the visible head flick can render first. */
public class HitFlick extends Module {
 public static final String[] MODE_NAMES={"LEFT","RIGHT","RANDOM","STRAFE","STRAFE_INV","VOID"};
 private static final int MODE_LEFT=0, MODE_RIGHT=1, MODE_RANDOM=2, MODE_STRAFE=3, MODE_STRAFE_INV=4, MODE_VOID=5;
 private static final float VOID_YAW_STEP=2.0F;
 private static final int VOID_YAW_STEPS=180;
 private static final double VOID_PATH_STEP=0.15, MIN_VOID_RUN=0.45;
 private final ModeSetting mode=addSetting(new ModeSetting("Mode",MODE_RIGHT,MODE_NAMES));
 private final NumberSetting angleMin=addSetting(new NumberSetting("Angle min",85,10,180,"°"));
 private final NumberSetting angleMax=addSetting(new NumberSetting("Angle max",95,10,180,"°"));
 private final NumberSetting voidCheckDist=addSetting(new NumberSetting("Void dist",2,1,5,"b"));
 private final NumberSetting voidDepth=addSetting(new NumberSetting("Void depth",6,2,32));
 private final BooleanSetting smartVoid=addSetting(new BooleanSetting("Smart void",true));
 private final BooleanSetting requireSprint=addSetting(new BooleanSetting("Require sprint",true));
 private final NumberSetting cooldownMs=addSetting(new NumberSetting("Cooldown",250,0,2000,"ms"));
 private final NumberSetting chance=addSetting(new NumberSetting("Chance",100,0,100,"%"));
 private final Random random=new Random();
 private long lastFlickTime;
 private PendingAttack pendingAttack;
 public static boolean intercepting=false;
 private static boolean suppressNextSwing=false;

 public HitFlick(){super("Hit Flick","Combat","Animates a sideways head flick around an attack to displace knockback");}
 public static boolean consumeSuppressedSwing(){
  if(!suppressNextSwing)return false;
  suppressNextSwing=false;return true;
 }
 @Override public void onEnable(){lastFlickTime=0L;intercepting=false;pendingAttack=null;suppressNextSwing=false;}
 @Override public void onDisable(){cancelPendingAttack();}

 public boolean tryIntercept(EntityPlayerSP player,Entity target){
  if(!isEnabled()||!(target instanceof EntityLivingBase))return false;
  if(pendingAttack!=null){suppressNextSwing=true;return true;}
  if(requireSprint.get()&&!player.isSprinting())return false;
  long now=System.currentTimeMillis();
  if(now-lastFlickTime<cooldownMs.getValue()||random.nextInt(100)>=chance.getValue())return false;
  float baseYaw=getBaseYaw(player,target);
  Float flickYaw=resolveFlickYaw(player,(EntityLivingBase)target,baseYaw);
  if(flickYaw==null)return false;
  lastFlickTime=now;
  pendingAttack=new PendingAttack(player,target,player.worldObj,player.ticksExisted,
    player.rotationYaw,player.rotationPitch,player.rotationYawHead,flickYaw.floatValue());
  RotationUtil.setHeadFlick(player,flickYaw.floatValue());
  suppressNextSwing=true;
  return true;
 }

 @Override public void onTick(Minecraft client){
  PendingAttack pending=pendingAttack;
  if(pending==null)return;
  if(client==null||client.currentScreen!=null||client.thePlayer!=pending.player||client.theWorld!=pending.world){
   cancelPendingAttack();return;
  }
  if(pending.player.ticksExisted<=pending.scheduledTick)return;
  pendingAttack=null;
  try{
   if(isEnabled()&&pending.player.isEntityAlive()&&pending.target!=null&&!pending.target.isDead&&pending.target.worldObj==pending.world){
    intercepting=true;
    RotationUtil.sendLook(pending.player,pending.flickYaw,pending.player.rotationPitch);
    client.playerController.attackEntity(pending.player,pending.target);
    pending.player.swingItem();
   }
  }finally{
   if(isEnabled()&&pending.player==client.thePlayer&&pending.world==client.theWorld){
    RotationUtil.sendLook(pending.player,pending.originalYaw,pending.originalPitch);
   }
   RotationUtil.restoreHeadFlick(pending.player,pending.originalHeadYaw);
   intercepting=false;
  }
 }

 private void cancelPendingAttack(){
  PendingAttack pending=pendingAttack;pendingAttack=null;
  if(pending!=null)RotationUtil.restoreHeadFlick(pending.player,pending.originalHeadYaw);
  intercepting=false;
 }
 private static final class PendingAttack{
  final EntityPlayerSP player;final Entity target;final World world;final int scheduledTick;
  final float originalYaw,originalPitch,originalHeadYaw,flickYaw;
  PendingAttack(EntityPlayerSP p,Entity t,World w,int tick,float yaw,float pitch,float head,float flick){
   player=p;target=t;world=w;scheduledTick=tick;originalYaw=yaw;originalPitch=pitch;originalHeadYaw=head;flickYaw=flick;
  }
 }
 private float getBaseYaw(EntityPlayerSP player,Entity target){
  double dx=target.posX-player.posX,dz=target.posZ-player.posZ;
  return (float)(Math.atan2(-dx,dz)*(180.0/Math.PI));
 }
 private Float resolveFlickYaw(EntityPlayerSP player,EntityLivingBase target,float baseYaw){
  int m=mode.getIndex();if(m==MODE_VOID)return chooseVoidYaw(player,target,baseYaw);
  float lo=Math.min(angleMin.getValue(),angleMax.getValue()),hi=Math.max(angleMin.getValue(),angleMax.getValue());
  float angle=lo+random.nextFloat()*(hi-lo),side;
  KeyBinding left=Minecraft.getMinecraft().gameSettings.keyBindLeft,right=Minecraft.getMinecraft().gameSettings.keyBindRight;
  boolean l=left!=null&&left.isKeyDown(),r=right!=null&&right.isKeyDown();
  switch(m){
   case MODE_LEFT:side=-1F;break;case MODE_RIGHT:side=1F;break;
   case MODE_RANDOM:side=random.nextBoolean()?-1F:1F;break;
   case MODE_STRAFE:if(l&&!r)side=-1F;else if(r&&!l)side=1F;else return null;break;
   case MODE_STRAFE_INV:if(l&&!r)side=1F;else if(r&&!l)side=-1F;else return null;break;
   default:side=1F;
  }
  return Float.valueOf(baseYaw+side*angle);
 }
 private Float chooseVoidYaw(EntityPlayerSP player,EntityLivingBase target,float baseYaw){
  VoidTrajectory best=null;double vx=target.motionX,vz=target.motionZ,speed=Math.sqrt(vx*vx+vz*vz);boolean approaching=false;
  if(smartVoid.get()&&speed>0.05){
   double px=player.posX-target.posX,pz=player.posZ-target.posZ,len=Math.sqrt(px*px+pz*pz);
   if(len>0.01){px/=len;pz/=len;approaching=(vx*px+vz*pz)/speed>0.25;}
  }
  for(int i=0;i<VOID_YAW_STEPS;i++){
   float yaw=-180F+i*VOID_YAW_STEP;VoidTrajectory tr=scoreVoidTrajectory(player,target,yaw,baseYaw);if(tr==null)continue;
   double score=tr.baseScore;
   if(smartVoid.get()&&approaching){
    double kx=-MathHelper.sin(yaw*(float)Math.PI/180F),kz=MathHelper.cos(yaw*(float)Math.PI/180F);
    score+=(-(kx*vx+kz*vz)/speed)*3.5;
    float dev=Math.abs(MathHelper.wrapAngleTo180_float(yaw-baseYaw));if(dev>100F&&dev<160F)score+=1.2;
   }
   if(best==null||score>best.finalScore){tr.finalScore=score;best=tr;}
  }
  return best==null?null:Float.valueOf(best.yaw);
 }
 private VoidTrajectory scoreVoidTrajectory(EntityPlayerSP player,EntityLivingBase target,float yaw,float baseYaw){
  World world=player.worldObj;double rad=Math.toRadians(yaw),dx=-Math.sin(rad),dz=Math.cos(rad);
  double max=voidCheckDist.getValue(),first=Double.NaN,totalDepth=0,distance=VOID_PATH_STEP;int samples=0;
  int probeDepth=Math.min(voidDepth.getValue()+12,64);
  while(distance<=max+1.0E-6){
   AxisAlignedBB projected=target.getEntityBoundingBox().offset(dx*distance,0,dz*distance);
   if(!world.getCollidingBoundingBoxes(target,projected.contract(0.03,0,0.03)).isEmpty())break;
   int drop=projectedDrop(world,projected,probeDepth);
   if(drop>=voidDepth.getValue()){if(Double.isNaN(first))first=distance;samples++;totalDepth+=drop;}
   else if(!Double.isNaN(first))break;
   distance+=VOID_PATH_STEP;
  }
  if(Double.isNaN(first))return null;double run=samples*VOID_PATH_STEP;if(run<MIN_VOID_RUN)return null;
  float dev=Math.abs(MathHelper.wrapAngleTo180_float(yaw-baseYaw));
  VoidTrajectory t=new VoidTrajectory();t.yaw=yaw;t.baseScore=4.0/(first+0.25)+run*2.0+(totalDepth/samples)*0.05-dev*0.001;t.finalScore=t.baseScore;return t;
 }
 private int projectedDrop(World world,AxisAlignedBB box,int maxDepth){
  double inset=Math.min(0.08,Math.min(box.maxX-box.minX,box.maxZ-box.minZ)*0.15);
  AxisAlignedBB probe=new AxisAlignedBB(box.minX+inset,box.minY-0.08,box.minZ+inset,box.maxX-inset,box.minY+0.01,box.maxZ-inset);
  for(int d=0;d<maxDepth;d++)if(!world.getCollidingBoundingBoxes(null,probe.offset(0,-d,0)).isEmpty())return d;
  return maxDepth;
 }
 private static final class VoidTrajectory{float yaw;double baseScore,finalScore;}
}
