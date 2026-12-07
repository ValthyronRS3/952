package com.rs.game.player.client;
import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.dialogue.Dialogue;
/** Explicit repair selection, revalidated and exchanged atomically through native inventory custody. */
public final class Native950BarrelSmithDialogue extends Dialogue {
 private final NPC smith;private boolean open;private long started;
 Native950BarrelSmithDialogue(NPC n){smith=n;}
 public void start(){open=true;started=Native950BossClock.now();sendOptionsDialogue("Repair the anchor for 230,000 coins?","Yes, repair my anchor.","No, thanks.");}
 public void run(int ui,int component){if(!open)return;open=false;end();if(component!=OPTION_1||player.isDead()||player.hasFinished()||smith.hasFinished()||!player.withinDistance(smith,3)||Native950BossClock.now()-started>200||!Native950BBarrelchest.defeated(player))return;
  boolean understands=player.getInventory().containsItem(7144,1);if(!understands)for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if("Rocking Out".equals(q.name)&&Native950QuestRegistry.status(player,q.key)==2)understands=true;
  if(!understands){player.sendMessage("You need your book o' piracy to understand Smith.");return;}
  if(Native950Skilling.exchange(player,new Item[]{new Item(10888),new Item(995,230000)},new Item[]{new Item(10887)}))player.sendMessage("Smith repairs your barrelchest anchor.");else player.sendMessage("Bring the broken anchor and 230,000 coins in your backpack.");
 }
 public void finish(){open=false;}
}
