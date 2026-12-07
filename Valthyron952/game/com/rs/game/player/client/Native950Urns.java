package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Skilling urns for the skills whose own boost class does not carry them (Cooking and Farming keep theirs in
 * Native950CookingBoosts / Native950FarmingBoosts). Crafting RS3-wiki pass, 26 Sep 2026; figures from the wiki's
 * bucket('infobox_urn') (temp/crafting/data/urn-bucket.json) and the Urns page:
 * <ul>
 *   <li>"Urns need only be held in the backpack while training"; only base experience counts. The urn is full after its
 *       "XP to fill" of normal experience (5 x the teleport experience; 4 x for exquisite urns), so the partly filled
 *       urn's item charges keep the normal experience gathered, in tenths.</li>
 *   <li>"Only one urn of a specific skill type may be filled at a time ... leftovers from the first urn will
 *       automatically be added to the second"; "the urn with the lower tier is used first"; restrictions are the
 *       resource level ("Ore up to and including level 10").</li>
 *   <li>"Players can only have 10 partially filled or full urns in one skill type at a time. Exquisite urns are the
 *       exception" (backpack and bank counted).</li>
 *   <li>Prayer urns fill only from demons killed: the ashes are not dropped and their scattering experience goes into
 *       the urn; teleporting pays that plus 20% (the teleport column).</li>
 *   <li>"Teleport urn" pays the teleport experience ("not affected by any experience multiplier"); "Check level".</li>
 * </ul>
 */
public final class Native950Urns {
    private Native950Urns(){}

    /** {skill, empty, partly filled, full, highest resource level accepted (0 = any), XP to fill x10, teleport XP x10, exquisite}. */
    static final int[][] URNS={
        {Skills.MINING,20382,20383,20384,10,4375,875,0},{Skills.MINING,20388,20389,20390,30,10000,2000,0},
        {Skills.MINING,20394,20395,20396,50,16250,3250,0},{Skills.MINING,20400,20401,20402,70,20000,4000,0},
        {Skills.MINING,20406,20407,20408,0,31250,6250,0},{Skills.MINING,59174,59175,59176,0,43750,10937,1},
        {Skills.FISHING,20322,20323,20324,10,7500,1500,0},{Skills.FISHING,20328,20329,20330,30,17500,3500,0},
        {Skills.FISHING,20334,20335,20336,50,25000,5000,0},{Skills.FISHING,20340,20341,20342,70,30000,6000,0},
        {Skills.FISHING,20346,20347,20348,0,95000,19000,0},{Skills.FISHING,59155,59156,59157,0,133000,33250,1},
        {Skills.WOODCUTTING,20298,20299,20300,10,8000,1600,0},{Skills.WOODCUTTING,20304,20305,20306,35,21250,4250,0},
        {Skills.WOODCUTTING,20310,20311,20312,58,41250,8250,0},{Skills.WOODCUTTING,20316,20317,20318,75,83125,16625,0},
        {Skills.WOODCUTTING,39012,39014,39015,0,95000,19000,0},{Skills.WOODCUTTING,59202,59203,59204,0,130150,32537,1},
        {Skills.SMITHING,20274,20275,20276,10,2000,400,0},{Skills.SMITHING,20280,20281,20282,30,14300,2860,0},
        {Skills.SMITHING,20286,20287,20288,50,29800,5960,0},{Skills.SMITHING,20292,20293,20294,70,72540,14508,0},
        {Skills.SMITHING,44770,44771,44772,0,94700,18940,0},{Skills.SMITHING,59193,59194,59195,0,121300,30325,1},
        {Skills.HUNTER,40848,40849,40850,11,11000,2200,0},{Skills.HUNTER,40856,40857,40858,29,25000,5000,0},
        {Skills.HUNTER,40864,40865,40866,53,50000,10000,0},{Skills.HUNTER,40872,40873,40874,74,70000,14000,0},
        {Skills.HUNTER,40880,40881,40882,0,80000,16000,0},{Skills.HUNTER,59164,59165,59166,0,110400,27600,1},
        {Skills.RUNECRAFTING,40888,40889,40890,9,10500,2100,0},{Skills.RUNECRAFTING,40896,40897,40898,27,17500,3500,0},
        {Skills.RUNECRAFTING,40904,40905,40906,54,35000,7000,0},{Skills.RUNECRAFTING,40912,40913,40914,77,50000,10000,0},
        {Skills.RUNECRAFTING,40920,40921,40922,0,70000,14000,0},{Skills.RUNECRAFTING,59183,59184,59185,0,94500,23625,1},
        {Skills.DIVINATION,40768,40769,40770,10,10500,2100,0},{Skills.DIVINATION,40776,40777,40778,30,17500,3500,0},
        {Skills.DIVINATION,40784,40785,40786,50,25000,5000,0},{Skills.DIVINATION,40792,40793,40794,70,40000,8000,0},
        {Skills.DIVINATION,40800,40801,40802,0,95000,19000,0},{Skills.DIVINATION,59135,59136,59137,0,129800,32450,1},
        // Prayer: the "level" is the highest demonic ash tier accepted (1 impious, 2 accursed, 3 every ash).
        {Skills.PRAYER,20412,20413,20414,1,1000,1200,0},{Skills.PRAYER,20418,20419,20420,2,3125,3750,0},
        {Skills.PRAYER,20424,20425,20426,3,15625,18750,0}};
    static final int CAP=10;
    /** Demonic ashes and the prayer-urn tier they need: impious 1, accursed 2, infernal/tortured/searing 3. */
    static int ashTier(int id){return id==20264?1:id==20266?2:id==20268||id==33260||id==34159?3:0;}

