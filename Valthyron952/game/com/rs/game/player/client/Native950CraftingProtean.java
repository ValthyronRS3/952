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
import java.util.Collections;
import java.util.List;

/** Protean hides: Wiki level awards and the native XP-only production records. */
public final class Native950CraftingProtean {
    public static final int HIDE=33740, UNSTABLE=56644;
    static final int[] LEVELS={1,25,45,57};
    // Zero entries are explicitly unknown in the Wiki module; its published approximation supplies them.
    static final double[] XP={
        29.8,32.2,34.7,37.0,39.5,42.0,44.4,46.9,49.3,51.8,
        54.3,56.6,59.1,61.5,64.0,66.5,68.8,71.3,73.7,76.2,
        78.7,81.1,83.6,85.9,88.4,90.9,93.3,95.8,98.1,100.6,
        103.0,105.5,108.0,110.4,112.9,115.2,117.7,120.2,122.6,125.1,
        127.5,130.0,132.5,134.8,137.3,139.7,142.2,144.7,147.0,149.5,
        151.9,154.4,156.8,159.3,161.8,164.1,166.6,169.0,171.5,174.0,
        176.3,178.8,181.2,183.7,186.2,188.6,191.1,193.4,195.9,198.4,
        200.8,203.3,205.6,208.1,210.5,213.0,215.5,217.9,220.4,267.2,
        270.2,273.2,276.1,279.1,281.9,285.0,287.9,0,0,296.6,
        299.5,302.0,0,308.4,311.2,314.3,317.2,320.1,323.0};
    private static Object verified;
    private Native950CraftingProtean() { }
    public static boolean hide(int id){return id==HIDE||id==UNSTABLE;}
    public static boolean handles(int id,String option){return hide(id)&&"Craft".equalsIgnoreCase(option);}
    static int band(int level){int band=0;for(int i=0;i<LEVELS.length;i++)if(level>=LEVELS[i])band=i;return band;}
    static int display(int id,int level){return (id==HIDE?33741:56645)+band(level);}
    static double base(int level,boolean unstable){
        level=Math.max(1,level);double xp=level<=XP.length?XP[level-1]:0;
        if(xp==0)xp=level<80?2.44358*level+27.3274:2.93187*level+32.7662;
        return Math.round(Native950FletchingProtean.unstable(xp,unstable)*10)/10.0;
    }
    public static synchronized void verify(){
        if(verified!=null&&verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/crafting-proteans-950.properties");
        for(int id:new int[]{HIDE,UNSTABLE})for(int level:LEVELS){ItemDefinitions d=ItemDefinitions.getItemDefinitions(display(id,level));
            if(d.getCSOpcode(2640,-1)!=11||d.getCSOpcode(2645,-1)!=level||d.getCSOpcode(2655,-1)!=id||d.getCSOpcode(2665,-1)!=1||d.getCSOpcode(2697,-1)!=1)throw new IllegalStateException("Changed protean hide record "+d.getId());
        }verified=Cache.STORE;
    }
    private static boolean station(Player p,WorldObject o){return o==null||Native950PortableCrafter.isCrafter(o)&&World.getObjectWithType(o,o.getType())==o&&Native950Mining.inReach(p,o);}
    static final class Anchor {
        final int slot,id;final Item selected,copy;final Player player;final WorldTile tile;final Object controller;final io.netty.channel.Channel channel;final WorldObject station;
        Anchor(Player p,int slot,WorldObject station){player=p;this.slot=slot;selected=p.getInventory().getItem(slot);copy=Native950ItemState.copy(selected);id=selected.getId();tile=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();this.station=station;}
        boolean context(){return Native950ProteanBoosts.live(player)&&player.getRealChannel()==channel&&player.getControlerManager().getControler()==controller&&tile.matches(player)&&station(player,station);}
        boolean same(){return context()&&player.getInventory().getItem(slot)==selected&&Native950ItemState.same(selected,copy);}
    }
    static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject station,int slot){
        if(!Native950ProteanBoosts.live(p)||slot<0||slot>=28)return Collections.emptyList();Item held=p.getInventory().getItem(slot);
        if(held==null||!hide(held.getId())||!Native950ItemState.capture(held).isEmpty())return Collections.emptyList();verify();
        Anchor a=new Anchor(p,slot,station);int display=display(a.id,p.getSkills().getLevelForXp(Skills.CRAFTING));
        Native950Production.Recipe r=new Native950Production.Recipe(Native950Production.name(display),Skills.CRAFTING,LEVELS[band(p.getSkills().getLevelForXp(Skills.CRAFTING))],0,25459,5,new Item[]{new Item(a.id)},new Item[0]);
        return Collections.singletonList(new Native950ProductionMenu.Choice(r.label,r,display,()->Native950ProteanBoosts.batchLimit(p),count->{
            if(!a.same())return;if(station!=null)Native950PortableCrafter.attune(p,station);p.getActionManager().setAction(new Training(a,count));
        }));
    }
    public static void item(Player p,int slot){p.getInterfaceManager().getNative950ProductionMenu().openChoices("Protean hides",choices(p,null,slot));}
    static final class Training extends Action {
        final Anchor anchor;int remaining;boolean busy;
        Training(Anchor anchor,int count){this.anchor=anchor;remaining=count;}
        public boolean start(Player p){if(remaining<1||remaining>Native950ProteanBoosts.batchLimit(p)||!anchor.same()||!process(p))return false;animate(p);setActionDelay(p,Native950ProteanBoosts.delay(p,5)-1);return true;}
        public boolean process(Player p){Item held=p.getInventory().getItem(anchor.slot);return remaining>0&&anchor.context()&&p.getSkills().getLevel(Skills.CRAFTING)>=LEVELS[band(p.getSkills().getLevelForXp(Skills.CRAFTING))]&&held!=null&&held.getId()==anchor.id&&held.getAmount()>0&&Native950ItemState.capture(held).isEmpty();}
        public int processWithDelay(Player p){
            if(busy||!process(p))return -1;busy=true;
            try {
                WorldObject portable=Native950PortableCrafter.attuned(p);boolean save=portable!=null&&Native950PortableCrafter.rolls.getAsInt()<(Native950HerbloreSkills11P2.broochOfTheGods(p)?20:10);
                Native950Containers c=Native950Skilling.containers(p);Native950Containers.EquipmentChange change=save?c.prepareStateCheck():c.prepareItemExchange(new int[]{anchor.slot},new int[]{anchor.id},new int[]{1},new Item[0]);
                if(!p.getControlerManager().canDeleteInventoryItem(anchor.id,1)||!process(p)||portable!=Native950PortableCrafter.attuned(p)||change.commit().moved==0)return -1;
                double base=base(p.getSkills().getLevelForXp(Skills.CRAFTING),anchor.id==UNSTABLE);
                p.getSkills().addXp(Skills.CRAFTING,base*(1+Native950CraftingBoosts.outfitPercent(p)/100.0+(portable==null?0:.10))+Native950CraftingPerks.experienceBonus(p,base));
                if(save)p.sendFilteredMessage("The portable crafter saves you a protean hide.");
                remaining--;if(remaining<1)return -1;animate(p);return Native950ProteanBoosts.delay(p,5)-1;
            } finally {busy=false;}
        }
        private void animate(Player p){p.setNextAnimation(new Animation(25459));if(anchor.station!=null)p.faceObject(anchor.station);}
        public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,0);}
    }
}
