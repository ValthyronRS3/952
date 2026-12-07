package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Champion/Reaver passives. Sources and limitations are recorded in the September30 combat audit. */
public final class Native950CombatRings {
    public static final int CHAMPION=51469, REAVER=51470, HEROISM=53373;
    private static final Object KEY=new Object();
    private Native950CombatRings(){}
    private static final class State {final Object channel;Item ring;int id=-1,amount;long equipped;State(Player p){channel=p.getRealChannel();}}
    private static State observe(Player p){
        Object old=p.getTemporaryAttributtes().get(KEY);State s=old instanceof State?(State)old:null;
        if(s==null||s.channel!=p.getRealChannel()){s=new State(p);p.getTemporaryAttributtes().put(KEY,s);}
        Item ring=p.getEquipment().getItem(Equipment.SLOT_RING);int id=ring==null?-1:ring.getId(),amount=ring==null?0:ring.getAmount();
        if(s.ring!=ring||s.id!=id||s.amount!=amount){s.ring=ring;s.id=id;s.amount=amount;s.equipped=Native950Abilities.clock(p);}return s;
    }
    public static void tick(Player p){if(p!=null&&p.isNative950())observe(p);}
    public static void reset(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    private static boolean enhanced(Player p,State s){return Native950Abilities.clock(p)-s.equipped>=15&&Native950AbilityUnlocks.has(p,"enchantment_of_heroism");}
    private static int id(State s){return s.amount==1?s.id:-1;}
    public static double hitChanceMultiplier(Player p){return p!=null&&p.isNative950()&&id(observe(p))==REAVER?.95:1;}
    public static double criticalChance(Player p,NPC target){
        if(p==null||!p.isNative950())return 0;State s=observe(p);
        if(id(s)==REAVER)return .05;
        return id(s)==CHAMPION&&Native950MeleeAbilityExpansion.uniqueMeleeBleeds(target)>0?(enhanced(p,s)?.04:.03):0;
    }
    public static double criticalDamage(Player p,NPC target){
        if(p==null||!p.isNative950())return 0;State s=observe(p);
        return id(s)==CHAMPION&&enhanced(p,s)?.015*Native950MeleeAbilityExpansion.uniqueMeleeBleeds(target):0;
    }
    public static void verify(){
        Native950QuestPinFile.verify("/native950/combat-rings-950.properties");
        int[] ids={CHAMPION,REAVER,HEROISM};String[] names={"Champion's ring","Reaver's ring","Enchantment of heroism"};
        for(int i=0;i<ids.length;i++){
            ItemDefinitions d=Native950CacheItems.definition(ids[i]);
            if(d.isNoted()||!names[i].equals(d.getName())||d.equipSlot!=(i<2?Equipment.SLOT_RING:-1))throw new IllegalStateException("Changed combat ring identity "+ids[i]);
        }
        ItemDefinitions champion=Native950CacheItems.definition(CHAMPION),reaver=Native950CacheItems.definition(REAVER),heroism=Native950CacheItems.definition(HEROISM);
        if(champion.getCSOpcode(6186,0)!=45003||champion.getCSOpcode(7382,0)!=15||champion.getCSOpcode(6848,0)!=HEROISM||reaver.getCSOpcode(6186,0)!=45004
                ||heroism.getCSOpcode(6186,0)!=46252||heroism.inventoryOptions==null||!"Imbue".equals(heroism.inventoryOptions[0]))throw new IllegalStateException("Changed native combat ring passive definition");
    }
}
