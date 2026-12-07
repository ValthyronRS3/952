package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;
import java.util.concurrent.ThreadLocalRandom;

/** Sentinel helm configuration and its 25% automatic burning option (RS3 Wiki, sentinel outfits). */
public final class Native950WoodcuttingOutfit {
    public static final int TAG=185;
    public static final int KEEP=0, SENTINEL=1, ADZE=2;
    private Native950WoodcuttingOutfit() { }

    static boolean validSaved(byte[] data) {
        return data!=null && data.length==2 && data[0]==1 && (data[1]==0 || data[1]==1);
    }
    public static boolean burnSelected(Player p) {
        if(p==null || !p.isNative950())return false;
        byte[] data=Native950FeatureState.stored(p).get(TAG);
        return validSaved(data) && data[1]==1;
    }
    static void select(Player p,boolean burn) {
        Native950FeatureState.put(p,TAG,new byte[]{1,(byte)(burn?1:0)});
    }
    /** Only actual burnable wood: bloodwood, bamboo, golden bamboo and bark are excluded. */
    static Log burnable(int id) {
        switch(id) {
            case 1511: case 2862: case 1521: case 1519: case 6333: case 10810: case 1517:
            case 40285: case 6332: case 12581: case 1515: case 1513: case 13567: case 29556:
            case 58250: return Log.forId(id);
            default: return null;
        }
    }
    /** Disjoint outcomes on the same roll give exactly 25% + 1/3, rather than overlapping chances. */
    public static int burnSource(Player p,int logId,int hatchetId) {
        return burnSource(p,logId,hatchetId,ThreadLocalRandom.current().nextInt(12));
    }
    static int burnSource(Player p,int logId,int hatchetId,int roll) {
        if(p==null || !p.isNative950() || roll<0 || roll>=12)return KEEP;
        Log log=burnable(logId);
        if(log==null)return KEEP;
        boolean sentinel=burnSelected(p) && Native950WoodcuttingBoosts.sentinelSet(p)>0
                && p.getSkills().getLevel(Skills.FIREMAKING)>=log.getLevel();
        boolean adze=hatchetId==13661 && p.getSkills().getLevelForXp(Skills.FIREMAKING)>=92;
        if(sentinel && roll<3)return SENTINEL;
        if(adze && roll<(sentinel?7:4))return ADZE;
        return KEEP;
    }
    public static boolean handlesWorn(int id,String option) {
        return "Configure".equalsIgnoreCase(option) && head(id);
    }
    private static boolean head(int id) {
        return (id==39730 || id==39735 || id==39740 || id==39745) && Native950WoodcuttingBoosts.named(id);
    }
    private static Item selected(Player p,int slot) {
        return p!=null && slot>=0 && slot<p.getEquipment().getItems().getSize()?p.getEquipment().getItem(slot):null;
    }
    public static void open(Player p,int slot,int id) {
        Item item=selected(p,slot);
        if(p==null || !p.isNative950() || !head(id) || item==null || item.getId()!=id)return;
        p.getDialogueManager().startDialogue(new ConfigureDialogue(slot,item));
    }
    private static final class ConfigureDialogue extends Dialogue {
        final int slot; final Item item;
        Channel owner; Object controller;
        ConfigureDialogue(int slot,Item item){this.slot=slot;this.item=item;}
        @Override public void start(){
            owner=player.getRealChannel();controller=player.getControlerManager().getControler();
            if(!alive()){closeOwned();return;}
            sendOptionsDialogue("Sentinel outfit - logs", "Automatically burn logs", "Keep logs");
        }
        private boolean alive(){
            return player.getDialogueManager().getDialogue()==this && player.isActive() && !player.hasFinished()
                    && !player.isDead() && !player.isLocked() && owner==player.getRealChannel()
                    && controller==player.getControlerManager().getControler() && selected(player,slot)==item;
        }
        private void closeOwned(){if(player.getDialogueManager().getDialogue()==this)end();}
        @Override public void run(int interfaceId,int componentId){
            if(!alive()){closeOwned();return;}
            if(interfaceId!=1188 || (componentId!=OPTION_1 && componentId!=OPTION_2))return;
            boolean burn=componentId==OPTION_1;select(player,burn);
            player.sendMessage(burn?"Your sentinel outfit will sometimes burn cut logs while a full matching outfit is worn."
                    :"Your sentinel outfit will keep cut logs.");
            closeOwned();
        }
        @Override public void finish(){ }
    }
}
