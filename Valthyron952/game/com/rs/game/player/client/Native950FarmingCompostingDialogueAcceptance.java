package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Exact transcript choices and quantity responses over the native encrypted transport. */
public final class Native950FarmingCompostingDialogueAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[]args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS leprechaun compost dialogue: "+checks+" checks; exact native choices, chatheads, zero/refund/payment counts, two patch pages and callback custody");System.exit(0);
    }
    static Native950FarmingComposting.State state(Native950QuestTestFixture f){return Native950FarmingComposting.state(f.player);}
    static void state(Native950QuestTestFixture f,int a,int b,int c,int mask){Native950FarmingComposting.State s=new Native950FarmingComposting.State();s.paid[0]=a;s.paid[1]=b;s.paid[2]=c;s.mask=mask;Native950FeatureState.put(f.player,190,Native950FarmingComposting.encode(s));}
    static void reset(Native950QuestTestFixture f){f.input.walking();f.player.getControlerManager().forceStop();state(f,0,0,0,127);f.player.setMoneyPouchValue(10000);f.frames.clear();}
    static void open(Native950QuestTestFixture f,NPC n){f.input.walking();f.sync();f.frames.clear();f.npcClick(n,3);f.run(2);settle(f);select(f,2);check(f.dialogue()==1188,"Real Talk-to compost branch did not open1188 "+f.messages());}
    static void next(Native950QuestTestFixture f){f.frames.clear();f.response(1184,15);}
    static void select(Native950QuestTestFixture f,int n){f.frames.clear();f.response(1188,8+5*n);}
    static void settle(Native950QuestTestFixture f){for(int i=0;i<5&&f.dialogue()==1184;i++)next(f);}
    static void buyMenu(Native950QuestTestFixture f,NPC n){open(f,n);select(f,0);settle(f);}
    static void refundMenu(Native950QuestTestFixture f,NPC n){open(f,n);select(f,1);settle(f);select(f,0);}
    static void count(Native950QuestTestFixture f,long n){f.frames.clear();Native950LeprechaunUiAcceptance.count(f,n);}
    static void options(Native950QuestTestFixture f,String title,String...labels){Object[] a={labels.length,title,"","","","",""};for(int i=0;i<labels.length;i++)a[i+2]=labels[i];check(f.dialogue()==1188&&Native950FarmingBinUiAcceptance.script(f,5589,a),"Exact1188 choices missing: "+title+Arrays.toString(labels));}
    static void speech(Native950QuestTestFixture f,String text){check(f.dialogue()==1184&&text.equals(f.text(1184,10)),"NPC speech missing: "+text+" got "+f.text(1184,10));}
    static void run()throws Exception{
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("compost54",new WorldTile(3217,3258,0))){
            NPC n=NPC.createNative950Diagnostic(3021,f.player.transform(1,0,0));Native950World.getInstance().addAuthoredNpc(n,null,0);
            try{
                reset(f);f.sync();f.npcClick(n,5);f.run(2);options(f,"What do you want to top up?","Normal compost.","Supercompost.","Ultracompost.","Nothing");check(f.text(1184,10)==null,"Compost shortcut skips Talk-to introduction");
                reset(f);f.npcClick(n,3);f.run(2);speech(f,"Ah, 'tis a fine day! Can I help ye with tool storage, or a trip to Winkin's Farm, or what?");next(f);options(f,"Choose...","Tool storage.","Winkin's Farm.","Composting.");select(f,0);options(f,"What would you like to say?","What tools can you store?","Open your tool store, please.","Actually, I'm fine.");select(f,1);check(Native950InventionScreens.isOpen(f.player,761)&&Native950LeprechaunUi.view(f.player)!=null,"Talk-to opens real Farming Store761");
                reset(f);open(f,n);options(f,"What would you like to say?","Can you compost patches for me?","Can you stop composting patches for me?","How much have I paid for?","Can I change which patches you compost?","Actually, I'm fine.");
                select(f,0);speech(f,"Sure, we'll do it at every one o' yer patches using the compost you give us, but not fer free.");next(f);
                speech(f,"500 gold for regular compost, 1,500 gold for supercompost or 2,500 gold for ultracompost. Pay for up to 60,000 upfront.");next(f);
                options(f,"What do you want to top up?","Normal compost.","Supercompost.","Ultracompost.","Nothing");
                select(f,0);check(Native950FarmingBinUiAcceptance.script(f,17396,"Pay for how many (max 60,000)?")&&Native950BankHooks.inputActive(f.player),"Exact top-up numeric prompt");count(f,0);speech(f,"Suit yourself.");next(f);check(f.dialogue()==-1&&state(f).paid[0]==0&&f.player.getMoneyPouchValue()==10000,"Zero ends conversation without payment");
                reset(f);state(f,60000,59998,60000,127);buyMenu(f,n);options(f,"What do you want to top up?","Supercompost.","Nothing");select(f,0);check(Native950FarmingBinUiAcceptance.script(f,17396,"Pay for how many (max 2)?"),"Remaining cap prompt");count(f,2);options(f,"Pay 3000 coins?","Yes.","No.");select(f,0);speech(f,"Don't ye worry 'bout compost no more, just keep yer storage topped up!");check(state(f).paid[1]==60000&&f.player.getMoneyPouchValue()==7000,"Filtered tier maps to supercompost and exact fee");settle(f);
                open(f,n);select(f,0);next(f);next(f);speech(f,"Looks like yer all paid up.");settle(f);
                reset(f);state(f,0,0,3,127);refundMenu(f,n);options(f,"What do you want to refund?","Ultracompost.","Nothing.");select(f,0);check(Native950FarmingBinUiAcceptance.script(f,17396,"Refund how many (max 3)?"),"Exact refund input");count(f,2);speech(f,"There you go!");check(state(f).paid[2]==1&&f.player.getMoneyPouchValue()==15000,"Actual refund gives2500 per unused ultra");settle(f);
                refundMenu(f,n);select(f,0);count(f,0);speech(f,"Suit yourself.");check(state(f).paid[2]==1&&f.player.getMoneyPouchValue()==15000,"Refund zero does not spend credit");settle(f);
                reset(f);open(f,n);select(f,1);speech(f,"Ye've not paid fer anyway, weren't happening anyway.");settle(f);
                reset(f);state(f,1,2,3,127);open(f,n);select(f,2);speech(f,"We'll use 1 regular, 2 supercompost and 3 ultracompost. Want to top up?");next(f);options(f,"Select an Option","Yes.","No.");select(f,1);speech(f,"Don't suppose ye're lookin' for a refund then? I can give ye back all the money ye originally gave me.");next(f);select(f,1);check(f.dialogue()==-1,"Decline refund closes");
                reset(f);open(f,n);select(f,3);speech(f,"We'll currently use yer compost on:<br>Tree patches<br>Allotment patches<br>Hops patches<br>Bush patches<br>Herb patches<br>Flower patches<br>Special patches");next(f);
                options(f,"Select an Option","Toggle tree patches","Toggle allotment patches","Toggle hops patches","Toggle bush patches","[More Options]");select(f,4);
                options(f,"Select an Option","Toggle herb patches","Toggle flower patches","Toggle miscellaneous patches","[Previous Options]");select(f,2);speech(f,"Do ye want ta change some more?");check(state(f).mask==63,"Second-page special toggle");next(f);select(f,0);options(f,"Select an Option","Toggle herb patches","Toggle flower patches","Toggle miscellaneous patches","[Previous Options]");select(f,3);options(f,"Select an Option","Toggle tree patches","Toggle allotment patches","Toggle hops patches","Toggle bush patches","[More Options]");
                open(f,n);select(f,3);speech(f,"We'll currently use yer compost on:<br>Tree patches<br>Allotment patches<br>Hops patches<br>Bush patches<br>Herb patches<br>Flower patches");next(f);speech(f,"We'll not use yer compost on<br>Special patches");next(f);check(f.dialogue()==1188,"Both patch summaries continue to first page");
                reset(f);state(f,0,0,0,0);open(f,n);select(f,3);speech(f,"We'll not use yer compost on<br>Tree patches<br>Allotment patches<br>Hops patches<br>Bush patches<br>Herb patches<br>Flower patches<br>Special patches");next(f);check(f.dialogue()==1188,"Empty enabled list omitted");
                reset(f);buyMenu(f,n);select(f,0);byte[] before=Native950FeatureState.stored(f.player).get(190);count(f,-1);check(!Native950BankHooks.inputActive(f.player)&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(190))&&f.player.getMoneyPouchValue()==10000,"Negative input ignored without transaction");
                reset(f);buyMenu(f,n);select(f,0);state(f,1,0,0,127);count(f,1);check(state(f).paid[0]==1&&f.player.getMoneyPouchValue()==10000&&f.dialogue()==1188,"Changed saved state rejects delayed count");
                for(int mode=0;mode<4;mode++){
                    reset(f);final int m=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processMoneyPouch(){if(m==0)return false;if(m==1)player.getDialogueManager().finishDialogue();if(m==2)player.getControlerManager().forceStop();if(m==3)Native950FeatureState.put(player,60010,new byte[]{1});return true;}});
                    buyMenu(f,n);select(f,0);count(f,1);select(f,0);check(state(f).paid[0]==0&&f.player.getMoneyPouchValue()==10000,"Payment controller veto/close/replacement/save mutation atomic "+mode);
                }
                for(int mode=0;mode<3;mode++){
                    reset(f);state(f,2,0,0,127);final int m=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){if(m==0)return false;if(m==1)player.getDialogueManager().finishDialogue();if(m==2)player.getControlerManager().forceStop();return true;}});
                    refundMenu(f,n);select(f,0);count(f,1);check(state(f).paid[0]==2&&f.player.getMoneyPouchValue()==10000,"Refund controller veto/close/replacement atomic "+mode);
                }
                reset(f);for(Native950BankHooks.Kind kind:Native950BankHooks.Kind.values())if(kind!=Native950BankHooks.Kind.FARMING_COMPOST){final int[] called={0};Native950BankHooks.prompt(f.player,kind,"Test",a->called[0]++);count(f,0);check(called[0]==0,"Unrelated count owner still refuses zero "+kind);}
            }finally{f.player.getControlerManager().forceStop();World.removeNative950Npc(n);}
        }
    }
}
