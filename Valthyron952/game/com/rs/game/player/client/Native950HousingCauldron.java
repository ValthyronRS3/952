package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.content.Pots;
import com.rs.utils.Utils;
import java.util.*;

/** Stored doses belong to a durable furniture placement, not to a scene object or client slot. */
public final class Native950HousingCauldron {
    public static final int CAPACITY=250;
    private static final int OVERLOAD=1,RENEWAL=2,FIRE=4,SUPER_FIRE=8,POISON=16;
    private Native950HousingCauldron(){}
    public static final class Family {
        public final String effect;public final int minutes,flags,extra,skill;
        Family(String effect,int minutes,int flags,int extra,int skill){this.effect=effect;this.minutes=minutes;this.flags=flags;this.extra=extra;this.skill=skill;}
    }
    private static final Map<String,Family> FAMILIES=new LinkedHashMap<>();
    static{
        family("OVERLOAD",6,OVERLOAD);family("SUPREME_OVERLOAD",6,OVERLOAD);family("ELDER_OVERLOAD",6,OVERLOAD);
        family("HOLY_OVERLOAD",6,OVERLOAD|RENEWAL);family("SEARING_OVERLOAD",6,OVERLOAD|FIRE|SUPER_FIRE);
        family("OVERLOAD_SALVE",6,OVERLOAD|RENEWAL|FIRE|SUPER_FIRE|POISON);
        family("SUPREME_OVERLOAD_SALVE",6,OVERLOAD|RENEWAL|FIRE|SUPER_FIRE|POISON);
        family("ELDER_OVERLOAD_SALVE",6,OVERLOAD|RENEWAL|FIRE|SUPER_FIRE|POISON);
        family("PRAYER_RENEWAL",6,RENEWAL);family("SUPER_PRAYER_RENEWAL",6,RENEWAL);
        family("ANTI_FIRE",6,FIRE);family("SUPER_ANTI_FIRE",6,FIRE|SUPER_FIRE);family("EXTENDED_SUPER_ANTIFIRE",12,FIRE|SUPER_FIRE);
        extra("STAMINA",6,Native950PotionBuffs.KIND_STAMINA,-1);extra("SUMMONING_RENEWAL",6,Native950PotionBuffs.KIND_SUMMONING_RENEWAL,-1);
        extra("CHARMING",6,Native950PotionBuffs.KIND_CHARMING,-1);extra("HARVEST",6,Native950PotionBuffs.KIND_HARVEST,-1);extra("SPIRIT_ATTRACTION",15,Native950PotionBuffs.KIND_SPIRIT_ATTRACTION,-1);
        extra("EXTREME_HUNTER",6,Native950PotionBuffs.KIND_TIMED_BOOST,Skills.HUNTER);
        extra("EXTREME_DIVINATION",6,Native950PotionBuffs.KIND_TIMED_BOOST,Skills.DIVINATION);
        extra("EXTREME_INVENTION",6,Native950PotionBuffs.KIND_TIMED_BOOST,Skills.INVENTION);
        extra("EXTREME_RUNECRAFTING",6,Native950PotionBuffs.KIND_TIMED_BOOST,Skills.RUNECRAFTING);
        extra("EXTREME_COOKING",6,Native950PotionBuffs.KIND_TIMED_BOOST,Skills.COOKING);
        // All of these occur on the current Wiki compatible-potions list. Their timers are already durable.
        for(String name:new String[]{"FARMING_JUJU","FISHING_JUJU","MINING_JUJU","WOODCUTTING_JUJU","SCENTLESS_JUJU","SARADOMINS_BLESSING_JUJU","GUTHIXS_GIFT_JUJU","ZAMORAKS_FAVOUR_JUJU"})extra(name,6,Native950PotionBuffs.KIND_JUJU,Native950PotionBuffs.jujuCode(Pots.Effects.valueOf(name)));
        for(String name:new String[]{"PERFECT_WOODCUTTING_JUJU","PERFECT_FARMING_JUJU","PERFECT_MINING_JUJU","PERFECT_SMITHING_JUJU","PERFECT_AGILITY_JUJU","PERFECT_PRAYER_JUJU","PERFECT_HERBLORE_JUJU","PERFECT_FISHING_JUJU"})extra(name,60,Native950PotionBuffs.KIND_JUJU,Native950PotionBuffs.jujuCode(Pots.Effects.valueOf(name)));
    }
    private static void family(String n,int m,int f){FAMILIES.put(n,new Family(n,m,f,0,-1));}
    private static void extra(String n,int m,int extra,int detail){FAMILIES.put(n,new Family(n,m,0,extra,detail));}
    public static Collection<Family> families(){return Collections.unmodifiableCollection(FAMILIES.values());}
    public static Family family(Pots.Pot pot){return pot==null?null:FAMILIES.get(pot.getEffect().name());}
    public static int dosesFor(int minutes,int doseMinutes){if(minutes<1||doseMinutes<1)return 0;return (minutes+doseMinutes-1)/doseMinutes;}
    private static String key(int id,String field){return "cauldron_"+id+"_"+field;}
    public static int doses(Native950HousingState s,int id){return (int)s.counter(key(id,"doses"));}
    public static int potion(Native950HousingState s,int id){return (int)s.counter(key(id,"potion"));}
    public static boolean removable(Player owner,int id){return doses(Native950HousingState.get(owner),id)==0;}
    static Native950HousingState contents(Native950HousingState s,int id,int potion,int doses){if(doses<0||doses>CAPACITY||potion<0||potion>65534)throw new IllegalArgumentException("Invalid cauldron contents");return s.withCounter(key(id,"potion"),doses==0?0:potion).withCounter(key(id,"doses"),doses);}
    private static boolean owner(Player p,Player owner){if(p==owner)return true;p.sendMessage("You can't drink from another player's cauldron. It's unhygienic!");return false;}
    static boolean interact(Player p,Player owner,WorldObject o,Native950HousingCatalog.Furniture def,Native950HousingState.Furniture placed,int option){
        if(!owner(p,owner))return true;Native950HousingState s=Native950HousingState.get(owner);int amount=doses(s,placed.id);
        if(amount==0)return Native950HousingFurniture.message(p,"The cauldron is empty. Use a compatible potion on it to add doses.");
        Pots.Pot pot=Pots.getPot(potion(s,placed.id));Family f=family(pot);if(f==null)return Native950HousingFurniture.message(p,"These stored potions need a supported effect before they can be drunk.");
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        if(option==2)choices.add(new Native950ProductionMenu.Choice("Return all "+amount+" doses as noted potions",()->empty(p,owner,o,placed.id)));
        else if(option==1){choices.add(new Native950ProductionMenu.Choice("Drink one dose ("+amount+" stored)",()->drink(p,owner,o,placed.id,false)));
            int max=Native950HousingCatalog.cauldronMinutes(def.itemId);if(max>=f.minutes)choices.add(new Native950ProductionMenu.Choice("Multi-drink for "+max+" minutes ("+dosesFor(max,f.minutes)+" doses)",()->drink(p,owner,o,placed.id,true)));}
        Native950HousingFurniture.menu(p,def.name,choices);return true;
    }
    static boolean fill(Player p,Player owner,WorldObject o,Native950HousingCatalog.Furniture def,Native950HousingState.Furniture placed,int slot,int item){
        if(!owner(p,owner))return true;final int ordinary=unnoted(item);Pots.Pot input=Pots.getPot(ordinary);Family f=family(input);
        if(f==null||!Native950Potions.supports(ordinary))return Native950HousingFurniture.message(p,"That potion cannot be stored in this cauldron yet.");
        Native950HerbloreDoses.Chain canonical=canonical(input);if(canonical==null||note(canonical.at(1))<1)return Native950HousingFurniture.message(p,"This potion's noted return container is unavailable; nothing has been added.");
        final int one=canonical.at(1),per=Native950HerbloreDoses.doses(ordinary);if(per<1)return Native950HousingFurniture.message(p,"The potion dose quantity is unavailable; nothing has been added.");
        Native950HousingFurniture.menu(p,"Add "+Native950Production.name(ordinary),Collections.singletonList(new Native950ProductionMenu.Choice("Add potions (up to 250 doses)",n->{
            if(!Native950HousingFurniture.ready(p,owner,o,placed.id))return;Native950HousingState s=Native950HousingState.get(owner);int current=doses(s,placed.id),stored=potion(s,placed.id);
            if(current>0&&stored!=one){p.sendMessage("Empty the cauldron before adding a different potion.");return;}
            int count=Math.min(n,Math.min(p.getInventory().getNumberOf(item),(CAPACITY-current)/per));if(count<1){p.sendMessage("There is no room for another complete potion.");return;}
            if(Native950Housing.commit(owner,s,contents(s,placed.id,one,current+count*per),new Item[]{new Item(item,count)},Native950HousingFurniture.NONE,false))p.sendMessage("The cauldron now contains "+(current+count*per)+" doses.");
        })));return true;
    }
    static Native950HerbloreDoses.Chain canonical(Pots.Pot input){Native950HerbloreDoses.Chain best=null;for(Native950HerbloreDoses.Chain candidate:Native950HerbloreDoses.chains()){
        Pots.Pot other=Pots.getPot(candidate.at(1));if(other==null||other.getEffect()!=input.getEffect()||family(other)==null||!Native950Potions.supports(candidate.at(1)))continue;
        boolean noted=true;for(int dose:candidate.ids)noted&=note(dose)>0;if(!noted)continue;if(best==null||candidate.vial()&&!best.vial())best=candidate;
    }return best;}

