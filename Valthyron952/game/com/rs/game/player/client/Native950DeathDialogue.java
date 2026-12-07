package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.ArrayList;
import java.util.List;

/**
 * Reclamation through the existing verified chatbox, using the authored Death in the City of Um.
 *
 * <p>Round 2 adds the three things the client's own Death interface (1626) has tabs for and this tree
 * could not previously reach: the <b>Items Kept on Death preview</b> ("Death Cost Overview" /
 * "Death Preview" there), <b>overflow storage</b> ("Overflow Storage" / "Reclaim items from overflow"),
 * and <b>Death's deal</b>. Interface 1626 is identified with real cache evidence but deliberately NOT
 * bound - which varbit value selects which tab, and whether its inventory 930 carries the kept or the lost
 * rows, is still inference - so the same information is published through the chatbox and the report states
 * the interface as unbound.
 */
public final class Native950DeathDialogue extends Dialogue {
    /** Wiki "Death's deal": "purchased from Death for 25 reaper or 250 slayer points." */
    public static final int DEAL_SLAYER_POINTS = 250;
    private static final int MENU = 10, PREVIEW = 11, DEAL = 12;
    private final NPC death;
    /** r6 vitals: opened from the office Death's own "Reclaim items" (option 4) rather than "Talk to". */
    private final boolean reclaim;
    private int stage, page, index;
    private boolean overflowPage;
    private Native950DeathLedger.Row selected;
    private boolean options;
    public Native950DeathDialogue(NPC death){this(death,false);}
    public Native950DeathDialogue(NPC death,boolean reclaim){this.death=death;this.reclaim=reclaim;}
    /** The conversation this NPC option opens: "Reclaim items" goes straight to the held stacks. */
    public static Native950DeathDialogue forOption(NPC death,int option){
        return new Native950DeathDialogue(death,Native950DeathLedger.reclaimOption(death,option));
    }
    @Override public void start() {
        if(!Native950DeathLedger.near(player,death)){end();return;}
        try {
            if(!Native950DeathLedger.warned(player)) {
                stage=0;options=false;
                sendDialogue("After your new-character free-death period, I will hold every item beyond your protected items when you die."
                        +" A gravestone marks where you fell: reach it in time and your items are free, though degradable and augmented ones degrade there."
                        +" Reclaiming from me costs 0.1% of each stack's Grand Exchange value, at least 100 coins a stack, and never degrades anything.");
            } else if(reclaim) reclaimList();
            else menu();
        }catch(IllegalArgumentException invalid){
            stage=9;options=false;sendDialogue("Your reclaim record needs repair. Your items remain held and further deaths will keep your carried items.");
        }
    }
    /** The four things Death's own interface offers: reclaim, overflow, the preview, and his deal. */
    private void menu() {
        int held=0,overflow=0;
        for(Native950DeathLedger.Row row:Native950DeathLedger.rows(player)) {
            if(row.overflow())overflow++;else held++;
        }
        stage=MENU;options=true;
        sendOptionsDialogue("Death holds "+held+" stack"+(held==1?"":"s")+" and "+overflow+" in overflow storage.",
                "Reclaim items.","Reclaim from overflow storage.","What would I keep if I died?",
                "Buy Death's deal ("+DEAL_SLAYER_POINTS+" Slayer points).","Leave.");
    }
    /**
     * Wiki "Items Kept on Death": "they can reclaim their items by bringing up the Death Reclaim interface
     * by right-clicking 'Reclaim items' on Death at Death's Office". Interface 1626 is still unbound, so
     * the option opens the same verified chatbox reclaim list: held stacks first, else overflow storage.
     */
    private void reclaimList() {
        boolean held=false,overflow=false;
        for(Native950DeathLedger.Row row:Native950DeathLedger.rows(player)){if(row.overflow())overflow=true;else held=true;}
        overflowPage=!held&&overflow;page=0;list();
    }
    private List<Native950DeathLedger.Row> visible() {
        List<Native950DeathLedger.Row> out=new ArrayList<Native950DeathLedger.Row>();
        for(Native950DeathLedger.Row row:Native950DeathLedger.rows(player))
            if(row.overflow()==overflowPage)out.add(row);
        return out;
    }
    private void list() {
        List<Native950DeathLedger.Row> rows=visible();
        if(rows.isEmpty()){stage=9;options=false;
            sendDialogue(overflowPage?"My overflow storage is empty.":"I have no items waiting for you.");return;}
        if(page>=rows.size())page=0;
        int count=Math.min(3,rows.size()-page);
        String[] labels=new String[count+2];
        for(int i=0;i<count;i++) {
            Native950DeathLedger.Row row=rows.get(page+i);
            labels[i]=row.amount+" x "+ItemDefinitions.getItemDefinitions(row.id).getName()
                    +" ("+Native950DeathLedger.reclaimFee(player,row)+" coins)";
        }
        labels[count]="Next items";labels[count+1]="Leave";
        stage=2;options=true;
        sendOptionsDialogue(overflowPage?"Reclaim from overflow (ten times the fee)":"Reclaim items",labels);
    }
    /**
     * The "Items Kept on Death" answer: the keep count with every active effect, what would be protected,
     * and what Death would then charge. Computed with the same policy the death itself uses.
     */
    private void preview() {
        stage=PREVIEW;options=false;
        String safe=Native950DeathPolicy.safeDeathReason(player,com.rs.utils.Utils.currentTimeMillis());
        if(safe!=null){sendDialogue("Right now, nothing: "+safe);return;}
        Native950DeathProtection.Plan protection=Native950DeathProtection.plan(player);
        boolean protecting=player.getPrayer().getPrayerpoints()>0&&player.getPrayer().isProtectingItem();
        // r6 deathrules: a skull matters only in the dangerous Wilderness (wiki "Skull (status)").
        boolean skulled=Native950DeathRules.skulledDeath(player);
        int keep=Native950DeathLedger.keepCount(skulled,protecting,protection.extraKept);
        Native950GravestoneTiers.Tier tier=Native950GravestoneTiers.of(player);
        StringBuilder text=new StringBuilder();
        text.append("You would keep your ").append(keep).append(" most valuable stack").append(keep==1?"":"s");
        text.append(protecting?", including the one Protect Item saves":"");
        if(!protection.note().isEmpty())text.append(" (").append(protection.note()).append(")");
        text.append(". ");
        Native950DeathLedger.Preview lost=Native950DeathLedger.preview(player,keep);
        // Wiki "Items Kept on Death": never-kept items are lost at once, drop-on-death items fall to the ground.
        if(!lost.neverKept.isEmpty())text.append(lost.neverKept.size()).append(" never-kept stack").append(lost.neverKept.size()==1?"":"s").append(" would be lost. ");
        if(!lost.dropped.isEmpty())text.append(lost.dropped.size()).append(" stack").append(lost.dropped.size()==1?"":"s").append(" would drop to the ground. ");
        if(skulled&&!lost.rows.isEmpty())text.append("Skulled in the Wilderness, the other ").append(lost.rows.size()).append(" would lie where you fall; I would hold nothing.");
        else if(lost.rows.isEmpty())text.append("Nothing else you carry would be lost.");
        else {
            text.append("You would lose ").append(lost.rows.size()).append(" stack").append(lost.rows.size()==1?"":"s");
            text.append(", costing ").append(lost.totalFee).append(" coins to reclaim from me");
            text.append(tier==null||tier.reductionPercent==0?""
                    :" after your "+tier.name+"'s "+tier.reductionPercent+"% discount");
            text.append(". The dearest would be ").append(lost.rows.get(0).amount).append(" x ")
                    .append(ItemDefinitions.getItemDefinitions(lost.rows.get(0).id).getName()).append(".");
            if(tier!=null)text.append(" Your ").append(tier.name).append(" would stand for ").append(tier.duration()).append(".");
        }
        sendDialogue(text.toString());
    }
    private void deal() {
        stage=DEAL;options=false;
        Native950DeathExtras.State extras;
        try{extras=Native950DeathExtras.read(player);}
        catch(IllegalArgumentException invalid){sendDialogue("Your death effects need repair; I cannot sell you a deal.");return;}
        if(extras.dealArmed()){sendDialogue("You already have one of my deals. It will cover your next death.");return;}
        if(player.getSlayerPoints()<DEAL_SLAYER_POINTS) {
            sendDialogue("My deal costs "+DEAL_SLAYER_POINTS+" Slayer points and you have "+player.getSlayerPoints()
                    +". Reaper points are not minted in this world.");
            return;
        }
        // The whole feature checkpoint - not just this record - must be accepted before the points leave:
        // Native950FeatureState.with() is what enforces the field/byte envelope and is what could refuse.
        Native950FeatureState next;
        try{next=Native950FeatureState.stored(player).with(Native950DeathExtras.TAG,Native950DeathExtras.encode(extras.withDeal(true)));}
        catch(IllegalArgumentException full){sendDialogue("That deal could not be recorded; you have paid nothing.");return;}
        // The points are re-read at the same tick.
        if(player.getSlayerPoints()<DEAL_SLAYER_POINTS){sendDialogue("You no longer have enough Slayer points.");return;}
        player.setSlayerPoints(player.getSlayerPoints()-DEAL_SLAYER_POINTS);
        Native950FeatureState.put(player,Native950DeathExtras.TAG,next.get(Native950DeathExtras.TAG));
        sendDialogue("Done. On your next death my fee is halved, and anything that would degrade in your grave degrades half as much.");
    }
    @Override public void run(int interfaceId,int componentId) {
        if(!Native950DeathLedger.near(player,death)){end();return;}
        if(stage==9){end();return;}
        if(stage==PREVIEW||stage==DEAL){menu();return;}
        if(stage==0) {
            stage=1;options=true;
            sendOptionsDialogue("Do you understand the death and reclaim rules?","Yes, I understand.","Not yet.");return;
        }
        if(!options){end();return;}
        options=false;
        if(stage==1) {
            if(componentId!=OPTION_1){end();return;}
            Native950DeathLedger.acknowledge(player);menu();return;
        }
        if(stage==MENU) {
            // Native options answer with component 8+5k for option k (Native950Dialogues.acceptsResponse).
            int choice=choice(componentId);
            if(choice<0||choice>4){end();return;}
            if(choice==0){overflowPage=false;page=0;list();return;}
            if(choice==1){overflowPage=true;page=0;list();return;}
            if(choice==2){preview();return;}
            if(choice==3){deal();return;}
            end();
            // Leaving Death also leaves his office, when that is where this conversation happened.
            Native950DeathsOffice.leaveIfInside(player);
            return;
        }
        if(stage==2) {
            List<Native950DeathLedger.Row> rows=visible();
            int count=Math.min(3,Math.max(0,rows.size()-page));
            // Native options answer with component 8+5k for option k (Native950Dialogues.acceptsResponse);
            // the earlier subtraction admitted only the first option, so page 2 and later stacks were unreachable.
            int choice=choice(componentId);
            if(choice<0||choice>count+1){end();return;}
            if(choice==count){page+=3;list();return;}
            if(choice==count+1){end();return;}
            selected=rows.get(page+choice);
            index=Native950DeathLedger.rows(player).indexOf(selected);
            if(index<0){stage=9;sendDialogue("That reclaim item has changed.");return;}
            stage=3;options=true;
            sendOptionsDialogue("Reclaim this stack for "+Native950DeathLedger.reclaimFee(player,selected)+" coins?",
                    "Pay and reclaim.","Keep it in storage.");return;
        }
        if(stage==3) {
            if(componentId!=OPTION_1){list();return;}
            stage=9;sendDialogue(Native950DeathLedger.reclaim(player,index,selected));return;
        }
        end();
    }
    private int choice(int componentId) {
        if(componentId<OPTION_1||(componentId-OPTION_1)%5!=0)return -1;
        return (componentId-OPTION_1)/5;
    }
    @Override public void finish() { }
}
