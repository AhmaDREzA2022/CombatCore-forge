package com.combatcore.module;
import com.combatcore.config.ConfigManager;
import com.combatcore.module.combat.BlockHit;
import com.combatcore.module.combat.HitFlick;
import com.combatcore.module.combat.JumpReset;
import com.combatcore.module.combat.STap;
import com.combatcore.module.combat.WTap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ChatComponentText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager{
 private final List<Module> modules=new ArrayList<Module>();private boolean screenWasOpen;
 public ModuleManager(){modules.add(new WTap());modules.add(new STap());modules.add(new JumpReset());modules.add(new BlockHit());modules.add(new HitFlick());}
 public List<Module> getModules(){return Collections.unmodifiableList(modules);}
 public Module get(String name){for(Module m:modules)if(m.getName().equalsIgnoreCase(name))return m;return null;}
 public void tick(Minecraft client){
  if(client.gameSettings==null)return;boolean screenOpen=client.currentScreen!=null;
  if(screenOpen&&!screenWasOpen)restoreEnabled(client);screenWasOpen=screenOpen;
  boolean inGame=client.thePlayer!=null&&client.theWorld!=null;
  for(Module module:modules){
   boolean pressed=module.consumeClick();
   if(pressed&&!screenOpen){module.toggle();ConfigManager.markDirty();sendToggleMessage(client,module);}
   // Continue ticking Hit Flick with a GUI open so a queued flick is restored.
   if(module.isEnabled()&&inGame&&(!screenOpen||module instanceof HitFlick))module.onTick(client);
  }
 }
 public void onAttack(Entity target){
  Minecraft client=Minecraft.getMinecraft();
  if(client==null||client.currentScreen!=null||client.thePlayer==null)return;
  if(target==null||target==client.thePlayer||!(target instanceof EntityLivingBase))return;
  for(Module module:modules)if(module.isEnabled())module.onAttack(target);
 }
 public void restoreEnabled(Minecraft client){for(Module m:modules)if(m.isEnabled())m.restoreKeys();}
 private void sendToggleMessage(Minecraft client,Module module){
  if(client.thePlayer==null)return;
  client.thePlayer.addChatMessage(new ChatComponentText("\u00a78[\u00a77Combat Core\u00a78] \u00a7r"+module.getName()+": "+(module.isEnabled()?"\u00a7aON":"\u00a7cOFF")));
 }
}
