package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;
import java.util.Locale;

/** Collector's insignia: one shared, persistent per-item pool of 200 half-percent activations. */
public final class Native950CollectorsInsignia {
    public static final int ITEM=31924, RECHARGE=31926, FULL=200;
    private Native950CollectorsInsignia(){ }
    static boolean named(int id){
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        return d!=null && (id==ITEM?"Collector's insignia".equals(d.name):id==RECHARGE&&"Insignia recharge".equals(d.name));
    }
    public static Item active(Player p){
        if(p==null || !p.isNative950() || p.getEquipment()==null)return null;
        Item item=p.getEquipment().getItem(Equipment.SLOT_POCKET);
        return item!=null && item.getId()==ITEM && named(ITEM)?item:null;
    }
    static boolean valid(ChargesData d){
        return d!=null && d.getOrignalId()==ITEM && d.getWornId()==ITEM && d.getBrokenId()==-1
                && d.getMaxCharges()==FULL && d.getChargesLeft()>=0 && d.getChargesLeft()<=FULL;
    }
    static int remaining(Player p,Item item){
        if(item==null || item.getId()!=ITEM || !named(ITEM))return 0;
        ChargesData data=item.getChargesData();
        if(data!=null)return valid(data)?data.getChargesLeft():0;
        // Previous native Agility stored one activation count per player. Bind it only to the worn item.
        int old=p!=null && active(p)==item?Native950AgilityProgress.laps(p,Native950AgilitySkills11P2.INSIGNIA_SLOT):0;
        return Math.max(0,FULL-Math.max(0,old));
    }
    public static boolean charged(Player p){Item item=active(p);return item!=null&&remaining(p,item)>0;}
    static void setRemaining(Player p,Item item,int left){
        item.setChargesData(new ChargesData(ITEM,ITEM,-1,FULL,Math.max(0,Math.min(FULL,left))));
        item.generateUUID();
        if(active(p)==item)Native950AgilityProgress.set(p,Native950AgilitySkills11P2.INSIGNIA_SLOT,0);
    }
    /** Call only after the charged effect has successfully supplied its reward. Luck never spends charges. */
    public static void spend(Player p){
        Item item=active(p);if(item==null || item.getChargesData()!=null&&!valid(item.getChargesData()))return;
        int left=remaining(p,item);setRemaining(p,item,left>0?left-1:0);
        p.getEquipment().refresh(Equipment.SLOT_POCKET);
    }
    static double lapBonus(Player p,double bonus){
        if(bonus<=0 || active(p)==null)return bonus;
        boolean charged=charged(p);if(charged)spend(p);
        return Math.round(bonus*(charged?1.10:1.05)*10)/10.0;
    }
    public static int geodePercent(Player p){return active(p)==null?0:charged(p)?2:1;}
    public static int sandstonePercent(Player p){return active(p)==null?0:charged(p)?10:5;}
    public static int luckTier(Player p){return active(p)==null?0:charged(p)?3:2;}
    public static boolean handles(int id,String option){
        return option!=null && named(id) && (id==ITEM&&"Check charges".equalsIgnoreCase(option)
                || id==RECHARGE&&"Recharge".equalsIgnoreCase(option));
    }
    private static Item selected(Player p,int slot,boolean worn){
        if(p==null||slot<0)return null;
        return worn?slot<p.getEquipment().getItems().getSize()?p.getEquipment().getItem(slot):null
                :slot<28?p.getInventory().getItem(slot):null;
    }
    public static void item(Player p,int slot,int id,String option,boolean worn){
        Item item=selected(p,slot,worn);
        if(p==null||!p.isNative950()||!handles(id,option)||item==null||item.getId()!=id)return;
        if(id==ITEM){p.sendMessage("Your insignia has "+percent(remaining(p,item))+"% charge remaining.");return;}
        Item target=active(p);
        if(target==null){p.sendMessage("Equip a collector's insignia in your pocket slot to recharge it.");return;}
        int left=remaining(p,target);
        if(left==FULL){p.sendMessage("That item is already fully charged.");return;}
        if(target.getChargesData()!=null&&!valid(target.getChargesData()))return;
        if(left==0){recharge(p,slot,item,target);return;}
        p.getDialogueManager().startDialogue(new RechargeDialogue(slot,item,target));
    }
    private static String percent(int left){return String.format(Locale.ROOT,"%.1f",left/2.0);}
    static boolean recharge(Player p,int slot,Item token,Item target){
        if(p==null||!p.isNative950()||p.isDead()||p.hasFinished()||p.isLocked()||selected(p,slot,false)!=token
                ||token==null||token.getId()!=RECHARGE||active(p)!=target||remaining(p,target)>=FULL
                ||target.getChargesData()!=null&&!valid(target.getChargesData()))return false;
        if(!Native950Skilling.exchangeSlot(p,slot,RECHARGE,1,new Item[0]))return false;
        setRemaining(p,target,FULL);p.getEquipment().refresh(Equipment.SLOT_POCKET);
        p.sendMessage("Your collector's insignia is fully charged.");return true;
    }
    private static final class RechargeDialogue extends Dialogue{
        final int slot;final Item token,target;Channel owner;Object controller;
        RechargeDialogue(int slot,Item token,Item target){this.slot=slot;this.token=token;this.target=target;}
        @Override public void start(){
            owner=player.getRealChannel();controller=player.getControlerManager().getControler();
            if(!alive()){closeOwned();return;}
            sendOptionsDialogue("Recharge from "+percent(remaining(player,target))+"%?", "Recharge insignia", "Keep current charge");
        }
        private boolean alive(){return player.getDialogueManager().getDialogue()==this&&player.isActive()&&!player.hasFinished()
                &&!player.isDead()&&!player.isLocked()&&owner==player.getRealChannel()
                &&controller==player.getControlerManager().getControler()&&selected(player,slot,false)==token&&active(player)==target;}
        private void closeOwned(){if(player.getDialogueManager().getDialogue()==this)end();}
        @Override public void run(int face,int component){
            if(!alive()){closeOwned();return;}
            if(face!=1188||(component!=OPTION_1&&component!=OPTION_2))return;
            if(component==OPTION_1)recharge(player,slot,token,target);closeOwned();
        }
        @Override public void finish(){ }
    }
}
