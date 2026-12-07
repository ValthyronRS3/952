package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.QuestManager;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.*;

/** Quest list shared by the HUD and Adventure page; navigation temporarily moves the same face. */
public final class Native950Quests {
    private static final int LIST=1783,DETAIL=1500;
    // Sort dropdown rows = enum 2243 (pinned in quest-ui-950.properties). OpenRS2 2721 has 11 (0 Alphabetical,
    // 1 Difficulty, ..., 10 Timeline): the 21 Sep 2026 patch "Reintroduced the difficulty category for quests"
    // (https://runescape.wiki/w/Quest_List#Sorting_feature). Varbit 315 (varp 115 bits 5..8) holds 0..15.
    private static final int SORT_ROWS=11;
    private final Player player;
    private final Channel channel;
    private final Runnable openOverview;
    private boolean open,summaryOpen,initialized,sorting,journal;
    private int selected=-1,active=-1,historyIndex=-1;
    private final List<Integer> history=new ArrayList<>();
    /**
     * DIALOGUE-UI: the quest accept screen. A quest NPC's "Accept Quest / Not Right Now" is the Quest Overview of that
     * quest with its accept bar 1500:400 shown (405/407 "Not Right Now", 408/410 "Accept Quest") instead of the nav bar
     * 411; wiki Transcript:Cook's Assistant: {{Tact|opens=Quest Overview}} with the options Not Right Now / Accept Quest;
     * wiki Quest Overview: "an interface shown at the start of a quest". Browsing the list never arms the bar.
     */
    static final class Offer {
        final int key; final Runnable accept, decline, cancel;
        Offer(int key, Runnable accept, Runnable decline, Runnable cancel) { this.key = key; this.accept = accept; this.decline = decline; this.cancel = cancel; }
    }
    private static final Object SELF = new Object();
    private Offer offer;
    private Runnable openForOffer, closeMenu;
    /** The session router's quest page owner (registered by {@link #setOfferControls}), or null. */
    static Native950Quests of(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(SELF); return v instanceof Native950Quests ? (Native950Quests) v : null; }
    /** {@code open}: mounts Adventures > Quests without ending the conversation that offers the quest; {@code close}: closes the window. */
    public void setOfferControls(Runnable open, Runnable close) { openForOffer = open; closeMenu = close; player.getTemporaryAttributtes().put(SELF, this); }
    /** The quest whose accept bar is up, or -1. */
    int offeredQuest() { return offer == null ? -1 : offer.key; }
    /**
     * Shows {@code key}'s overview with the accept bar. {@code accept}/{@code decline} run after the window closed;
     * {@code cancel} runs when the window closes (or another quest is selected) without an answer. False when the page
     * cannot be shown here (the caller keeps its chatbox menu).
     */
    boolean offer(int key, Runnable accept, Runnable decline, Runnable cancel) {
        if (openForOffer == null || Native950QuestCatalog.get(key) == null) return false;
        dropOffer();
        if (!open) { openForOffer.run(); if (!open) return false; }
        offer = new Offer(key, accept, decline, cancel);
        select(key, true, false);
        return true;
    }
    private void offerBar(boolean shown) {
        hide(400, !shown); hide(411, shown);
        channel.write(Native950Packets.interfaceEvents(DETAIL, 410, -1, -1, shown ? 2 : 0));
        channel.write(Native950Packets.interfaceEvents(DETAIL, 407, -1, -1, shown ? 2 : 0));
    }
    /** Retires an unanswered offer (its conversation ends). */
    private void dropOffer() { Offer o = offer; if (o == null) return; offer = null; if (open) offerBar(false); if (o.cancel != null) o.cancel.run(); }
    private void answerOffer(boolean accepted) {
        Offer o = offer; offer = null; offerBar(false);
        if (closeMenu != null) closeMenu.run();
        Runnable next = accepted ? o.accept : o.decline;
        if (next != null) next.run();
    }
    public Native950Quests(Player player,Channel channel){this(player,channel,null);}
    public Native950Quests(Player player,Channel channel,Runnable openOverview){this.player=Objects.requireNonNull(player);this.channel=Objects.requireNonNull(channel);this.openOverview=openOverview;}
    public static volatile int pendingDefinition=-1;
    private boolean reported;
    public static void verifyCacheBindings(){Native950QuestCatalog.verify();}
    public boolean isOpen(){return open;}
    public int selectedQuest(){return selected;}
    public int activeQuest(){return active;}
    public boolean showingJournal(){return journal;}
    /** Slot31 is also a permanent Classic tab. Its shell alone does not load the quest list. */
    public void bootstrapHud(){
        if(com.rs.cache.Cache.STORE==null&&!NativeCacheVerification.isEnforced())return;
        verifyCacheBindings();
        int parent=player.getInterfaceManager().getInterfaceParentId(LIST);
        if(parent!=-1&&parent!=hash(1477,377))return;
        if(parent==-1){channel.write(Native950Packets.openSub(1477,377,LIST,true));player.getInterfaceManager().registerNativeOpen(LIST,1477,377);}
        publishList();channel.write(Native950Packets.runClientScript(8411,31,0));
    }
    public void restored(int face){if(face==LIST&&hudMounted())publishList();}
    private boolean hudMounted(){return player.getInterfaceManager().getInterfaceParentId(LIST)==hash(1477,377);}
    private void publishList(){
        if(!initialized){
            bit(315,0);bit(316,1);bit(317,0);bit(318,0);bit(43789,0);bit(43788,0);initialized=true;
        }
        // 952: 1783:22 (layout param 3517) is a title strip drawn over the filter and sort bar.
        if(com.rs.network.protocol.modern950.Root952.active())channel.write(Native950Packets.hideInterface(LIST,22,true));
        syncKnownProgress();
        channel.write(Native950Packets.interfaceEvents(LIST,18,0,450,14));
        for(int component:new int[]{10,11,12,13,32})channel.write(Native950Packets.interfaceEvents(LIST,component,-1,-1,2));
        channel.write(Native950Packets.runClientScript(2169,hash(LIST,6)));
    }
    public void opened(int menu,int page){
        if(menu==0&&page==1){summaryOpen=true;renderHeroSummary();return;}
        if(menu!=3||page!=2)return;verifyCacheBindings();open=true;sorting=false;
        publishList();
        for(int component:new int[]{10,13,16,19,404,416,419,422,425,370,382})channel.write(Native950Packets.interfaceEvents(DETAIL,component,-1,-1,2));
        // Accept Quest is an NPC-driven workflow, never a blanket unlock from browsing a list.
        channel.write(Native950Packets.interfaceEvents(DETAIL,410,-1,-1,0));
        // 952: the Adventure Guide's "Open Quest Overview" names the quest to show (quest definition id).
        if(pendingDefinition>=0){Native950QuestCatalog.Quest want=Native950QuestCatalog.byDefinition(pendingDefinition);pendingDefinition=-1;if(want!=null){selected=want.key;journal=false;}}
        if(selected<0){
            hide(1,true);hide(329,true);hide(326,false);
            text(327,"Quests");text(328,"Select a quest to view its requirements, story and rewards.<br>Some quests are not available yet.");
        }else select(selected,false,journal);
    }
    private void renderHeroSummary(){
        verifyCacheBindings();syncKnownProgress();int[] counts=summaryCounts();int total=counts[0]+counts[1]+counts[2];
        //8277's eligibility is18798 -> quest param7838. Retail/default quest vars are not progress.
        //Use the same eligible catalogue but only the server's actual same-named quest state.
        channel.write(Native950Packets.interfaceText(1446,28,counts[2]+" / "+total));
        channel.write(Native950Packets.interfaceText(1446,33,counts[1]+" / "+total));
        channel.write(Native950Packets.interfaceText(1446,38,counts[0]+" / "+total));
        channel.write(Native950Packets.runClientScript(11145,counts[2]*16384/total,0,2,1,hash(1446,49)));
        channel.write(Native950Packets.runClientScript(11145,(counts[2]+counts[1])*16384/total,0,2,1,hash(1446,45)));
        channel.write(Native950Packets.interfaceText(1446,22,moneyPouchSummary()));
        channel.write(Native950Packets.interfaceEvents(1446,65,-1,-1,2));
        channel.write(Native950Packets.interfaceEvents(1446,86,-1,-1,2));
    }
    int[] summaryCounts(){
        int[] counts=new int[3];for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if(q.number(7838,0)==0)counts[state(q)]++;return counts;
    }
    /** COINS64: exactly what client script 8276 writes into 1446:22 from container 623 (17372(pouch, 9, colourised)). */
    String moneyPouchSummary(){return Native950Coins.stackText(Native950MoneyPouch.total(player),9,true);}
    /**
     * Re-publish the money-pouch readout after the total changes. 1446:22 is the only money-pouch
     * display bound in this port, so every pouch mutation drives THIS field rather than a second
     * mechanism; when the summary is not mounted the value is written by renderHeroSummary on open.
     */
    public void refreshMoneyPouch(){if(summaryOpen)channel.write(Native950Packets.interfaceText(1446,22,moneyPouchSummary()));}
    /** Whether the Hero Summary (and therefore the pouch readout) is currently mounted. */
    public boolean isSummaryOpen(){return summaryOpen;}
    public void closed(int menu,int page){
        if(menu==0&&page==1){summaryOpen=false;return;}
        if(menu!=3||page!=2||!open)return;dropOffer();open=false; // DIALOGUE-UI: closing the window answers nothing
        if(sorting){channel.write(Native950Packets.runClientScript(10444));channel.write(Native950Packets.interfaceEvents(1477,897,0,SORT_ROWS-1,0));}
        sorting=false;
    }
    public boolean handle(InterfaceAction a){
        // The HUD stays mounted while other services open the shared dropdown. Only
        // the immediately armed quest popup may consume the next897 row selection.
        if(sorting&&!(a.interfaceId()==1477&&a.componentId()==897))sorting=false;
        if(summaryOpen&&a.interfaceId()==1446&&(a.componentId()==65||a.componentId()==86)){
            if(a.option()==1&&a.itemId()==-1&&a.slot()==-1)player.sendMessage(a.componentId()==65?"Changing your name is not available yet.":"Editing your examine profile is not available yet.");
            return true;
        }
        if(!open&&!hudMounted())return false;
        if(a.interfaceId()==1477&&a.componentId()==897){
            if(!sorting)return false;
            sorting=false;channel.write(Native950Packets.runClientScript(10444));channel.write(Native950Packets.interfaceEvents(1477,897,0,SORT_ROWS-1,0));
            if(a.option()==1&&a.itemId()==-1&&a.slot()>=0&&a.slot()<SORT_ROWS){
                int old=player.getVarsManager().getBitValue(315);bit(317,old==a.slot()?1-player.getVarsManager().getBitValue(317):0);bit(315,a.slot());refreshList();
                channel.write(Native950Packets.runClientScript(12685,hash(LIST,31),hash(LIST,32)));
            }return true;
        }
        if(a.interfaceId()==LIST){
            if(a.itemId()!=-1)return true;
            if(a.componentId()==18){
                Native950QuestCatalog.Quest q=Native950QuestCatalog.get(a.slot());if(q==null||a.option()<1||a.option()>3)return true;
                // The compact list has no detail face. Open the owned management page first,
                // then select only if navigation accepted the request (not while locked/dead).
                if(!open){if(openOverview==null)return true;openOverview.run();if(!open)return true;}
                if(a.option()==3){select(q.key,true,false);player.sendMessage("Quest map hints are not available yet. The overview shows the start point.");}
                else select(q.key,true,a.option()==(state(q)==0?2:1));return true;
            }
            if(a.option()!=1||a.slot()!=-1)return true;
            switch(a.componentId()){
            case 10:toggle(316);break;case 11:toggle(318);break;case 12:toggle(43789);break;case 13:toggle(43788);break;
            case 32:sorting=true;channel.write(Native950Packets.interfaceEvents(1477,897,0,SORT_ROWS-1,2));break;
            default:break;
            }return true;
        }
        if(a.interfaceId()!=DETAIL||!open)return false;
        if(offer!=null&&(a.componentId()==410||a.componentId()==407)){if(a.itemId()==-1&&a.slot()==-1&&a.option()==1)answerOffer(a.componentId()==410);return true;} // DIALOGUE-UI
        if(a.itemId()!=-1||a.slot()!=-1||a.option()!=1||selected<0)return true;
        switch(a.componentId()){
        case 10:case 416:travelHistory(1);break;case 13:case 419:travelHistory(-1);break;
        case 16:select(selected,false,false);break;case 425:select(selected,false,true);break;
        case 19:case 422:bookmark();break;
        case 370:case 382:break; //Native4249 binds4250, which reveals the cached text locally.
        case 404:player.sendMessage("Quest map hints are not available yet. The overview shows where this quest begins.");break;
        default:break;
        }return true;
    }
    private void toggle(int id){bit(id,1-player.getVarsManager().getBitValue(id));refreshList();}
    private void refreshList(){channel.write(Native950Packets.runClientScript(2169,hash(LIST,6)));channel.write(Native950Packets.runClientScript(17183));}
    /**
     * Re-colours the HUD / Adventures quest list after a stage change. Vars are already on the wire from
     * {@link Native950QuestBase#publish}; scripts 2169/17183 re-paint red->orange->green without reopening.
     */
    public static void progressChanged(Player player){
        Native950Quests q=of(player);if(q==null)return;q.onProgressChanged();
    }
    private void onProgressChanged(){
        if(!open&&!hudMounted()&&!summaryOpen)return;
        if(open||hudMounted())refreshList();
        if(open&&selected>=0){
            Native950QuestCatalog.Quest q=Native950QuestCatalog.get(selected);
            if(q!=null){if(journal)journal(q);else overview();}
        }
        if(summaryOpen)renderHeroSummary();
    }
    private void select(int key,boolean remember,boolean asJournal){
        Native950QuestCatalog.Quest q=Native950QuestCatalog.get(key);if(q==null)return;
        selected=key;journal=asJournal;
        if(remember&&(historyIndex<0||history.get(historyIndex)!=key)){
            while(history.size()>historyIndex+1)history.remove(history.size()-1);history.add(key);if(history.size()>64)history.remove(0);historyIndex=history.size()-1;
        }
        var(3936,key);channel.write(Native950Packets.varc(699,q.id));
        if(offer!=null&&offer.key!=key)dropOffer(); // DIALOGUE-UI: browsing to another quest withdraws the offer
        hide(326,true);hide(1,!journal);hide(329,journal);hide(400,true);hide(411,false);
        if(journal)journal(q);else overview();
        channel.write(Native950Packets.runClientScript(6785));
    }
    private void overview(){
        Native950QuestCatalog.Quest q=Native950QuestCatalog.get(selected);
        channel.write(Native950Packets.varcString(2554,requirements(q)));
        channel.write(Native950Packets.runClientScript(4011));
        // The native status remains truthful without implying the cached story is playable locally.
        text(426,Native950QuestRegistry.implemented(q.key)?statusText(q):statusText(q)+" - not available yet");
        hide(400,true);hide(411,false);
        if(offer!=null&&offer.key==q.key)offerBar(true); // DIALOGUE-UI: the accept screen
    }
    private void journal(Native950QuestCatalog.Quest q){
        text(21,q.name);
        List<String> lines=new ArrayList<>();
        lines.add("<col=ffcc66>"+statusText(q)+"</col>");
        if(Native950QuestRegistry.implemented(q.key)){
            // An implemented quest reports the character's actual progress, not a placeholder.
            lines.add("");for(String entry:Native950QuestRegistry.journal(player,q.key))lines.add(entry); // QUESTS100: isolated per quest
        }else{
            lines.add("This quest is not available yet.");
            lines.add("You can browse its requirements and rewards in Quest Overview.");
        }
        lines.add("");
        String start=q.text(7814);if(!start.isEmpty()){lines.add("<col=ffcc66>Start point</col>");for(String line:wrap(start,68))lines.add(line);}
        lines.add("");
        for(int i=0;i<300;i++)text(25+i,i<lines.size()?lines.get(i):"");
        channel.write(Native950Packets.runClientScript(11145,475,Math.max(340,lines.size()*20+20),0,0,hash(DETAIL,24)));
        channel.write(Native950Packets.runClientScript(7791,hash(DETAIL,325),hash(DETAIL,24)));
    }
    /**
     * Renders the requirement lines from {@link Native950QuestRequirements}, which is also what
     * the start path refuses on. This used to re-derive the three checks inline, so the text and
     * the (then absent) gate could disagree; now there is one evaluation and the colour is just
     * its answer.
     */
    private String requirements(Native950QuestCatalog.Quest q){
        List<String> lines=new ArrayList<>();
        for(Native950QuestRequirements.Requirement requirement:Native950QuestRequirements.evaluate(player,q))
            lines.add(coloured(requirement.text,requirement.met));
        return lines.isEmpty()?"None.":String.join("<br>",lines);
    }
    private static String coloured(String text,boolean met){return "<col="+(met?"00a000":"ff4444")+">"+text+"</col>";}
    private void bookmark(){
        if(selected<0)return;active=active==selected?-1:selected;bit(3260,active<0?0:active);channel.write(Native950Packets.runClientScript(6785));refreshList();
        player.sendMessage(active<0?"Quest bookmark cleared.":"Bookmarked "+Native950QuestCatalog.get(active).name+" for this session. This does not start the quest.");
    }
    private void travelHistory(int direction){int next=historyIndex+direction;if(next<0||next>=history.size())return;historyIndex=next;select(history.get(next),false,journal);}
    private void syncKnownProgress(){
        int points=0;for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all()){
            // Cook's Assistant (key1) is driven by this port; the other three are legacy910 state only.
            if(!Native950QuestRegistry.reportsState(q.key))continue;int status=state(q);
            if(status==2)points+=q.points;
            if(Native950QuestRegistry.implemented(q.key)) {
                Native950QuestRegistry.publishOne(player,Native950QuestRegistry.implementation(q.key)); // QUESTS100: isolated per quest
                // 952: a quest's own publish only writes the server-side variable, which the client is not sent when
                // it has not changed since the save was loaded. A finished quest is sent outright so the list shows it.
                if(status==2&&com.rs.network.protocol.modern950.Root952.active()){
                    for(int[] var:q.varps)channel.write(Native950Packets.varp(var[0],var[2]));
                    for(int[] var:q.varbits)channel.write(Native950Packets.varbitLarge(var[0],var[2]));
                    if(!reported){System.out.println("[Valthyron952] quest list: "+q.name+" is complete for "+player.getDisplayName());}
                }
                continue;
            }
            // Only a same-named canonical legacy quest supplies coarse started/finished state.
            // Internal910 stage numbers are never treated as950 varbit values.
            for(int[] var:q.varps)var(var[0],status==0?0:var[status]);
            for(int[] var:q.varbits)bit(var[0],status==0?0:var[status]);
        }
        reported=true;
        var(1297,points);var(423,Native950QuestCatalog.maximumPoints());
    }
    /**
     * An implemented quest's state is this server's own, held per character and saved; anything
     * else falls back to the coarse 910 state where a canonical legacy quest exists. Both answers
     * now come from {@link Native950QuestRegistry} instead of a switch that grew a branch per
     * quest.
     */
    int state(Native950QuestCatalog.Quest q){
        return Native950QuestRegistry.status(player,q.key);
    }
    private String statusText(Native950QuestCatalog.Quest q){int s=state(q);return s==2?"Completed":s==1?"Started":"Not started";}
    private static List<String> wrap(String text,int width){List<String> out=new ArrayList<>();StringBuilder line=new StringBuilder();for(String word:text.replace("<br>"," ").split(" ")){if(line.length()+word.length()>width){out.add(line.toString());line.setLength(0);}if(line.length()>0)line.append(' ');line.append(word);}if(line.length()>0)out.add(line.toString());return out;}
    private void bit(int id,int value){player.getVarsManager().setVarBit(id,value);channel.write(Native950Packets.varbitLarge(id,value));}
    private void var(int id,int value){player.getVarsManager().setVar(id,value);channel.write(Native950Packets.varp(id,value));}
    private void hide(int component,boolean hide){channel.write(Native950Packets.hideInterface(DETAIL,component,hide));}
    private void text(int component,String value){channel.write(Native950Packets.interfaceText(DETAIL,component,value));}
    private static int hash(int face,int component){return (face<<16)|component;}
}
