package com.rs.game.player.client;
import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.WorldTile;
import io.netty.channel.Channel;

/** Wiki-aligned state branches; quest summaries remain local where no supplied transcript exists. */
public final class Native950RestlessGhostDialogue extends Dialogue {
 private final NPC npc;private Channel owner;private Object controller;private WorldTile anchor;private String detail;
 public Native950RestlessGhostDialogue(NPC npc){this.npc=npc;}
 private boolean alive(){return player.getDialogueManager().getDialogue()==this&&owner==player.getRealChannel()&&controller==player.getControlerManager().getControler()&&anchor.matches(npc)&&Native950RestlessGhost.near(player,npc);}
 private void closeOwned(){if(player.getDialogueManager().getDialogue()==this)end();}
 @Override public void start(){owner=player.getRealChannel();controller=player.getControlerManager().getControler();anchor=new WorldTile(npc);if(!alive()){closeOwned();return;}
  if(!Native950RestlessGhost.valid(player)){detail="Your saved quest progress is unavailable.";page(30);return;}
  int s=Native950RestlessGhost.stage(player);
  if(npc.getId()==Native950RestlessGhost.AERECK){page(s==0?0:s==5?20:10);return;}
  if(npc.getId()==Native950RestlessGhost.URHNEY){page(s==0?40:41);return;}
  if(!Native950RestlessGhost.wearing(player)){page(60);return;}
  if(s==2){page(50);return;}
  detail=s>=3?(carrying(Native950RestlessGhost.SKULL)?"You've found my skull! Put it in my coffin so I can rest."
      :Native950RestlessGhost.owns(player,Native950RestlessGhost.SKULL)?"You found my skull. Fetch it from your bank and put it in my coffin."
      :"Keep looking near the mining spot south of this graveyard. I hope my skull is still there.")
      :"Please ask Father Aereck to help me find peace.";page(30);
 }
 @Override public void run(int face,int component){
  if(!alive()){closeOwned();return;}boolean option=stage==1||stage==21||stage==42||stage==51;
  if(stage==61){if(face==1191&&component==15)closeOwned();return;}
  if(option?(face!=1188||component<8||component>13||(component-8)%5!=0):(face!=1184||component!=15))return;
  switch(stage){
   case 0:page(1);break;
   case 1:if(component==OPTION_1&&Native950QuestRegistry.start(player,Native950RestlessGhost.QUEST_KEY))page(10);else closeOwned();break;
   case 20:if(Native950RestlessGhost.flags(player)==0)page(21);else closeOwned();break;
   case 21:if(component==OPTION_1){detail=Native950RestlessGhost.claimRewards(player,npc)?"Here are your Prayer XP lamp and five ancient bones. Rub the lamp and bury the bones when you are ready.":"Please make six spaces in your backpack, then ask me again.";if(alive())page(30);}else closeOwned();break;
   case 41:page(42);break;
   case 42:if(component==OPTION_1)amulet();else closeOwned();break;
   case 50:page(51);break;
   case 51:if(component==OPTION_1&&Native950RestlessGhost.learnSkull(player,npc)){detail="My body's skull is missing. I was attacked by a warlock while mining south of this graveyard. Please find my skull and return it to my coffin.";page(30);}else closeOwned();break;
   case 60:if(carrying(Native950RestlessGhost.AMULET))page(61);else closeOwned();break;
   default:closeOwned();
  }
 }
 private void page(int next){if(!alive()){closeOwned();return;}stage=(byte)next;
  switch(next){
   case 0:sendNPCDialogue(npc.getId(),NORMAL,"Welcome to the church of holy Saradomin.","A restless ghost haunts our cemetery. Would you help me discover what is keeping the spirit here?");break;
   case 1:sendOptionsDialogue("Start The Restless Ghost?","Accept Quest","Not Right Now");break;
   case 10:sendNPCDialogue(npc.getId(),NORMAL,aereckProgress());break;
   case 20:sendNPCDialogue(npc.getId(),NORMAL,Native950RestlessGhost.flags(player)==0?"Thank you for freeing the spirit. I still have your Prayer XP lamp and five ancient bones.":"The spirit can finally rest. Thank you for helping our church.");break;
   case 21:sendOptionsDialogue("Father Aereck","Collect my quest rewards.","I'll return later.");break;
   case 40:case 41:sendNPCDialogue(npc.getId(),NORMAL,"Go away! I'm meditating!");break;
   case 42:sendOptionsDialogue("Father Urhney",Native950RestlessGhost.stage(player)==1?"Father Aereck sent me to talk to you.":"I've lost that ghostspeak amulet you gave me.","Goodbye.");break;
   case 50:sendNPCDialogue(npc.getId(),NORMAL,"At last, someone can understand me! Can you help me stop being a ghost?");break;
   case 51:sendOptionsDialogue("Select an Option","Yes, what is keeping you here?","No, you're scary!");break;
   case 60:sendNPCDialogue(npc.getId(),NORMAL,"Wooo wooo wooooo!");break;
   case 61:sendPlayerDialogue(NORMAL,"I should wear the ghostspeak amulet in my backpack before trying to understand him.");break;
   case 30:sendNPCDialogue(npc.getId(),NORMAL,detail);break;
   default:closeOwned();
  }
 }
 private boolean carrying(int id){return player.getInventory().containsItem(id,1);}
 private String aereckProgress(){
  int s=Native950RestlessGhost.stage(player);
  if(s==1)return "Father Urhney knows about ghosts. Follow the path south through the cemetery, then keep to the swamp coastline to find his shack.";
  if(s==2)return "Father Urhney gave you an amulet for talking to ghosts? I hope it helps. Let me know when the ghost has gone.";
  if(s==3)return "So the ghost's body is missing its skull? That could explain why it cannot rest. Good luck finding it.";
  return carrying(Native950RestlessGhost.SKULL)?"You've found the skull! Put it in the ghost's coffin and see what happens."
      :Native950RestlessGhost.owns(player,Native950RestlessGhost.SKULL)?"The skull is in your bank. Retrieve it and put it in the ghost's coffin."
      :"You've lost the skull? Try searching where you found it before.";
 }
 private void amulet(){
  boolean had=Native950RestlessGhost.owns(player,Native950RestlessGhost.AMULET);
  boolean withPlayer=carrying(Native950RestlessGhost.AMULET)
      ||player.getEquipment().getItems().get(2)!=null&&player.getEquipment().getItems().get(2).getId()==Native950RestlessGhost.AMULET;
  int before=Native950RestlessGhost.stage(player);
  boolean given=Native950RestlessGhost.giveAmulet(player,npc);
  if(!alive())return;
  if(!given)detail="Make room for the amulet in your backpack, then ask again.";
  else if(had)detail=withPlayer?"What are you talking about? I can see you've got it with you."
      :"Why do you insist on wasting my time? Has it even occurred to you to look in your bank? Now go away!";
  else if(before>1)detail="How careless can you get? Those things aren't easy to come by, you know! It's a good job I've got a spare.";
  else detail="Wear this ghostspeak amulet and ask the spirit what unfinished task keeps it here. Helping it finish that task may allow it to rest.";
  page(30);
 }
 @Override public void finish(){}
}
