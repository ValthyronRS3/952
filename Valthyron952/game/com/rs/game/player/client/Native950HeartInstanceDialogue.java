package com.rs.game.player.client;

import com.rs.game.player.dialogue.Dialogue;
public final class Native950HeartInstanceDialogue extends Dialogue {
 private final Native950BHeartGeneral module;private final long opened=Native950BossClock.now();private boolean active,choosingSize;private Native950BossInstances.Settings settings;
 Native950HeartInstanceDialogue(Native950BHeartGeneral module){this.module=module;}
 public void start(){active=true;sendOptionsDialogue(module.room.name+" instance","Normal mode.","Hard mode (solo).","Normal mode practice.","Hard mode practice (solo).","Cancel.");}
 public void run(int interfaceId,int componentId){if(!active||interfaceId!=1188)return;
  if(Native950BossClock.now()-opened>200||!player.isActive()||player.hasFinished()||player.isDead()||!player.withinDistance(module.room.barrierTile,6)||Native950Instances.of(player)!=null){active=false;end();return;}
  if(!choosingSize){
   if(componentId!=OPTION_1&&componentId!=OPTION_2&&componentId!=OPTION_3&&componentId!=OPTION_4){active=false;end();return;}
   settings=new Native950BossInstances.Settings();settings.hardMode=componentId==OPTION_2||componentId==OPTION_4;settings.practice=componentId==OPTION_3||componentId==OPTION_4;
   if(!settings.hardMode){choosingSize=true;sendOptionsDialogue(module.room.name+(settings.practice?" practice instance":" instance"),"Solo (1 player).","Group (up to "+module.spec.maxPlayers()+" players).","Cancel.");return;}
   settings.maxPlayers=1;
  }else{if(componentId!=OPTION_1&&componentId!=OPTION_2){active=false;end();return;}settings.maxPlayers=componentId==OPTION_1?1:module.spec.maxPlayers();}
  active=false;end();module.create(player,settings);
 }
 public void finish(){active=false;}
}
