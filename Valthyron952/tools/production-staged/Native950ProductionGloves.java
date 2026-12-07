package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** Cooking/Smithing brawlers: per-pair charge custody, native checks and charge consolidation. */
public final class Native950ProductionGloves {
    static final int COOKING=13857,SMITHING=13855,MAX=1000000;
    private static Object verified;
    private Native950ProductionGloves() { }
    static int id(int skill){return skill==Skills.COOKING?COOKING:skill==Skills.SMITHING?SMITHING:-1;}
    static boolean glove(int id){return id==COOKING||id==SMITHING;}
    public static boolean handles(int id,String option){return glove(id)&&option!=null&&option.replace("-"," ").equalsIgnoreCase("Check charges");}
    public static boolean pair(int a,int b){return a==b&&glove(a);}
    public static synchronized void verify(){if(verified!=null&&verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/production-gloves-950.properties");for(int id:new int[]{COOKING,SMITHING})if(!Native950Production.name(id).equals("Brawling gloves ("+(id==COOKING?"Cooking":"Smithing")+")"))throw new IllegalStateException("Changed brawling glove "+id);verified=Cache.STORE;}
    /** Zero is the native server's fresh-item sentinel. Lower-level acquisition scaling is not published. */
    static int left(Item item){if(item==null||item.getAmount()!=1||!glove(item.getId())||item.getInventionData()!=null||item.getChargesData()!=null||!Native950ItemState.supported(item))return 0;int charges=item.getCharges();return charges==0?(item.getId()==COOKING?1202:512):charges<0||charges>MAX?0:charges;}
    static Item worn(Player p,int skill){Item item=p==null||p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_HANDS);return item!=null&&item.getId()==id(skill)&&left(item)>0?item:null;}
    static double multiplier(Player p,int skill){return worn(p,skill)==null?1:Native950Toolbelt.has(p,53443)?1.75:1.5;}
    /** Existing outfit/station boosts are supplied once; brawling multiplies that award without changing tool/urn base XP. */
    static double award(Player p,int skill,double experience){
        if(p==null||experience<=0)return 0;Item item=worn(p,skill);double xp=experience*multiplier(p,skill);
        if(item!=null){verify();int left=left(item)-1;if(left==0){p.getEquipment().getItems().set(Equipment.SLOT_HANDS,null);p.sendMessage("Your brawling gloves have disintegrated.");}
            else {Item next=Native950ItemState.copy(item);next.setCharges(left);next.generateUUID();p.getEquipment().getItems().set(Equipment.SLOT_HANDS,next);}
            p.getEquipment().refresh(Equipment.SLOT_HANDS);if(p.getAppearence()!=null)p.getAppearence().generateAppearenceData();
        }p.getSkills().addXp(skill,xp);return xp;
    }
    public static void check(Player p,Item item){if(!Native950ProteanBoosts.live(p)||item==null||!glove(item.getId()))return;verify();p.sendMessage("Your "+Native950Production.name(item.getId()).toLowerCase(java.util.Locale.ROOT)+" have "+left(item)+" charges remaining.");}
    public static boolean combine(Player p,int a,int b){
        if(!Native950ProteanBoosts.live(p)||a<0||a>=28||b<0||b>=28||a==b)return false;Item first=p.getInventory().getItem(a),second=p.getInventory().getItem(b);
        if(first==null||second==null||!pair(first.getId(),second.getId()))return false;verify();int x=left(first),y=left(second);if(x<=0||y<=0||(long)x+y>MAX){p.sendMessage("A pair of brawling gloves can hold up to 1,000,000 charges.");return false;}
        Item merged=Native950ItemState.copy(first);merged.setCharges(x+y);merged.generateUUID();Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[]{a,b},new int[]{first.getId(),second.getId()},new int[]{1,1},new Item[]{merged});
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile tile=new WorldTile(p);
        if(!p.getControlerManager().canDeleteInventoryItem(first.getId(),2)||!p.getControlerManager().canAddInventoryItem(merged.getId(),1)||!Native950ProteanBoosts.live(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!tile.matches(p)||change.commit().moved==0)return false;
        p.sendMessage("You combine your brawling gloves. They now have "+(x+y)+" charges.");return true;
    }
}
