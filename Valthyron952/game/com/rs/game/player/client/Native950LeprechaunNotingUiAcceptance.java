package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.dialogue.Dialogue;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Native Note produce and item-on-NPC presentation after an atomic inventory exchange. */
public final class Native950LeprechaunNotingUiAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS leprechaun noting UI: "+checks+" checks; exact green7774 popup, NPC1184 responses, singular/plural counts, full backpacks, Falador cabbage and callback custody");System.exit(0);}
    static void reset(Native950QuestTestFixture f){f.input.walking();f.player.getControlerManager().forceStop();f.clearInventory();f.run(2);f.frames.clear();}
    static void use(Native950QuestTestFixture f,NPC n,int id){f.run(2);f.sync();f.frames.clear();f.useItemOnNpc(id,n);f.run(2);}
    static void speech(Native950QuestTestFixture f,String s){check(f.dialogue()==1184&&s.equals(f.text(1184,10)),"Wrong NPC response: "+f.text(1184,10));}
    static String result(int n){return "<col=00FF00>The leprechaun exchanges your "+(n==1?"item":"items")+" for: "+n+" x "+(n==1?"banknote":"banknotes")+".</col>";}
    static boolean popup(Native950QuestTestFixture f,int slot,int count){return Native950FarmingBinUiAcceptance.script(f,7774,result(count),(1473<<16)|5,slot,0);}
    static void run()throws Exception{
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("lepn55",new WorldTile(3217,3258,0))){NPC n=NPC.createNative950Diagnostic(3021,f.player.transform(1,0,0));Native950World.getInstance().addAuthoredNpc(n,null,0);
            try{
                for(int amount:new int[]{1,3,28}){reset(f);f.give(1942,amount);int slot=f.slot(1942);use(f,n,1942);check(f.amount(1942)==0&&f.amount(1943)==amount,"Actual item-on-leprechaun note transaction "+amount);check(popup(f,slot,amount)&&f.said(result(amount)),"Green native popup and matching chat count "+amount);check(!f.player.getNative950Dialogues().isOpen()&&!Native950InventionScreens.isOpen(f.player,848),"Item-use result invents no dialogue or modal");f.frames.clear();f.run(2);check(!popup(f,slot,amount),"Passive tick repeats noting popup");}
                reset(f);f.give(1942,3);f.give(199,2);Item other=new Item(1205,1,7);f.player.getInventory().items.set(27,other);use(f,n,1942);check(f.amount(1943)==3&&f.amount(199)==2&&f.amount(200)==0&&f.player.getInventory().getItem(27)==other,"Selected produce preserves other types and item metadata");
                reset(f);f.give(1942,3);f.give(199,2);f.give(1511,1);f.run(2);f.sync();f.frames.clear();f.npcClick(n,4);f.run(2);speech(f,"Here's some banknotes for ye.");check(f.amount(1943)==3&&f.amount(200)==2&&f.amount(1511)==1,"Note produce converts all eligible types only");check(Native950FarmingBinUiAcceptance.script(f,2374,(1184<<16)|8,3021),"NPC result uses actual leprechaun chathead");f.response(1184,15);check(!f.player.getNative950Dialogues().isOpen(),"NPC Continue closes result");
                reset(f);f.npcClick(n,4);f.run(2);speech(f,"There's nothing for me to exchange.");check(f.player.getInventory().getFreeSlots()==28,"Empty noting creates no items");
                reset(f);f.give(1511,1);use(f,n,1511);speech(f,"Nay, I've got no banknotes to exchange for that item.");check(f.amount(1511)==1,"Unsupported item preserved");
                reset(f);f.player.getInventory().items.set(0,new Item(1942,1,4));use(f,n,1942);check(f.amount(1943)==0&&f.player.getInventory().getItem(0).getCharges()==4&&!popup(f,0,1),"Metadata refusal emits no success popup");
                reset(f);f.give(1942,1);f.give(1943,Integer.MAX_VALUE);int slot=f.slot(1942);use(f,n,1942);check(f.amount(1942)==1&&f.amount(1943)==Integer.MAX_VALUE&&!popup(f,slot,1),"Overflow refusal emits no success popup");
                for(int mode=0;mode<5;mode++){reset(f);f.give(1942,2);final int m=mode,selected=f.slot(1942);final Item original=f.player.getInventory().getItem(selected);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){if(m==0)return false;if(m==1)player.getControlerManager().forceStop();if(m==2)player.getInventory().items.set(selected,new Item(id));if(m==3)Native950FeatureState.put(player,60012,new byte[]{1});if(m==4)player.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Other conversation","Stay","Leave");}public void run(int a,int b){}public void finish(){}});return true;}});use(f,n,1942);check(f.amount(1942)==2&&f.amount(1943)==0&&!popup(f,selected,2),"Controller/source/save/dialogue replacement cannot emit success or spend items "+mode);if(mode==2)check(f.player.getInventory().getItem(selected)!=original,"Replacement fixture exercised");if(mode==4)check(f.dialogue()==1188,"Noting did not replace callback's conversation");}
                reset(f);f.move(3055,3305,0);NPC cabbage=NPC.createNative950Diagnostic(7557,new WorldTile(3056,3305,0));Native950World.getInstance().addAuthoredNpc(cabbage,null,0);try{f.approachNpc(cabbage);f.give(1965,2);use(f,cabbage,1965);speech(f,"A cabbage? Don't ye go showing me yer cabbage; this whole farm stinks of the things! Take it away and get it exchanged somewhere else.");check(f.amount(1965)==2&&f.amount(1966)==0,"Falador cabbage preserved");}finally{World.removeNative950Npc(cabbage);}
            }finally{f.player.getControlerManager().forceStop();World.removeNative950Npc(n);}
        }
    }
}
