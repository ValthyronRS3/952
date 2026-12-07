package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** Skilling brawlers: per-pair charge custody, native checks and charge consolidation. */
public final class Native950ProductionGloves {
    static final int COOKING=13857,SMITHING=13855,MAX=1000000;
    private static final int[][] ROLES={{Skills.COOKING,13857,1202},{Skills.SMITHING,13855,512},{Skills.AGILITY,13849,439},{Skills.WOODCUTTING,13850,925},{Skills.FIREMAKING,13851,1277},{Skills.MINING,13852,700},{Skills.HUNTER,13853,336},{Skills.THIEVING,13854,715},{Skills.FISHING,13856,442}};
    private static final String[] NAMES={"Cooking","Smithing","Agility","Woodcutting","Firemaking","Mining","Hunter","Thieving","Fishing"};
    private static Object verified;
    private Native950ProductionGloves() { }
    static int id(int skill){for(int[] role:ROLES)if(role[0]==skill)return role[1];return -1;}
    private static int maximum(int id){for(int[] role:ROLES)if(role[1]==id)return role[2];return 0;}
    static boolean glove(int id){return maximum(id)>0;}
    public static boolean handles(int id,String option){return glove(id)&&option!=null&&option.replace("-"," ").equalsIgnoreCase("Check charges");}
    public static boolean pair(int a,int b){return a==b&&glove(a);}
    public static synchronized void verify(){if(verified!=null&&verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/production-gloves-950.properties");for(int i=0;i<ROLES.length;i++)if(!Native950Production.name(ROLES[i][1]).equals("Brawling gloves ("+NAMES[i]+")"))throw new IllegalStateException("Changed brawling glove "+ROLES[i][1]);verified=Cache.STORE;}
    /** Zero is the native server's fresh-item sentinel. Lower-level acquisition scaling is not published. */
    public static int left(Item item){if(item==null||item.getAmount()!=1||!glove(item.getId())||item.getInventionData()!=null||item.getChargesData()!=null||!Native950ItemState.supported(item))return 0;int charges=item.getCharges();return charges==0?maximum(item.getId()):charges<0||charges>MAX?0:charges;}
    static Item worn(Player p,int skill){Item item=p==null||p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_HANDS);return item!=null&&item.getId()==id(skill)&&left(item)>0?item:null;}
    public static double multiplier(Player p,int skill){return worn(p,skill)==null?1:Native950Toolbelt.has(p,53443)?1.75:1.5;}
    /** Spend up to the requested charges on this exact worn pair; no extra experience is awarded here. */
    public static int consume(Player p,int skill,int charges){
        Item item=worn(p,skill);if(item==null||charges<=0)return 0;verify();int spent=Math.min(charges,left(item)),remaining=left(item)-spent;
        if(remaining==0){p.getEquipment().getItems().set(Equipment.SLOT_HANDS,null);p.sendMessage("Your brawling gloves have disintegrated.");}
        else {Item next=Native950ItemState.copy(item);next.setCharges(remaining);next.generateUUID();p.getEquipment().getItems().set(Equipment.SLOT_HANDS,next);}
        p.getEquipment().refresh(Equipment.SLOT_HANDS);if(p.getAppearence()!=null)p.getAppearence().generateAppearenceData();return spent;
    }
    /** One successful XP action, suitable before another skill's percentage modifiers. */
    public static double boost(Player p,int skill,double experience){
        if(p==null||!Double.isFinite(experience)||experience<=0)return 0;double multiplier=multiplier(p,skill);if(multiplier>1&&consume(p,skill,1)==0)multiplier=1;return experience*multiplier;
    }
    /** Existing outfit/station boosts are supplied once; tool and urn XP remain the caller's original base. */
    public static double award(Player p,int skill,double experience){double xp=boost(p,skill,experience);if(xp>0)p.getSkills().addXp(skill,xp);return xp;}
    public static void check(Player p,Item item){if(!Native950ProteanBoosts.live(p)||item==null||!glove(item.getId()))return;verify();int charges=item.getId()==13849&&p.getEquipment().getItem(Equipment.SLOT_HANDS)==item?Native950AgilityBoosts.gloveUsesLeft(p):left(item);p.sendMessage("Your "+Native950Production.name(item.getId()).toLowerCase(java.util.Locale.ROOT)+" have "+charges+" charges remaining.");}
    public static boolean combine(Player p,int a,int b){
        if(!Native950ProteanBoosts.live(p)||a<0||a>=28||b<0||b>=28||a==b)return false;Item first=p.getInventory().getItem(a),second=p.getInventory().getItem(b);
        if(first==null||second==null||!pair(first.getId(),second.getId()))return false;verify();int x=left(first),y=left(second);if(x<=0||y<=0||(long)x+y>MAX){p.sendMessage("A pair of brawling gloves can hold up to 1,000,000 charges.");return false;}
        Item merged=Native950ItemState.copy(first);merged.setCharges(x+y);merged.generateUUID();Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[]{a,b},new int[]{first.getId(),second.getId()},new int[]{1,1},new Item[]{merged});
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile tile=new WorldTile(p);
        if(!p.getControlerManager().canDeleteInventoryItem(first.getId(),2)||!p.getControlerManager().canAddInventoryItem(merged.getId(),1)||!Native950ProteanBoosts.live(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!tile.matches(p)||change.commit().moved==0)return false;
        p.sendMessage("You combine your brawling gloves. They now have "+(x+y)+" charges.");return true;
    }
}
