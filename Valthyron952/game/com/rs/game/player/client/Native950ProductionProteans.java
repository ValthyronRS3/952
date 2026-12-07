package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import java.util.Collections;
import java.util.List;

/** Protean proteins and shakes: actual native proxy records, no inventory product or secondary ingredient. */
public final class Native950ProductionProteans {
    public static final int PROTEIN=53120, UNSTABLE_PROTEIN=56691, SHAKE=53129, UNSTABLE_SHAKE=56678, WELL_USE_MODE=183;
    static final int[] COOK_LEVELS={1,15,28,40,63,80,93}, COOK_XP={65,165,210,250,300,360,500};
    static final int[] HERB_LEVELS={1,12,26,38,55,63,72,81,88,99,107,118}, HERB_XP={64,104,176,232,328,368,424,480,600,720,840,960};
    private static Object verified;
    private Native950ProductionProteans() { }
    public static boolean protein(int id){return id==PROTEIN||id==UNSTABLE_PROTEIN;}
    public static boolean shake(int id){return id==SHAKE||id==UNSTABLE_SHAKE;}
    public static boolean handles(int id,String option){return protein(id)&&"Information".equalsIgnoreCase(option)||shake(id)&&"Mix".equalsIgnoreCase(option);}
    static int skill(int id){return protein(id)?Skills.COOKING:Skills.HERBLORE;}
    static int band(int level,boolean cooking){int[] levels=cooking?COOK_LEVELS:HERB_LEVELS;int band=0;for(int i=0;i<levels.length;i++)if(level>=levels[i])band=i;return band;}
    static int display(int id,int level){int offset=protein(id)?id==PROTEIN?53121:56692:id==SHAKE?53130:56679;return offset+band(level,protein(id));}
    static double base(int id,int level){int index=band(level,protein(id));double xp=(protein(id)?COOK_XP:HERB_XP)[index];return Native950FletchingProtean.unstable(xp,id==UNSTABLE_PROTEIN||id==UNSTABLE_SHAKE);}
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/production-proteans-950.properties");
        for(int input:new int[]{PROTEIN,UNSTABLE_PROTEIN,SHAKE,UNSTABLE_SHAKE}){
            int[] levels=protein(input)?COOK_LEVELS:HERB_LEVELS;
            // Native56689 has a920 XP preview; the current Wiki table awards924 (840*1.1).
            for(int level:levels){ItemDefinitions d=ItemDefinitions.getItemDefinitions(display(input,level));
                if(d.getCSOpcode(2640,-1)!=(protein(input)?16:9)||d.getCSOpcode(2645,-1)!=level||d.getCSOpcode(2655,-1)!=input||d.getCSOpcode(2665,-1)!=1||Math.abs(d.getCSOpcode(2697,-1)/10.0-(d.getId()==56689?920:base(input,level)))>.001)throw new IllegalStateException("Changed protean level record "+d.getId());}
        }
        verified=Cache.STORE;
    }
    private static boolean station(Player p,WorldObject o,boolean cooking){return o!=null&&World.getObjectWithType(o,o.getType())==o&&Native950Mining.inReach(p,o)&&(cooking?Native950Cooking.isCookingObject(o)&&Native950CooksAssistant.mayUseStation(p,o):Native950HerbloreBoosts.isWell(o));}
    static final class Anchor {
        final Player p;final int slot,id;final Item selected,copy;final WorldTile tile;final Object controller;final io.netty.channel.Channel owner;final WorldObject object;
        Anchor(Player p,int slot,WorldObject o){this.p=p;this.slot=slot;selected=p.getInventory().getItem(slot);copy=Native950ItemState.copy(selected);id=selected.getId();tile=new WorldTile(p);controller=p.getControlerManager().getControler();owner=p.getRealChannel();object=o;}
        boolean context(){return Native950ProteanBoosts.live(p)&&p.getRealChannel()==owner&&p.getControlerManager().getControler()==controller&&tile.matches(p)&&(object==null?!protein(id):station(p,object,protein(id)));}
        boolean same(){return context()&&p.getInventory().getItem(slot)==selected&&Native950ItemState.same(selected,copy);}
    }
    static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o,int slot){
        if(!Native950ProteanBoosts.live(p)||slot<0||slot>=28)return Collections.emptyList();Item selected=p.getInventory().getItem(slot);
        if(selected==null||!protein(selected.getId())&&!shake(selected.getId())||!Native950ItemState.capture(selected).isEmpty())return Collections.emptyList();verify();
        Anchor a=new Anchor(p,slot,o);if(!a.same())return Collections.emptyList();int skill=skill(a.id),level=p.getSkills().getLevelForXp(skill),display=display(a.id,level);
        Native950Production.Recipe r=new Native950Production.Recipe(Native950Production.name(display),skill,(protein(a.id)?COOK_LEVELS:HERB_LEVELS)[band(level,protein(a.id))],0,protein(a.id)?897:363,8,new Item[]{new Item(a.id)},new Item[0]);
        return Collections.singletonList(new Native950ProductionMenu.Choice(r.label,r,display,()->Native950ProteanBoosts.batchLimit(p),n->{if(a.same())p.getActionManager().setAction(new Training(a,n));}));
    }
    public static void item(Player p,int slot,String option){
        if(!Native950ProteanBoosts.live(p)||slot<0||slot>=28)return;Item held=p.getInventory().getItem(slot);if(held==null||!handles(held.getId(),option))return;verify();
        if(protein(held.getId())){p.sendMessage("Take this protean to a range or fire to start using it.");return;}
        p.getInterfaceManager().getNative950ProductionMenu().openChoices("Protean shakes",choices(p,null,slot));
    }
    /** Actual Cooking prompt, with a persisted preference from its documented second option. */
    public static boolean requestProtein(Player p,WorldObject o,int item){
        if(item!=-1&&!protein(item))return false;int slot=-1;
        for(int i=0;i<28;i++){Item held=p.getInventory().getItem(i);if(held!=null&&protein(held.getId())&&(item==-1||held.getId()==item)){slot=i;break;}}
        if(slot<0)return false;if(!Native950CooksAssistant.mayUseStation(p,o)){p.sendMessage(Native950CooksAssistant.STATION_REFUSAL);return true;}if(!Native950ProteanBoosts.live(p)||!station(p,o,true))return true;verify();
        final Anchor a=new Anchor(p,slot,o);if(!a.same())return true;Native950ProteanBoosts.State state=Native950ProteanBoosts.state(p);if(!state.valid)return true;
        if(state.skipProtein){open(a);return true;}
        p.getDialogueManager().startDialogue(new Dialogue(){
            public void start(){sendOptionsDialogue("WOULD YOU LIKE TO USE PROTEAN PROTEIN?","Yes","Yes and don't ask me again.","No");}
            public void run(int interfaceId,int componentId){int row=(componentId-8)/5;end();if(!a.same())return;
                if(row==0||row==1){if(row==1){Native950ProteanBoosts.State s=Native950ProteanBoosts.state(p);if(!s.valid)return;s.skipProtein=true;Native950ProteanBoosts.save(p,s);}open(a);}
                else if(row==2)p.getInterfaceManager().getNative950ProductionMenu().openChoices("Cook food",Native950Cooking.choices(p,o));
            }
            public void finish(){ }
        });return true;
    }
    private static void open(Anchor a){a.p.getInterfaceManager().getNative950ProductionMenu().openChoices(protein(a.id)?"Protean cooking":"Protean shakes",choices(a.p,a.object,a.slot));}
    public static boolean acceptsWell(WorldObject object,int item){return shake(item)&&Native950HerbloreBoosts.isWell(object);}
    public static boolean useWell(Player p,WorldObject object,int item){if(!acceptsWell(object,item)||!station(p,object,false))return false;int slot=p.getInventory().items.lookupSlot(item);if(slot<0)return false;p.getInterfaceManager().getNative950ProductionMenu().openChoices("Protean shakes",choices(p,object,slot));return true;}
    public static boolean well(Player p,WorldObject object){for(Item held:p.getInventory().items.getItems())if(held!=null&&shake(held.getId()))return useWell(p,object,held.getId());return false;}
    static final class Training extends Action {
        final Anchor anchor;int remaining;boolean busy;
        Training(Anchor a,int count){anchor=a;remaining=count;}
        public boolean start(Player p){if(remaining<1||remaining>Native950ProteanBoosts.batchLimit(p)||!anchor.same()||!process(p))return false;animate(p);setActionDelay(p,Native950ProteanBoosts.delay(p,8)-1);return true;}
        public boolean process(Player p){Item held=p.getInventory().getItem(anchor.slot);return remaining>0&&anchor.context()&&p.getSkills().getLevel(skill(anchor.id))>=(protein(anchor.id)?COOK_LEVELS:HERB_LEVELS)[band(p.getSkills().getLevelForXp(skill(anchor.id)),protein(anchor.id))]&&held!=null&&held.getId()==anchor.id&&held.getAmount()>0&&Native950ItemState.capture(held).isEmpty();}
        public int processWithDelay(Player p){
            if(busy||!process(p))return -1;busy=true;
            try {
                Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(new int[]{anchor.slot},new int[]{anchor.id},new int[]{1},new Item[0]);
                if(!p.getControlerManager().canDeleteInventoryItem(anchor.id,1)||!process(p)||plan.commit().moved==0)return -1;
                int skill=skill(anchor.id);double base=base(anchor.id,p.getSkills().getLevelForXp(skill));double outfit=protein(anchor.id)?Native950CookingBoosts.outfitPercent(p)/100.0:Native950HerbloreBoosts.outfitBonus(p);
                if(protein(anchor.id))Native950ProductionGloves.award(p,skill,base*(1+outfit));else p.getSkills().addXp(skill,base*(1+outfit)); // Proteans create no product, fill no urn and give no pet roll.
                if(protein(anchor.id))p.addFoodCooked();else p.addPotionsMade();
                remaining--;if(remaining<1)return -1;animate(p);return Native950ProteanBoosts.delay(p,8)-1;
            } finally {busy=false;}
        }
        private void animate(Player p){p.setNextAnimation(new Animation(protein(anchor.id)?897:363));if(anchor.object!=null)p.faceObject(anchor.object);}
        public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,0);}
    }
}