    /** A bar's own smelting level (its production record, param2645): the Smithing urns' restriction. */
    static int barLevel(int bar){
        try{ItemDefinitions d=ItemDefinitions.getItemDefinitions(bar);int level=d==null?0:d.getCSOpcode(2645,0);return level<1?1:level;}catch(RuntimeException e){return 1;}
    }
    static int row(int id){for(int t=0;t<URNS.length;t++)if(URNS[t][1]==id||URNS[t][2]==id||URNS[t][3]==id)return t;return -1;}
    private static boolean named(int id){
        if(Cache.STORE==null)return false;
        try{ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d!=null&&d.loaded&&d.name!=null&&d.name.toLowerCase().contains("urn");}catch(RuntimeException e){return false;}
    }
    private static boolean accepts(int t,int skill,int level){return URNS[t][0]==skill&&(URNS[t][4]==0||level<=URNS[t][4]);}

    /**
     * Adds base experience earned from a resource of {@code level} to this skill's urn: a partly filled urn in the
     * backpack first (lowest tier), else one new urn from a stack of empties. Leftover moves on. Returns tenths stored.
     */
    public static int fill(Player p,int skill,int level,double baseXp){
        if(p==null||p.getInventory()==null||!Double.isFinite(baseXp)||baseXp<=0||skill==Skills.PRAYER)return 0;
        if(Native950DndEffigy.filling(p,skill))return 0; // BIG8P2 dnd: effigies take priority over urns (wiki "Volatile effigy")
        return add(p,skill,level,(int)Math.min(Integer.MAX_VALUE,Math.round(baseXp*10)));
    }
    /** The ramhammer's resource mode can activate a Mining urn without adding any experience. */
    public static boolean startEmpty(Player p,int skill,int level){
        return p!=null&&p.getInventory()!=null&&!Native950DndEffigy.filling(p,skill)&&urnSlot(p,skill,level)>=0;
    }
    private static int add(Player p,int skill,int level,int tenths){
        int stored=0;
        for(int guard=0;guard<8&&tenths>0;guard++){
            int slot=urnSlot(p,skill,level);
            if(slot<0)break;
            Item urn=p.getInventory().getItem(slot);int t=urn==null?-1:row(urn.getId());
            if(t<0||urn.getAmount()!=1||urn.getCharges()<0||urn.getCharges()>URNS[t][5])break;
            int add=Math.min(URNS[t][5]-urn.getCharges(),tenths);
            urn.setCharges(urn.getCharges()+add);urn.generateUUID();
            tenths-=add;stored+=add;
            if(urn.getCharges()>=URNS[t][5]){
                // The full urn has no fill level; clear it so the exchange sees a plain item, restore on refusal.
                int full=urn.getCharges();urn.setCharges(0);
                if(Native950Skilling.exchangeSlot(p,slot,urn.getId(),1,new Item[]{new Item(URNS[t][3],1)})){
                    p.sendMessage("Your "+ItemDefinitions.getItemDefinitions(URNS[t][2]).getName().toLowerCase()+" is full and ready to teleport.");
                    if(Native950DropSocialSettings.enabled(p,41748))urnOption(p,slot,URNS[t][3],"Teleport urn");
                }
                else{urn.setCharges(full);urn.generateUUID();p.getInventory().refresh(slot);break;}
            }
            p.getInventory().refresh(slot);
        }
        return stored;
    }
    private static int urnSlot(Player p,int skill,int level){
        boolean existing=false;
        for(int t=0;t<URNS.length;t++){
            if(URNS[t][0]!=skill||!named(URNS[t][2]))continue;
            for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&i.getId()==URNS[t][2]){existing=true;if(accepts(t,skill,level))return s;}}
        }
        if(existing)return -1;
        int banked=restoreBankUrn(p,skill,level);if(banked!=-2)return banked;
        for(int t=0;t<URNS.length;t++){
            if(!accepts(t,skill,level)||!named(URNS[t][1])||!named(URNS[t][2]))continue;
            if(!p.getInventory().containsItem(URNS[t][1],1)&&!Native950BroochOfTheGods.available(p,URNS[t][1]))continue;
            if(URNS[t][7]==0&&started(p,skill)>=CAP)continue;
            if(!(p.getInventory().containsItem(URNS[t][1],1)?Native950Skilling.exchange(p,new Item[]{new Item(URNS[t][1],1)},new Item[]{new Item(URNS[t][2],1)}):Native950BroochOfTheGods.activate(p,URNS[t][1],URNS[t][2])))continue;
            for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&i.getId()==URNS[t][2]&&i.getCharges()==0)return s;}
        }
        return -1;
    }
    /** -2 means no partial; -1 means it cannot resume. The empty urn triggers retrieval and is not consumed. */
    private static int restoreBankUrn(Player p,int skill,int level){
        Native950Containers containers=Native950Skilling.containers(p);
        if(containers==null||p.getBank()==null||p.getBank().bankTabs==null||p.getBank().bankTabs.length!=1)return -2;
        boolean empty=false;for(int[] urn:URNS)if(urn[0]==skill)empty|=p.getInventory().containsItem(urn[1],1)||Native950BroochOfTheGods.available(p,urn[1]);
        for(int t=0;t<URNS.length;t++){
            if(URNS[t][0]!=skill)continue;Item[] bank=p.getBank().bankTabs[0];
            for(int index=0;index<bank.length;index++){
                Item selected=bank[index];if(selected==null||selected.getId()!=URNS[t][2]||selected.getAmount()<=0)continue;
                if(!empty||!accepts(t,skill,level)||!named(selected.getId())||p.getInventory().getFreeSlots()<1
                        ||selected.getAmount()!=1||selected.getCharges()<0||selected.getCharges()>URNS[t][5])return -1;
                Native950ItemState state;try{state=Native950ItemState.capture(selected);}catch(IllegalArgumentException invalid){return -1;}
                Native950Containers.Snapshot before=containers.inventorySnapshot().detachedCopy();
                Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile tile=new WorldTile(p);
                if(!p.getControlerManager().canAddInventoryItem(selected.getId(),1))return -1;
                if(controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!tile.matches(p)||!Native950Production.Recipe.ready(p)
                        ||p.getBank()==null||p.getBank().bankTabs==null||p.getBank().bankTabs.length!=1||p.getBank().bankTabs[0]!=bank
                        ||bank.length<=index||bank[index]!=selected||!before.same(containers.inventorySnapshot()))return -1;
                try{if(!state.equals(Native950ItemState.capture(selected)))return -1;}catch(IllegalArgumentException invalid){return -1;}
                if(containers.withdraw(index,selected.getId(),1).moved!=1)return -1;
                p.getInventory().refresh();p.getBank().refreshItems();
                for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item!=null&&item.getId()==selected.getId()&&state.equals(Native950ItemState.capture(item)))return slot;}
                return -1;
            }
        }
        return -2;
    }
    /** Partly filled/full non-exquisite urns across backpack and bank; corrupt totals cannot wrap. */
    static int started(Player p,int skill){
        long n=0;
        for(int[] u:URNS){
            if(u[0]!=skill||u[7]!=0)continue;
            for(int id:new int[]{u[2],u[3]}){
                for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==id)n+=Math.max(0,item.getAmount());
                if(p.getBank()!=null&&p.getBank().bankTabs!=null)for(Item[] tab:p.getBank().bankTabs)if(tab!=null)for(Item item:tab)
                    if(item!=null&&item.getId()==id)n+=Math.max(0,item.getAmount());
            }
        }
        return (int)Math.min(Integer.MAX_VALUE,n);
    }

    /**
     * A demon's demonic ashes, taken by a suitable prayer urn instead of dropping. Returns true when the urn took them.
     */
    public static boolean collectAshes(Player p,int ashId,int amount){
        int tier=ashTier(ashId);
        if(p==null||tier==0||amount<1)return false;
        Native950PrayerRemains.Row ashes=Native950PrayerRemains.table(ashId);
        if(ashes==null)return false;
        return add(p,Skills.PRAYER,tier,(int)Math.min(Integer.MAX_VALUE,(long)ashes.xp10*amount))>0;
    }

    public static boolean isUrnOption(int itemId,String option){
        int t=row(itemId);
        if(t<0||option==null||!named(itemId))return false;
        return "Teleport urn".equalsIgnoreCase(option)&&itemId==URNS[t][3]||"Check level".equalsIgnoreCase(option)&&itemId!=URNS[t][1];
    }
    /** "Teleport urn" pays the urn's experience; "Check level" reports the fill. */
    public static boolean urnOption(Player p,int slot,int itemId,String option){
        if(!isUrnOption(itemId,option)||slot<0||slot>=28)return false;
        Item held=p.getInventory().getItem(slot);
        if(held==null||held.getId()!=itemId)return false;
        int t=row(itemId);
        if("Check level".equalsIgnoreCase(option)){
            int percent=itemId==URNS[t][3]?100:(int)((long)held.getCharges()*100/URNS[t][5]);
            String name=ItemDefinitions.getItemDefinitions(URNS[t][2]).getName().toLowerCase();
            p.sendMessage(percent==50?"This "+name+" is half full, or is it half empty?":"This "+name+" is "+percent+"% full.");
            return true;
        }
        if(!Native950Skilling.exchangeSlot(p,slot,itemId,1,new Item[0]))return false;
        p.getSkills().addXp(URNS[t][0],URNS[t][6]/10.0);
        Native950InventionSupportDevices.urnTeleported(p,URNS[t][0],URNS[t][6]/10.0); // BIG8P2 invention: urn enhancer
        // SKILLS15 crafting: the per-urn "(full)" sequence (hand item = that full urn, 2,300 ms).
        int teleport=Native950CraftingSkills15.urnTeleportSequence(itemId);
        if(teleport>=0)p.setNextAnimation(new com.rs.game.Animation(teleport));
        p.sendMessage("You teleport the urn away.");
        return true;
    }
}