    static int unnoted(int item){ItemDefinitions d=Native950CacheItems.definition(item);return d!=null&&d.certTemplateId!=-1?d.certId:item;}
    static int note(int item){ItemDefinitions d=Native950CacheItems.definition(item);if(d==null||d.certTemplateId!=-1||d.certId<1)return -1;ItemDefinitions n=Native950CacheItems.definition(d.certId);return n!=null&&n.certTemplateId!=-1&&n.certId==item?d.certId:-1;}
    private static void empty(Player p,Player owner,WorldObject o,int id){
        if(!owner(p,owner)||!Native950HousingFurniture.ready(p,owner,o,id))return;Native950HousingState s=Native950HousingState.get(owner);int amount=doses(s,id);Native950HerbloreDoses.Chain pot=Native950HerbloreDoses.chain(potion(s,id));if(amount==0||pot==null)return;
        List<Item> out=new ArrayList<>();int full=amount/pot.cap,left=amount%pot.cap;if(full>0){int note=note(pot.at(pot.cap));if(note<1)return;out.add(new Item(note,full));}if(left>0){int note=note(pot.at(left));if(note<1)return;out.add(new Item(note,1));}
        if(Native950Housing.commit(owner,s,contents(s,id,0,0),Native950HousingFurniture.NONE,out.toArray(new Item[out.size()]),false))p.sendMessage("You empty the cauldron into noted potions.");
    }
    private static void drink(Player p,Player owner,WorldObject o,int id,boolean multiple){
        if(!owner(p,owner)||!Native950HousingFurniture.ready(p,owner,o,id))return;Native950HousingState s=Native950HousingState.get(owner);Native950HousingState.Furniture placed=s.furniture(id);if(placed==null)return;
        Pots.Pot pot=Pots.getPot(potion(s,id));Family family=family(pot);if(family==null||!Native950Potions.supports(potion(s,id)))return;
        int minutes=multiple?Native950HousingCatalog.cauldronMinutes(placed.itemId):family.minutes,take=multiple?dosesFor(minutes,family.minutes):1;
        if(doses(s,id)<take){p.sendMessage("The cauldron does not contain enough doses.");return;}
        if(p.getPotDelay()>Utils.currentTimeMillis()||!pot.getEffect().canDrink(p))return;
        // The durable dose debit and the normal effect update run on this one world-thread turn, without yielding.
        if(!Native950Housing.commit(owner,s,contents(s,id,potion(s,id),doses(s,id)-take),Native950HousingFurniture.NONE,Native950HousingFurniture.NONE,false))return;
        Pots.applyStoredDose(p,pot);setDuration(p,family,minutes*60_000L);p.addPotDelay(Native950PotionEffects.DRINK_DELAY_MILLIS);
        p.setNextAnimation(new Animation(18000));p.getPackets().sendSound(4580,0,1);p.sendMessage("You drink "+take+" dose"+(take==1?"":"s")+" from the cauldron ("+minutes+" minutes).");
    }
    /** Only this potion's components are changed. An unrelated running effect is never extended. */
    static void setDuration(Player p,Family f,long millis){
        int ticks=Native950PotionTimers.ticks(millis)+1;long expiry=Utils.currentTimeMillis()+millis;
        if((f.flags&OVERLOAD)!=0)Native950PotionEffects.resumeOverload(p,Native950PotionEffects.overloadTier(p),ticks);
        if((f.flags&RENEWAL)!=0)Native950PotionEffects.resumeRenewal(p,Native950PotionEffects.renewalTotal(p),ticks);
        if((f.flags&FIRE)!=0)p.addFireImmune(millis);
        if((f.flags&SUPER_FIRE)!=0)p.addSuperAntiFire(millis);
        if((f.flags&POISON)!=0)p.setPoisonImmune(expiry);
        if(f.extra>0){List<Native950PotionTimers.Extra> next=new ArrayList<>();for(Native950PotionTimers.Extra e:Native950PotionBuffs.capture(p)){
            boolean match=e.kind==f.extra&&(f.skill<0||e.detail==f.skill);next.add(match?new Native950PotionTimers.Extra(e.kind,e.detail,expiry,e.amount):e);
        }Native950PotionBuffs.restore(p,next);}
        Native950PotionEffects.rearmWarnings(p);
    }
}
