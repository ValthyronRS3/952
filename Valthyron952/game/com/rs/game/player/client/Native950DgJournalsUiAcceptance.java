package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.content.dungeoneering.journals.Chronicles;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Actual encrypted journal catalogue/read/pause controls, full text conservation and saved unlock authority. */
public final class Native950DgJournalsUiAcceptance {
 static int checks,inputs;
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: native Dungeoneering journals "+checks+" checks, "+inputs+" encrypted inputs");
 }
 static void run()throws Exception{
  Native950DgJournalsUi.verify();check(Native950DgJournalsUi.COMPONENTS.length==75,"All75 current corpus entries have unique authored native cards");
  Set<Integer> cards=new HashSet<>();for(int n:Native950DgJournalsUi.COMPONENTS)check(cards.add(n),"Unique catalogue card "+n);
  for(Chronicles c:Chronicles.values()){
   String expected=String.join(" ",c.getPages()).replace("<br>"," ").trim().replaceAll("\\s+"," ");StringBuilder actual=new StringBuilder();
   for(String[] spread:Native950DgJournalsUi.spreads(c)){check(spread.length==22,"Complete native text fields for "+c.name());for(String line:spread)actual.append(line).append(' ');}
   check(expected.equals(actual.toString().trim().replaceAll("\\s+"," ")),"Every word retained for "+c.name());
  }
  Native950QuestTestFixture f=new Native950QuestTestFixture("dgjournal",new WorldTile(3217,3258,0));
  try{
   Native950DgJournals.open(f.player);f.drain();check(face(f)==948&&f.opened(1477,736,948),"Empty earned catalogue opens actual948");check(!f.player.getDialogueManager().hasDialogue(),"Catalogue is not a chat chooser");
   f.button(948,297,1,-1,-1);check(face(f)==948,"Forged locked Bilrach card stays locked");
   f.button(948,297,2,-1,-1);check(face(f)==948,"Wrong operation ignored");
   Native950DgJournalsUi.close(f.player);f.give(15708,1);f.run(2);f.itemOption(f.slot(15708),1);f.run(1);check(face(f)==-1&&!Native950DgRewardState.read(f.player).known(15708),"Unrecorded inventory Read cannot grant unlock");
   Native950DgRewardState state=Native950DgRewardState.read(f.player);state.learn(15708);state.prepare(f.player).commit(f.player);
   f.itemOption(f.slot(15708),1);f.run(1);check(face(f)==937&&f.opened(1477,736,937),"Actual inventory Read mounts matching native937 book");
   check(f.text(937,2).equals(Chronicles.BILPART1.getTitle()),"Native title comes from the selected journal");check(f.text(937,59).equals("1")&&f.text(937,58).equals("2"),"Authored left/right page labels populated");
   Native950DgJournalsUi.View v=Native950DgJournalsUi.view(f.player);f.response(937,56);check(v.page==0,"Previous at first spread is bounded");
   if(v.spreads.size()>1){f.response(937,57);check(v.page==1,"Real pause response advances spread");f.response(937,56);check(v.page==0,"Real pause response goes back");}
   f.button(937,57,1,-1,-1);check(v.page==0,"Action-button spoof cannot turn pause-based page");f.response(937,99);check(v.page==0,"Unknown pause component cannot advance");
   f.button(937,1,1,-1,-1);check(face(f)==948,"Authored Back returns to catalogue");check("Chronicles of Bilrach".equals(f.text(948,201)),"Earned group reveals native heading");check("?????".equals(f.text(948,175)),"Unimplemented Marmaros drops do not invent unlocks");
   state=Native950DgRewardState.read(f.player);for(int id:Native950DgRewardData.JOURNALS)state.learn(id);state.prepare(f.player).commit(f.player);
   for(Chronicles c:Chronicles.values())if(Native950DgRewardData.JOURNALS.contains(c.getItemId())){
    Native950DgJournalsUi.close(f.player);Native950DgJournals.open(f.player);f.button(948,Native950DgJournalsUi.COMPONENTS[c.ordinal()],1,-1,-1);v=Native950DgJournalsUi.view(f.player);
    check(v!=null&&v.face==937&&v.source==c,"Native card selects exact recorded item "+c.getItemId());
    for(int page=1;page<v.spreads.size();page++){f.response(937,57);check(v.page==page,"Next exact spread "+page+" of "+c.name());}
    int last=v.page;f.response(937,57);check(v.page==last,"Last spread is bounded for "+c.name());
    for(int line=0;line<22;line++)check(v.spreads.get(last)[line].equals(f.text(937,26+line)),"Final native text including cleared blanks "+line);
   }
   Native950DgJournalsUi.close(f.player);Native950DgJournals.open(f.player);f.button(948,297,1,0,-1);check(face(f)==948,"Forged slot cannot select static card");f.button(948,297,1,-1,15708);check(face(f)==948,"Forged item payload cannot select static card");
   f.input.walking();check(face(f)==-1,"Walking immediately retires catalogue before a path succeeds");f.button(948,297,1,-1,-1);check(face(f)==-1,"Stale catalogue input cannot reopen book");
   Native950DgJournals.open(f.player);f.player.setLocation(new WorldTile(3218,3258,0));f.run(1);check(face(f)==-1,"External relocation retires view");
   Native950DgJournals.open(f.player);f.button(948,3,1,-1,-1);check(face(f)==-1,"Native catalogue Close retires view");
   Native950DgJournals.read(f.player,15708,0);f.button(937,60,1,-1,-1);check(face(f)==-1,"Native book Close retires view");
   f.player.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean processButtonClick(int face,int component,int slot,int item,int packet){Native950DgJournalsUi.close(player);return true;}});
   Native950DgJournals.open(f.player);f.button(948,297,1,-1,-1);check(face(f)==-1,"Controller callback closing source prevents deferred book selection");f.player.getControlerManager().removeControlerWithoutCheck();
   Native950DgJournals.read(f.player,15708,0);v=Native950DgJournalsUi.view(f.player);byte[] before=Native950BossState.get(f.player,Native950DgRewardData.KEY,0);Native950BossState.set(f.player,Native950DgRewardData.KEY,0,new byte[]{99});f.response(937,57);check(face(f)==-1&&Native950BossState.get(f.player,Native950DgRewardData.KEY,0)[0]==99,"Corrupt recorded state retires reader without overwriting bytes");Native950BossState.set(f.player,Native950DgRewardData.KEY,0,before);
   inputs+=f.inputs;f=f.relog("dgjournal");Native950DgJournals.open(f.player);f.button(948,239,1,-1,-1);check(face(f)==937&&Native950DgJournalsUi.view(f.player).source==Chronicles.BILPART30,"Real saved relog restores exact30th native chronicle");
   check(!f.player.getDialogueManager().hasDialogue(),"Entire reading path stays outside chat-dialogue authority");inputs+=f.inputs;
  }finally{f.close();}
 }
 static int face(Native950QuestTestFixture f){Native950DgJournalsUi.View v=Native950DgJournalsUi.view(f.player);return v==null?-1:v.face;}
 static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
}
