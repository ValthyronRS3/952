package com.rs.game.player.client;
import com.rs.game.npc.NPC;import com.rs.game.player.dialogue.Dialogue;
final class Native950DreamMentorDialogue extends Dialogue {
 final Native950BDreamMentorBosses module;final NPC guide;boolean open;long opened;
 Native950DreamMentorDialogue(Native950BDreamMentorBosses m,NPC n){module=m;guide=n;}
 public void start(){open=true;opened=Native950BossClock.now();sendOptionsDialogue(guide.getId()==4511?"Help Cyrisus overcome his fears?":"Enter Cyrisus's dream?",guide.getId()==4511?"Prepare the Potion of Shared Dreaming.":"Enter the dream.","Not yet.");}
 public void run(int ui,int component){if(!open)return;open=false;end();if(component!=OPTION_1||player.isDead()||guide.hasFinished()||!player.withinDistance(guide,3)||Native950BossClock.now()-opened>200)return;if(guide.getId()==4511)module.vial(player);else Native950BossInstances.create(player,module.spec,new Native950BossInstances.Settings());}
 public void finish(){open=false;}
}
