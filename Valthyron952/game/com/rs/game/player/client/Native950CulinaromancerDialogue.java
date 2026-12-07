package com.rs.game.player.client;
import com.rs.game.player.dialogue.Dialogue;
final class Native950CulinaromancerDialogue extends Dialogue {
 final Native950BCulinaromancer module;boolean open;long opened;Native950CulinaromancerDialogue(Native950BCulinaromancer m){module=m;}
 public void start(){open=true;opened=Native950BossClock.now();sendOptionsDialogue("Prayers and familiars cannot be used inside. Enter?","Enter the Culinaromancer's realm.","Not yet.");}
 public void run(int ui,int component){if(!open)return;open=false;end();if(component!=OPTION_1||player.isDead()||!player.withinDistance(Native950BCulinaromancer.PORTAL,3)||Native950BossClock.now()-opened>200)return;Native950BossInstances.create(player,module.spec,new Native950BossInstances.Settings());}
 public void finish(){open=false;}
}
