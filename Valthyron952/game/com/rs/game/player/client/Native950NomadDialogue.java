package com.rs.game.player.client;
import com.rs.game.npc.NPC;import com.rs.game.player.dialogue.Dialogue;
final class Native950NomadDialogue extends Dialogue {
 final Native950BNomad module;final NPC guide;boolean open;long opened;
 Native950NomadDialogue(Native950BNomad m,NPC n){module=m;guide=n;}
 public void start(){open=true;opened=Native950BossClock.now();sendOptionsDialogue("Investigate Nomad's temple?","Confront Nomad.","Not yet.");}
 public void run(int ui,int component){if(!open)return;open=false;end();if(component==OPTION_1&&!player.isDead()&&!guide.hasFinished()&&player.withinDistance(guide,3)&&Native950BossClock.now()-opened<=200)Native950BossInstances.create(player,module.spec,new Native950BossInstances.Settings());}
 public void finish(){open=false;}
}
