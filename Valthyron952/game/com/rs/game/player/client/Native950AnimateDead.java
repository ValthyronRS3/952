package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** Animate Dead37025549 and live calculator module36624260; PvM end-of-calculation reduction. */
public final class Native950AnimateDead {
    public static final int SPELL=44946, BUFF=44040;
    private static final String KEY="native950.animateDead";
    private static final int[] SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,
            Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_SHIELD,Equipment.SLOT_CAPE};
    private static final class State { long until; boolean warned; }
    private Native950AnimateDead() { }
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    public static boolean active(Player p){State s=state(p);return p!=null&&p.isNative950()&&s!=null&&s.until>Native950Abilities.clock(p)&&!p.isDead();}
    static long remaining(Player p){State s=state(p);return s==null?0:Math.max(0,s.until-Native950Abilities.clock(p));}
    /** CS8426/6995 select operation2 only when spell param8929 is set (paired44946=1). */
    static void arm(Player p,int face,int grid){
        if(p==null||p.getRealChannel()==null||grid!=1)return;
        if(face!=1461&&face!=1884&&face!=1885&&face!=1886&&face!=1887&&face!=1459)return;
        verify();int row=Native950MagicBooks.slot(SPELL);
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.interfaceEvents(face,grid,row,row,6));
    }

    /** No GCD, animation cancellation or channel cancellation: this is explicitly an off-GCD spell. */
    static boolean cast(Player p,Native950Magic.Spell spell,int option){
        if(p==null||!p.isNative950()||spell==null||spell.struct!=SPELL||(option!=1&&option!=2)
                ||!Native950Abilities.attached(p)||!p.isActive()||p.hasFinished()||p.isDead()||p.isLocked()||p.closeInterfaceLocked||p.getNextWorldTile()!=null)return false;
        if(!Native950MagicBooks.canCast(p,spell)){p.sendMessage(Native950MagicBooks.wrongBook(spell));return false;}
        if(p.getSkills().getLevel(Skills.MAGIC)<84){p.sendMessage("You need a Magic level of 84 to cast Animate Dead.");return false;}
        String quest=Native950HousingPortals.questRefusal(p,"City of Senntisten");
        if(quest!=null){p.sendMessage(quest);return false;}
        if(Native950NecromancyAbilityExpansion.darknessActive(p)){p.sendMessage("You already have another aspect active.");return false;}
        if(remaining(p)>=6000){p.sendMessage("Animate Dead is already at its maximum duration.");return false;}
        verify();int count=option==2?5:1;
        Item[] bill=Native950Magic.cost(p,spell,count);
        if(bill==null){p.sendMessage("You do not have the runes to cast Animate Dead.");return false;}
        if(bill.length>0&&!Native950Skilling.exchange(p,bill,new Item[0]))return false;
        Native950Ingenuity.consume(p);
        State s=state(p);if(s==null){s=new State();p.getTemporaryAttributtes().put(KEY,s);}
        long now=Native950Abilities.clock(p);s.until=option==2?now+6000:Math.min(now+6000,Math.max(now,s.until)+1200);s.warned=false;
        // Five casts pay five casts' XP. The live patch explicitly specifies the fivefold rune cost.
        p.getSkills().addXp(Skills.MAGIC,spell.castExperience()*count);
        publish(p,s);return true;
    }

    /** Calculator uses floor(current Defence/4) PER piece, then floors the combined armour sum. */
    static int reduction(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return 0;
        double total=0;int defence=Math.max(0,p.getSkills().getLevel(Skills.DEFENCE))/4;
        for(int slot:SLOTS){ItemDefinitions d=piece(p,slot);if(d!=null)total+=d.getCSOpcode(2870,0)*.01+defence;}
        return (int)Math.floor(total+1e-9);
    }
    private static ItemDefinitions piece(Player p,int slot){
        Item item=p.getEquipment().getItems().get(slot);
        if(item==null||item.getAmount()!=1||item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0)return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d==null||!d.loaded||d.certTemplateId!=-1||d.getEquipSlot()!=slot||d.getCSOpcode(3793,0)==1
                ||d.getCSOpcode(2823,0)!=1||d.getCSOpcode(2824,0)==1||d.getCSOpcode(2870,0)<=0)return null;
        if(d.getCSOpcode(5524,0)>0||item.getInventionData()!=null){if(!Native950ChargePack.powered(p,item))return null;}
        if(slot==Equipment.SLOT_CAPE)return item.getId()==19311||item.getId()==19372?d:null;
        // Rebounders are explicitly eligible despite being off-hand weapons; their stored armour is already halved.
        if(slot==Equipment.SLOT_SHIELD)return d.isShield()||d.getCSOpcode(2827,0)==1?d:null;
        return d.getCSOpcode(641,0)>0||d.getCSOpcode(643,0)>0||d.getCSOpcode(965,0)>0?null:d;
    }
    /** Caller owns source/type admission: only NPC core damage reaches this API, after Hellhound. */
    public static double incoming(Player p,double lifePoints,int style){
        if(style<0||style>3||!(lifePoints>0)||!Double.isFinite(lifePoints)||!active(p))return lifePoints;
        return reduced(lifePoints,reduction(p));
    }
    static double reduced(double lifePoints,int reduction){
        if(!(lifePoints>0)||reduction<=0)return lifePoints;
        return Math.max(lifePoints-reduction,Math.floor(lifePoints*.4));
    }
    static void tick(Player p){
        State s=state(p);if(s==null)return;
        if(p.isDead()||p.hasFinished()){reset(p);return;}
        long left=s.until-Native950Abilities.clock(p);
        if(left<=0){reset(p);p.sendMessage("Your control of the dead fades, the spirits return to rest.");return;}
        if(left<=50&&!s.warned){s.warned=true;p.sendMessage("Your control of the dead is wavering.");}
        publish(p,s);
    }
    private static void publish(Player p,State s){Native950BuffBar.until(p,BUFF,s.until);Native950BuffBar.animateDeadReduction(p,reduction(p));}
    static void reset(Player p){if(p!=null&&p.getTemporaryAttributtes().remove(KEY)!=null){Native950BuffBar.clear(p,BUFF);Native950BuffBar.animateDeadReduction(p,0);}}
    static void verify(){Native950QuestPinFile.verify("/native950/animate-dead-950.properties");}
}
