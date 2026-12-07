package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/** Enhanced Excalibur37166072: five4% pulses at7tick intervals, no adrenaline or channel interruption.
 * Elite Seers' achievement entitlement has no saved native owner yet; item possession cannot grant it.
 */
public final class Native950EnhancedExcalibur {
    private static final Object KEY=new Object();
    private static final Object EVENTS=new Object();
    private static Object verified;
    private Native950EnhancedExcalibur(){}
    private static final class State {final Channel owner;long ready,next;int pulses;double carry;State(Player p){owner=p.getRealChannel();}}
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void close(Player p){p.getTemporaryAttributtes().remove(KEY);}
    static void reset(Player p,boolean cooldowns){State s=state(p);if(s!=null){s.next=0;s.pulses=0;s.carry=0;if(cooldowns)s.ready=0;}}
    static int remaining(Player p){State s=state(p);return live(p,s)?(int)Math.max(0,s.ready-Native950Abilities.clock(p)):0;}
    static boolean healing(Player p){State s=state(p);return live(p,s)&&s.pulses>0;}
    /** Rejuvenate starts the full item cooldown even when Brief Respite shortens its own timer. */
    static void sharedCooldown(Player p){State s=state(p);if(live(p,s))s.ready=Native950Abilities.clock(p)+500;}
    private static boolean supported(int id){return id==14632||id==36619;}
    public static boolean menuItem(int id){return supported(id)||id==36620;}
    /** CS8471 skips default Remove for2091=1; CS3290 supplies operations2/3 instead. */
    public static String wornOption(Player p,int id,int operation){
        if(!menuItem(id))return null;
        if(operation!=2&&operation!=3)return "";
        boolean removeFirst=p.getVarsManager().getBitValue(54934)==1;
        return operation==(removeFirst?2:3)?"Remove":"Activate";
    }
    /** The authored Remove action also permits ordinary equipment swaps to displace this item. */
    public static boolean removable(ItemDefinitions d){
        if(d==null||!menuItem(d.getId())||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        verify();return d.loaded&&d.certTemplateId==-1&&d.getEquipSlot()==Equipment.SLOT_SHIELD&&d.getCSOpcode(2091)==1;
    }
    private static boolean activation(Player p,int id,int ui){
        if(!supported(id))return false;
        int option=Native950InventoryMenu.ordinaryCacheOption(ui);
        if(p.getVarsManager().getBitValue(54934)==1){if(option==1)option=2;else if(option==2)option=1;}
        String[] options=Native950CacheItems.definition(id).inventoryOptions;
        return option>0&&option<=options.length&&"Activate".equals(options[option-1]);
    }
    public static boolean inventory(Player p,InterfaceAction action){
        if(action==null||!activation(p,action.itemId(),action.option()))return false;
        activate(p,action,false);return true;
    }
    public static boolean worn(Player p,InterfaceAction action,String option){
        if(action==null||!supported(action.itemId())||!"Activate".equals(option))return false;
        activate(p,action,true);return true;
    }
    /** The native worn grid defaults to Remove/Examine only; arm exactly the proven Activate caption. */
    public static Native950Packets.Packet[] wornEvents(Player p,boolean force){
        if(p==null||p.getEquipment()==null)return new Native950Packets.Packet[0];
        int mask=1026;Item item=p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        if(item!=null&&menuItem(item.getId())){verify();mask=1024;
            for(int operation=2;operation<=3;operation++)if("Remove".equals(wornOption(p,item.getId(),operation))||supported(item.getId()))mask|=1<<operation;}
        Object prior=p.getTemporaryAttributtes().get(EVENTS);if(!force&&prior instanceof Integer&&(Integer)prior==mask)return new Native950Packets.Packet[0];
        p.getTemporaryAttributtes().put(EVENTS,mask);
        return new Native950Packets.Packet[]{Native950Packets.interfaceEvents(1462,31,Equipment.SLOT_SHIELD,Equipment.SLOT_SHIELD,mask)};
    }
    private static Item item(Player p,InterfaceAction a,boolean worn){
        if(a.slot()<0||a.slot()>=(worn?p.getEquipment().getItems().getSize():p.getInventory().getItems().getSize()))return null;
        return worn?p.getEquipment().getItems().get(a.slot()):p.getInventory().getItem(a.slot());
    }
    private static String refusal(Player p,State s,Item item,int id,boolean worn,int slot){
        if(!live(p,s)||p.isLocked()||p.closeInterfaceLocked||p.isStunned()||p.isNative950ForceMovementActive()||p.getNextWorldTile()!=null)return "You cannot activate Enhanced Excalibur right now.";
        if(item==null||item.getId()!=id||item.getAmount()!=1||worn&&slot!=Equipment.SLOT_SHIELD)return "That Enhanced Excalibur has changed.";
        if(id==36619&&!Native950ChargePack.powered(p,item))return "Your augmented Enhanced Excalibur needs divine charges.";
        if(remaining(p)>0)return "Enhanced Excalibur is still recharging.";
        return null;
    }
    private static void activate(Player p,InterfaceAction action,boolean worn){
        State s=state(p);Item original=item(p,action,worn);String reason=refusal(p,s,original,action.itemId(),worn,action.slot());
        if(reason!=null){p.sendMessage(reason);return;}verify();
        int packet=Native950ActionRouter.packetIdFor(action.option());
        if(packet<0||!p.getControlerManager().processButtonClick(action.interfaceId(),action.componentId(),action.slot(),action.itemId(),packet))return;
        if(state(p)!=s||item(p,action,worn)!=original||refusal(p,s,original,action.itemId(),worn,action.slot())!=null)return;
        long now=Native950Abilities.clock(p);s.ready=now+500;s.next=now+7;s.pulses=5;s.carry=0;
        int defence=(int)Math.floor(p.getSkills().getLevelForXp(Skills.DEFENCE)*1.15);
        if(p.getSkills().getLevel(Skills.DEFENCE)<defence)p.getSkills().set(Skills.DEFENCE,defence);
        Native950DefensiveAbilities.excaliburCooldown(p);
    }
    static void tick(Player p){
        State s=state(p);if(s==null)return;if(!live(p,s)){reset(p,false);return;}
        if(s.pulses<=0||Native950Abilities.clock(p)<s.next)return;
        double total=s.carry+p.getMaxHitpoints()*.04;int heal=(int)Math.floor(total+1e-9);s.carry=total-heal;
        // Full HP, gear changes and teleporting do not cancel later pulses of this item effect.
        Native950DefensiveAbilities.heal(p,heal);s.pulses--;s.next+=7;
    }
    static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Enhanced Excalibur needs paired950 cache");
        if(verified==Cache.STORE)return;Native950AbilityBook.pins("/native950/enhanced-excalibur-950.properties");
        for(int id:new int[]{14632,36619}){
            ItemDefinitions d=Native950CacheItems.definition(id);boolean activate=false;
            if(d.inventoryOptions!=null)for(String label:d.inventoryOptions)activate|="Activate".equals(label);
            if(!d.loaded||d.certTemplateId!=-1||d.getEquipSlot()!=Equipment.SLOT_SHIELD||!activate)throw new IllegalStateException("Changed Enhanced Excalibur activation "+id);
        }
        verified=Cache.STORE;
    }
}
