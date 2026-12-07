package com.rs.game.player.client;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;
/** Proven native chatbox options; pending reward custody survives closing the dialogue. */
public final class Native950KilnDialogue extends Dialogue {
 private final Native950BHarAken module;private final int mode;private int stage,chosen;private int[] rewards;private final long opened=Native950BossClock.now();
 Native950KilnDialogue(Native950BHarAken module,int mode){this.module=module;this.mode=mode;}
 public void start(){if(mode==0)sendOptionsDialogue("Sacrifice one fire cape to enter the Fight Kiln?","Yes, I accept.","No.");else if(mode==1)sendOptionsDialogue("Let us test our strength.","Let's fight.","No, let's just fight. And make it quick.","Not now.");else if(mode==3)sendOptionsDialogue("Leaving the Kiln will reset your progress.","Leave the kiln.","Stay.");else{int mask=Native950BossState.getInt(player,Native950BHarAken.KEY,1,0);List<Integer> ids=new ArrayList<Integer>();List<String> labels=new ArrayList<String>();String[] names={"The TokHaar-Kal-Ket.","The TokHaar-Kal-Xil.","The TokHaar-Kal-Mej.","The TokHaar-Kal-Mor."};for(int n=0;n<4;n++)if((mask&(1<<n))!=0){ids.add(Native950BHarAken.CAPES[n]);labels.add(names[n]);}ids.add(6571);labels.add("An uncut onyx.");rewards=new int[ids.size()];for(int n=0;n<ids.size();n++)rewards[n]=ids.get(n);sendOptionsDialogue("Choose your reward:",labels.toArray(new String[0]));}}
 public void run(int interfaceId,int componentId){if(player.hasFinished()||player.isDead()||Native950BossClock.now()-opened>300){end();return;}int option=componentId==OPTION_1?0:componentId==OPTION_2?1:componentId==OPTION_3?2:componentId==OPTION_4?3:componentId==OPTION_5?4:-1;if(option<0)return;
  if(mode==0){end();if(option==0&&player.withinDistance(Native950BHarAken.OUTSIDE,8)&&module.sacrifice(player))player.getDialogueManager().startDialogue(new Native950KilnDialogue(module,1));}
  else if(mode==1){end();if(option<2&&player.withinDistance(Native950BHarAken.OUTSIDE,8)){Native950BossState.setInt(player,Native950BHarAken.KEY,4,0,option);module.enter(player,Math.max(1,Native950BossWaves.resumeWave(player,Native950BHarAken.KEY)));}}
  else if(mode==3){end();if(option==0)Native950BossWaves.stop(player,false);}
  else if(stage==0){if(option>=rewards.length)return;chosen=rewards[option];stage=1;sendOptionsDialogue("Accept this reward?","Yes.","No.");}
  else{end();if(option==0&&module.claim(player,chosen))player.sendMessage("Let us test our strength again...soon...");}
 }
 public void finish(){}
}