package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;
import java.nio.ByteBuffer;
import java.util.Arrays;

/** Prepaid leprechaun composting: fees, refunds, seven patch preferences, and clearing-triggered application. */
public final class Native950FarmingComposting {
    public static final int TAG=190;
    static final int CAP=60000,ALL=127;
    static final int[] FEES={500,1500,2500};
    static final String[] NAMES={"compost","supercompost","ultracompost"};
    static final String[] GROUPS={"Tree patches","Allotment patches","Hops patches","Bush patches","Herb patches","Flower patches","Special patches"};
    private Native950FarmingComposting(){ }
    static final class State {
        final int[] paid=new int[3];int mask=ALL;
        State copy(){State n=new State();System.arraycopy(paid,0,n.paid,0,3);n.mask=mask;return n;}
    }
    static State decode(byte[] data){
        State s=new State();if(data==null)return s;if(data.length!=8||data[0]!=1)return null;
        ByteBuffer b=ByteBuffer.wrap(data);b.get();for(int i=0;i<3;i++){s.paid[i]=b.getShort()&65535;if(s.paid[i]>CAP)return null;}
        s.mask=b.get()&255;return (s.mask&~ALL)==0?s:null;
    }
    static byte[] encode(State s){
        if(s==null||(s.mask&~ALL)!=0)throw new IllegalArgumentException("Invalid compost preferences");
        ByteBuffer b=ByteBuffer.allocate(8);b.put((byte)1);boolean empty=s.mask==ALL;
        for(int n:s.paid){if(n<0||n>CAP)throw new IllegalArgumentException("Invalid compost credits");b.putShort((short)n);empty&=n==0;}
        b.put((byte)s.mask);return empty?null:b.array();
    }
    static State state(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
    static int group(int family){
        switch(family){
            case Native950FarmingPatches.TREE:case Native950FarmingPatches.FRUIT_TREE:case Native950FarmingPatches.SPIRIT:case Native950FarmingPatches.ELDER:return 0;
            case Native950FarmingPatches.ALLOTMENT:return 1;case Native950FarmingPatches.HOPS:return 2;
            case Native950FarmingPatches.BUSH:return 3;case Native950FarmingPatches.HERB:return 4;case Native950FarmingPatches.FLOWER:return 5;
            default:return family<0?-1:6;
        }
    }
    /** The caller admits only an actual transition to an empty, fully raked patch. No credit is used merely by planting. */
    static Native950Farming.Plot apply(Player p,Native950Farming.Plot plot){
        int family=Native950Farming.family(plot.objectId),group=group(family);
        if(p==null||!p.isNative950()||group<0||Native950FarmingPatches.weedless(family)||plot.seedId!=0||!plot.cleared||plot.weeds()>0||plot.compost>0
                ||Native950FarmingExtras.occupied(p,plot.objectId))return plot;
        Native950FeatureState features=Native950FeatureState.stored(p);State service=decode(features.get(TAG));
        Native950Leprechaun.Stock stock=Native950Leprechaun.decode(features.get(Native950Leprechaun.FEATURE_TAG));
        int tier=-1;
        if(service!=null&&stock!=null&&(service.mask&(1<<group))!=0)
            for(int i=2;i>=0;i--)if(service.paid[i]>0&&stock.count(i+2)>0){tier=i;break;}
        boolean cape=Native950SkillcapePerks.farmingMaster(p);
        if(cape&&tier<2){
            p.sendMessage("Your Farming master cape treats the cleared patch with supercompost.");return fertilise(plot,2);
        }
        if(tier<0)return plot;
        Native950Leprechaun.verifyCacheBindings();State next=service.copy();next.paid[tier]--;
        Native950Leprechaun.Stock supplies=stock.copy();supplies.counts[tier+1]--;
        final Native950FeatureState updated;
        try{updated=features.with(TAG,encode(next)).with(Native950Leprechaun.FEATURE_TAG,Native950Leprechaun.encode(supplies));}
        catch(IllegalArgumentException full){return plot;}
        updated.commit(p);
        p.sendMessage("The tool leprechaun applies "+NAMES[tier]+" to your cleared patch.");
        if(supplies.count(tier+2)==0)p.sendMessage("You have no "+NAMES[tier]+" left stored with the tool leprechauns.");
        if(next.paid[tier]==0)p.sendMessage("Your prepaid "+NAMES[tier]+" applications have run out.");
        return fertilise(plot,tier+1);
    }
    private static Native950Farming.Plot fertilise(Native950Farming.Plot p,int rank){return new Native950Farming.Plot(p.objectId,p.x,p.y,p.plane,0,0,true,rank,0,p.flags,p.cycleAt);}
    public static void open(Player p,NPC npc){if(Native950Leprechaun.ready(p,npc)){Native950Leprechaun.verifyCacheBindings();p.getDialogueManager().startDialogue(new Service(npc,Service.BUY));}}
    public static void talk(Player p,NPC npc){if(Native950Leprechaun.ready(p,npc)){Native950Leprechaun.verifyCacheBindings();p.getDialogueManager().startDialogue(new Service(npc,Service.TALK));}}
    static boolean buy(Player p,NPC npc,int tier,int count,java.util.function.BooleanSupplier live){
        if(tier<0||tier>2||count<1||count>CAP||!Native950Leprechaun.ready(p,npc)||!live.getAsBoolean())return false;
        final Native950FeatureState features=Native950FeatureState.stored(p);State old=decode(features.get(TAG));if(old==null||count>CAP-old.paid[tier])return false;
        State next=old.copy();next.paid[tier]+=count;final Native950FeatureState updated;
        try{updated=features.with(TAG,encode(next));}catch(IllegalArgumentException full){return false;}
        if(!Native950TravelPayment.pay(p,count*FEES[tier],()->live.getAsBoolean()&&Native950Leprechaun.ready(p,npc)&&Native950FeatureState.stored(p)==features))return false;
        updated.commit(p);p.sendMessage("You prepay for "+count+" "+NAMES[tier]+" applications. Keep the matching compost in leprechaun storage.");return true;
    }
    static boolean refund(Player p,NPC npc,int tier,int count,java.util.function.BooleanSupplier live){
        if(tier<0||tier>2||count<1||count>CAP||!Native950Leprechaun.ready(p,npc)||!live.getAsBoolean())return false;
        final Native950FeatureState features=Native950FeatureState.stored(p);State old=decode(features.get(TAG));if(old==null||count>old.paid[tier])return false;
        long money=p.getMoneyPouchValue();int amount=count*FEES[tier];if(money<0||money>Native950MoneyPouch.LIMIT-amount)return false;
        State next=old.copy();next.paid[tier]-=count;final Native950FeatureState updated;
        try{updated=features.with(TAG,encode(next));}catch(IllegalArgumentException full){return false;}
        if(!p.getControlerManager().processMoneyPouch()||!p.getControlerManager().canAddInventoryItem(995,amount)||!live.getAsBoolean()
                ||!Native950Leprechaun.ready(p,npc)||Native950FeatureState.stored(p)!=features||p.getMoneyPouchValue()!=money)return false;
        updated.commit(p);p.setMoneyPouchValue(money+amount);p.sendMessage("Refunded "+amount+" coins for "+count+" unused "+NAMES[tier]+" applications.");return true;
    }
    private static final class Service extends Dialogue {
        static final int ROOT=0,BUY=1,REFUND=2,PATCHES=3,PAY=4,TOP_UP=5,REFUND_ASK=6,MORE=7,TEXT=8,END=9,TALK=10,TOOLS=11,TOOLS_ASK=12,TOOLS_MORE=13,WINKIN=14;
        final NPC npc;WorldTile at;Object controller;Channel channel;int mode,tier=-1,count,page,afterText;boolean pending;
        final java.util.ArrayDeque<String> speech=new java.util.ArrayDeque<>();int[] shown=new int[0];
        Service(NPC npc,int mode){this.npc=npc;this.mode=mode;}
        @Override public void start(){at=new WorldTile(player);controller=player.getControlerManager().getControler();channel=player.getRealChannel();if(mode==TALK)say(TALK,"Ah, 'tis a fine day! Can I help ye with tool storage, or a trip to Winkin's Farm, or what?");else render();}
        boolean live(){return player.getDialogueManager().getDialogue()==this&&Native950Leprechaun.ready(player,npc)&&at.matches(player)
                &&controller==player.getControlerManager().getControler()&&channel==player.getRealChannel();}
        void say(int next,String...lines){speech.clear();for(String line:lines)if(line!=null&&!line.isEmpty())speech.add(line);afterText=next;mode=TEXT;nextText();}
        void nextText(){if(!live()){end();return;}if(!speech.isEmpty()){sendNPCDialogue(npc.getId(),NORMAL,speech.remove());return;}mode=afterText;render();}
        void refundOffer(){State s=state(player);if(s==null){end();return;}if(s.paid[0]+s.paid[1]+s.paid[2]==0){say(END,"Ye've not paid fer anyway, weren't happening anyway.");return;}say(REFUND_ASK,"Don't suppose ye're lookin' for a refund then? I can give ye back all the money ye originally gave me.");}
        void render(){
            State s=state(player);if(!live()||s==null){end();return;}
            if(mode==END){end();return;}
            if(mode==TALK)sendOptionsDialogue("Choose...","Tool storage.","Winkin's Farm.","Composting.");
            else if(mode==TOOLS)sendOptionsDialogue("What would you like to say?","What tools can you store?","Open your tool store, please.","Actually, I'm fine.");
            else if(mode==TOOLS_ASK)sendOptionsDialogue("What would you like to say?","Yes, please.","What do you do with the tools you're storing?","No thanks, I'll keep hold of my stuff.");
            else if(mode==TOOLS_MORE)sendOptionsDialogue("What would you like to say?","Yes please.","What can you store?","No thanks, I'll keep hold of my stuff.");
            else if(mode==WINKIN)sendOptionsDialogue("What would you like to say?","Can you take me to Winkin's Farm?","Actually, I'm fine.");
            else if(mode==ROOT)sendOptionsDialogue("What would you like to say?","Can you compost patches for me?","Can you stop composting patches for me?","How much have I paid for?","Can I change which patches you compost?","Actually, I'm fine.");
            else if(mode==BUY||mode==REFUND){java.util.List<String> labels=new java.util.ArrayList<>();java.util.List<Integer> ids=new java.util.ArrayList<>();String[] names={"Normal compost.","Supercompost.","Ultracompost."};for(int i=0;i<3;i++)if(mode==BUY?s.paid[i]<CAP:s.paid[i]>0){labels.add(names[i]);ids.add(i);}if(labels.isEmpty()){say(END,mode==BUY?"Looks like yer all paid up.":"Looks like yer all refunded anyway! Phew...");return;}shown=new int[ids.size()];for(int i=0;i<shown.length;i++)shown[i]=ids.get(i);labels.add(mode==BUY?"Nothing":"Nothing.");sendOptionsDialogue(mode==BUY?"What do you want to top up?":"What do you want to refund?",labels.toArray(new String[0]));}
            else if(mode==PATCHES){if(page==0)sendOptionsDialogue("Select an Option","Toggle tree patches","Toggle allotment patches","Toggle hops patches","Toggle bush patches","[More Options]");else sendOptionsDialogue("Select an Option","Toggle herb patches","Toggle flower patches","Toggle miscellaneous patches","[Previous Options]");}
            else if(mode==PAY)sendOptionsDialogue("Pay "+(count*FEES[tier])+" coins?","Yes.","No.");
            else if(mode==TOP_UP||mode==REFUND_ASK||mode==MORE)sendOptionsDialogue("Select an Option","Yes.","No.");
        }
        void tools(){say(TOOLS_ASK,"We'll hold onto yer rake, seed dibber, spade, secateurs, waterin' can and trowel - but mind it's not one of them fancy trowels only archaeologists use.","We'll take a few buckets an' scarecrows off yer hands too, and even yer compost, supercompost and ultracompost. There's room in our shed for plenty of compost, so bring it on.","Also, if ye hands us yer Farming produce, we might be able to change it into banknotes.","So, do ye want to be using the store?");}
        void store(){if(!live())return;end();if(npc.getId()==Native950LeprechaunPotions.NPC_ID)Native950LeprechaunPotions.choose(player,npc,true);else Native950LeprechaunUi.open(player,npc);}
        void patches(){State s=state(player);if(s==null){end();return;}StringBuilder yes=new StringBuilder(),no=new StringBuilder();for(int i=0;i<7;i++){StringBuilder b=(s.mask&(1<<i))!=0?yes:no;b.append("<br>").append(GROUPS[i]);}page=0;say(PATCHES,yes.length()==0?null:"We'll currently use yer compost on:"+yes,no.length()==0?null:"We'll not use yer compost on"+no);}
        void quantity(int selected){State s=state(player);if(s==null)return;tier=selected;int maximum=mode==BUY?CAP-s.paid[tier]:s.paid[tier];if(maximum==0){render();return;}final int requestedMode=mode;final byte[] expected=encode(s);pending=true;
            Native950BankHooks.prompt(player,Native950BankHooks.Kind.FARMING_COMPOST,(mode==BUY?"Pay for":"Refund")+" how many (max "+String.format(java.util.Locale.ROOT,"%,d",maximum)+")?",answer->{
                if(!pending||!live())return;pending=false;State now=state(player);if(now==null||!Arrays.equals(expected,encode(now))||answer>maximum){render();return;}if(answer<=0){say(END,"Suit yourself.");return;}count=answer;if(requestedMode==BUY){mode=PAY;render();}else if(refund(player,npc,tier,count,this::live))say(END,"There you go!");else{player.sendMessage("The refund could not be completed.");mode=REFUND;render();}
            });
        }
        @Override public void run(int face,int component){
            if(!live()){end();return;}if(mode==TEXT){if(face==1184&&component==15)nextText();return;}if(face!=1188||component<8||component>28||(component-8)%5!=0)return;
            if(pending){boolean visible=Native950BankHooks.prompt(player)!=null;Native950BankHooks.cancelQuantityFor(player,Native950BankHooks.Kind.FARMING_COMPOST);pending=false;if(visible){render();return;}}
            int choice=(component-8)/5;State s=state(player);if(s==null){end();return;}
            if(mode==TALK){mode=choice==0?TOOLS:choice==1?WINKIN:ROOT;render();return;}
            if(mode==TOOLS){if(choice==0)tools();else if(choice==1)store();else end();return;}
            if(mode==TOOLS_ASK||mode==TOOLS_MORE){if(choice==0)store();else if(choice==2)say(END,"Ye must be dafter than ye look if ye likes luggin' yer tools everywhere ye goes.");else if(mode==TOOLS_MORE)tools();else say(TOOLS_MORE,"We leprechauns have a shed where we keep 'em. It's a magic shed, so ye can get yer items back from any of us leprechauns whenever ye want. Saves ye havin' to carry loads of stuff around the country!","So... do ye want to be using the store?");return;}
            if(mode==WINKIN){if(choice==0)player.sendMessage("Winkin's Farm is not available in this native world yet.");end();return;}
            if(mode==ROOT){if(choice==0)say(BUY,"Sure, we'll do it at every one o' yer patches using the compost you give us, but not fer free.","500 gold for regular compost, 1,500 gold for supercompost or 2,500 gold for ultracompost. Pay for up to 60,000 upfront.");else if(choice==1)refundOffer();else if(choice==2)say(TOP_UP,"We'll use "+s.paid[0]+" regular, "+s.paid[1]+" supercompost and "+s.paid[2]+" ultracompost. Want to top up?");else if(choice==3)patches();else end();return;}
            if(mode==BUY||mode==REFUND){if(choice>=shown.length){if(mode==BUY)refundOffer();else end();}else quantity(shown[choice]);return;}
            if(mode==PATCHES){int limit=page==0?4:3;if(choice>=limit){page=1-page;render();return;}int row=(page==0?0:4)+choice;s.mask^=1<<row;try{Native950FeatureState.put(player,TAG,encode(s));}catch(IllegalArgumentException full){player.sendMessage("Those preferences could not be saved.");render();return;}say(MORE,"Do ye want ta change some more?");return;}
            if(mode==PAY){boolean bought=choice==0&&buy(player,npc,tier,count,this::live);say(END,bought?"Don't ye worry 'bout compost no more, just keep yer storage topped up!":"Looks like ye can't pay up. Come back when ye can.");return;}
            if(mode==TOP_UP){if(choice==0){mode=BUY;render();}else refundOffer();return;}
            if(mode==REFUND_ASK){if(choice==0){mode=REFUND;render();}else end();return;}
            if(mode==MORE){if(choice==0){mode=PATCHES;render();}else end();}
        }
        @Override public void finish(){pending=false;speech.clear();Native950BankHooks.cancelQuantityFor(player,Native950BankHooks.Kind.FARMING_COMPOST);}
    }
}
