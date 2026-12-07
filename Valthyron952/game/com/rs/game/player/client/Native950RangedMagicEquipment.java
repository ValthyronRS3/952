package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Current Wiki equipment passives, with exact paired-cache identities and continuous equip timing. */
public final class Native950RangedMagicEquipment {
    public static final int CHANNELLER=51467, STALKER=51468, METAPHYSICS=53369, SHADOWS=53371;
    private static final int[] TUMEKEN_SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
    private static final java.util.Set<Integer> TECTONIC_ITEMS=pinnedItems("/native950/tectonic-combat-950.properties");
    private static final Object KEY=new Object();
    private Native950RangedMagicEquipment(){}
    private static final class State {
        final Object channel;Item ringItem;int ring=-1,ringAmount;long equipped;
        final Item[] pieces=new Item[5];final int[] ids=new int[5],amounts=new int[5];
        final boolean[] powered=new boolean[5];final long[] wornSince=new long[5];
        Item gloves;int gloveFamily;long gloveSince;
        State(Player p){channel=p.getRealChannel();}
    }
    private static State observe(Player p){
        Object old=p.getTemporaryAttributtes().get(KEY);State s=old instanceof State?(State)old:null;
        if(s==null||s.channel!=p.getRealChannel()){s=new State(p);p.getTemporaryAttributtes().put(KEY,s);}
        Item item=p.getEquipment().getItem(Equipment.SLOT_RING);int ring=item==null?-1:item.getId();
        int amount=item==null?0:item.getAmount();long tick=Native950Abilities.clock(p);
        if(s.ringItem!=item||s.ring!=ring||s.ringAmount!=amount){s.ringItem=item;s.ring=ring;s.ringAmount=amount;s.equipped=tick;}
        Item gloves=activeItem(p,Equipment.SLOT_HANDS);int glove=gloves==null?-1:gloves.getId();
        int family=glove==52036||glove==52039?1:glove==52032||glove==52034?2:0;
        // Degradation mutates the same Item in place. A different copy, even with the same
        // ID/family, or an observed removal, must earn its own activation period.
        if(s.gloves!=gloves||s.gloveFamily!=family){s.gloves=gloves;s.gloveFamily=family;s.gloveSince=tick;}
        for(int i=0;i<TUMEKEN_SLOTS.length;i++){
            Item piece=p.getEquipment().getItem(TUMEKEN_SLOTS[i]);int id=piece==null?-1:piece.getId(),quantity=piece==null?0:piece.getAmount();
            boolean powered=tumekenPiece(p,piece,TUMEKEN_SLOTS[i]);
            if(s.pieces[i]!=piece||s.ids[i]!=id||s.amounts[i]!=quantity||s.powered[i]!=powered){
                s.pieces[i]=piece;s.ids[i]=id;s.amounts[i]=quantity;s.powered[i]=powered;s.wornSince[i]=tick;
            }
        }
        return s;
    }
    /** Observe removals even while the player is not attacking. */
    public static void tick(Player p){if(p!=null)observe(p);}
    public static void reset(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    private static boolean enhanced(Player p,State s,String unlock){
        return Native950Abilities.clock(p)-s.equipped>=15&&Native950AbilityUnlocks.has(p,unlock);
    }
    private static Item activeItem(Player p,int slot){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return null;
        Item item=p.getEquipment().getItem(slot);if(item==null||item.getAmount()!=1||item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0&&!Native950InternalArmour.active(item))return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        return d!=null&&d.loaded&&!d.isNoted()&&d.equipSlot==slot&&d.getCSOpcode(3793,0)!=1?item:null;
    }
    public static boolean nightmare(Player p){Item i=activeItem(p,Equipment.SLOT_HANDS);if(i==null)return false;
        int id=i.getId();return id==39248||id==39250||id==52032||id==52034;}
    public static boolean kerapac(Player p){Item i=activeItem(p,Equipment.SLOT_HANDS);if(i==null)return false;
        int id=i.getId();return id==51767||id==51770||id==52036||id==52039;}
    public static boolean fleeting(Player p){Item i=activeItem(p,Equipment.SLOT_FEET);if(i==null)return false;
        int id=i.getId();return id==51082||id==51084||id==51088;}
    public static boolean blastDiffusion(Player p){Item i=activeItem(p,Equipment.SLOT_FEET);if(i==null)return false;
        int id=i.getId();return id==48085||id==48087||id==51092;}
    static boolean enhancedGloves(Player p,int family,String unlock){State s=observe(p);
        return s.gloveFamily==family&&Native950Abilities.clock(p)-s.gloveSince>=15&&Native950AbilityUnlocks.has(p,unlock);}
    /** Current Fracture Point tooltips have no combat-style restriction or activation delay. */
    public static double tectonicCriticalChance(Player p){
        double bonus=0;
        for(int slot:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS}){
            Item item=activeItem(p,slot);if(item==null||!TECTONIC_ITEMS.contains(item.getId()))continue;
            ItemDefinitions d=Native950CacheItems.definition(item.getId());
            // A reviewed, initialised internal-charge item also keeps its passive during level-10 grace.
            if((d.getCSOpcode(5524,0)>0||item.getInventionData()!=null)&&!Native950InternalArmour.active(item))continue;
            int set=d.getCSOpcode(3203,0);if(set==51673)bonus+=.01;else if(set==51674)bonus+=.02;
        }
        return bonus;
    }
    private static java.util.Set<Integer> pinnedItems(String resource){
        java.util.Properties pins=new java.util.Properties();java.util.Set<Integer> ids=new java.util.HashSet<>();
        try(java.io.InputStream in=Native950RangedMagicEquipment.class.getResourceAsStream(resource)){
            if(in==null)throw new IllegalStateException("Missing equipment identities "+resource);pins.load(in);
            for(String key:pins.stringPropertyNames())if(key.startsWith("19.")){String[] fields=key.split("\\.");ids.add(Integer.parseInt(fields[1])*256+Integer.parseInt(fields[2]));}
        }catch(java.io.IOException failure){throw new IllegalStateException("Unreadable equipment identities",failure);}
        return java.util.Collections.unmodifiableSet(ids);
    }
    private static boolean tumekenPiece(Player p,Item item,int slot){
        if(item==null||item.getAmount()!=1)return false;int id=item.getId();
        switch(slot){
            case Equipment.SLOT_HAT:return id==59344;
            case Equipment.SLOT_CHEST:return id==59336||id==59338&&Native950ChargePack.powered(p,item);
            case Equipment.SLOT_LEGS:return id==59346||id==59348&&Native950ChargePack.powered(p,item);
            case Equipment.SLOT_HANDS:return id==59342;
            case Equipment.SLOT_FEET:return id==59340;
            default:return false;
        }
    }
    /** Each equipped piece must survive its own authored nine-tick charging period. */
    public static int chargedTumekenPieces(Player p){
        if(p==null||!p.isNative950())return 0;State s=observe(p);int count=0;long tick=Native950Abilities.clock(p);
        for(int i=0;i<TUMEKEN_SLOTS.length;i++)if(s.powered[i]&&tick-s.wornSince[i]>=9)count++;
        return count;
    }
    static boolean bow(Player p){
        Native950RangedWeapons.Profile weapon=Native950RangedWeapons.resolve(p.getEquipment().getWeaponId());
        return weapon!=null&&(weapon.family==Native950RangedFormulas.FAMILY_ARROW||weapon.family==Native950RangedFormulas.FAMILY_CHARGE);
    }
    /** All bow attacks; crossbows, thrown weapons and other styles receive no Stalker bonus. */
    public static double criticalChance(Player p,int style){
        if(p==null)return 0;
        double tectonic=tectonicCriticalChance(p);
        if(style==Native950CombatStyles.MAGIC){int pieces=chargedTumekenPieces(p);
            return tectonic+(pieces>=3&&Native950RangedMagicAbilityExpansion.insideSunshine(p)?.015*pieces:0);}
        if(style!=Native950CombatStyles.RANGED)return tectonic;State s=observe(p);
        return tectonic+(s.ringAmount==1&&s.ring==STALKER&&bow(p)?enhanced(p,s,"enchantment_of_shadows")?.04:.03:0);
    }
    public static double criticalDamage(Player p,int style){
        if(p==null||style!=Native950CombatStyles.RANGED)return 0;State s=observe(p);
        return s.ringAmount==1&&s.ring==STALKER&&bow(p)&&enhanced(p,s,"enchantment_of_shadows")?.03:0;
    }
    /** Zero-based hit position, including the initial attack; never called for separate proc hits. */
    public static double channelChance(Player p,int style,int hit){
        if(p==null||style!=Native950CombatStyles.MAGIC||hit<0)return 0;
        State s=observe(p);return s.ringAmount==1&&s.ring==CHANNELLER?.04*(hit+1):0;
    }
    public static double channelCriticalDamage(Player p,int style,int hit){
        if(p==null||style!=Native950CombatStyles.MAGIC||hit<0)return 0;State s=observe(p);
        return s.ringAmount==1&&s.ring==CHANNELLER&&enhanced(p,s,"enchantment_of_metaphysics")?.025*(hit+1):0;
    }
    public static void verify(){
        Native950QuestPinFile.verify("/native950/ranged-magic-equipment-950.properties");
        Native950QuestPinFile.verify("/native950/tumeken-combat-950.properties");
        Native950QuestPinFile.verify("/native950/tectonic-combat-950.properties");
        Native950QuestPinFile.verify("/native950/combat-gloves-boots-950.properties");
        com.rs.cache.loaders.rs3.RS3GeneralRequirementMap set=com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(52071);
        if(set.getIntValue(7382)!=9||set.getIntValue(5818)!=3||set.getIntValue(5819)!=4||set.getIntValue(5820)!=5)
            throw new IllegalStateException("Changed native Tumeken set thresholds or charge duration");
        int[] ids={CHANNELLER,STALKER,METAPHYSICS,SHADOWS};
        String[] names={"Channeller's ring","Stalker's ring","Enchantment of metaphysics","Enchantment of shadows"};
        for(int i=0;i<ids.length;i++){
            ItemDefinitions d=Native950CacheItems.definition(ids[i]);
            if(d.isNoted()||!names[i].equals(d.getName())||d.equipSlot!=(i<2?Equipment.SLOT_RING:-1))
                throw new IllegalStateException("Changed ranged/magic equipment identity "+ids[i]);
            if(i>=2&&(d.inventoryOptions==null||!"Imbue".equals(d.inventoryOptions[0])))
                throw new IllegalStateException("Missing native enchantment action "+ids[i]);
        }
        if(Native950CacheItems.definition(CHANNELLER).getCSOpcode(7382,0)!=15
                ||Native950CacheItems.definition(STALKER).getCSOpcode(7382,0)!=15)
            throw new IllegalStateException("Changed native ring activation delay");
    }
}
