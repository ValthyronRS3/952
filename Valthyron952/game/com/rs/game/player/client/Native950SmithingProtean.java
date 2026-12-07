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

/** Protean bars at an ordinary anvil; no heat, project, output, respect or skilling-pet event. */
public final class Native950SmithingProtean {
    public static final int BAR=31350,UNSTABLE=56652;
    static final int[] LEVELS={1,10,20,30,40,50,60,70,80,90},XP={65,100,130,165,200,230,265,330,400,530};
    static final int[] DISPLAYS={31351,31352,31353,31354,31355,31356,44703,44704,44705,44706};
    private static Object verified;
    private Native950SmithingProtean() { }
    public static boolean bar(int id){return id==BAR||id==UNSTABLE;}
    static int band(int level){int b=0;for(int i=0;i<LEVELS.length;i++)if(level>=LEVELS[i])b=i;return b;}
    static int display(int id,int level){int b=band(level);return id==BAR?DISPLAYS[b]:56653+b;}
    static double base(int id,int level){return Native950FletchingProtean.unstable(XP[band(level)],id==UNSTABLE);}
    public static synchronized void verify(){
        if(verified!=null&&verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/smithing-proteans-950.properties");
        for(int id:new int[]{BAR,UNSTABLE})for(int level:LEVELS){ItemDefinitions d=ItemDefinitions.getItemDefinitions(display(id,level));
            // Native unstable rune's preview is243; the current Wiki rule and stable230 give253.
            double preview=d.getId()==56658?243:base(id,level);
            if(d.getCSOpcode(2640,-1)!=14||d.getCSOpcode(2645,-1)!=level||d.getCSOpcode(2655,-1)!=id||d.getCSOpcode(2665,-1)!=1||Math.abs(d.getCSOpcode(2697,-1)/10.0-preview)>.001)throw new IllegalStateException("Changed protean Smithing record "+d.getId());
        }verified=Cache.STORE;
    }
    static boolean station(Player p,WorldObject o){return o!=null&&Native950Smithing.stationKind(o)==Native950SmithingAssets.ANVIL&&World.getObjectWithType(o,o.getType())==o&&Native950Smithing.inReach(p,o);}
    static final class Anchor {
        final Player player;final int slot,id;final Item selected,copy;final WorldObject object;final WorldTile tile;final Object controller;final io.netty.channel.Channel channel;
        Anchor(Player p,int slot,WorldObject o){player=p;this.slot=slot;selected=p.getInventory().getItem(slot);copy=Native950ItemState.copy(selected);id=selected.getId();object=o;tile=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
        boolean context(){return Native950ProteanBoosts.live(player)&&player.getRealChannel()==channel&&player.getControlerManager().getControler()==controller&&tile.matches(player)&&station(player,object);}
        boolean same(){return context()&&player.getInventory().getItem(slot)==selected&&Native950ItemState.same(selected,copy);}
    }
    public static boolean open(Player p,WorldObject o,int id){
        if(!Native950ProteanBoosts.live(p)||!bar(id)||!station(p,o))return false;int slot=p.getInventory().items.lookupSlot(id);if(slot<0)return false;Item held=p.getInventory().getItem(slot);if(!Native950ItemState.capture(held).isEmpty())return false;verify();
        Anchor a=new Anchor(p,slot,o);if(!a.same())return false;int display=display(id,p.getSkills().getLevelForXp(Skills.SMITHING));
        Native950Production.Recipe r=new Native950Production.Recipe(Native950Production.name(display),Skills.SMITHING,LEVELS[band(p.getSkills().getLevelForXp(Skills.SMITHING))],0,22143,8,new Item[]{new Item(id)},new Item[0],new int[]{2347});
        p.getInterfaceManager().getNative950ProductionMenu().openChoices("Protean smithing",Collections.singletonList(new Native950ProductionMenu.Choice(r.label,r,display,()->Native950ProteanBoosts.batchLimit(p),count->{if(a.same())p.getActionManager().setAction(new Training(a,r,count));})));return true;
    }
    static boolean carried(Player p,WorldObject o){if(!station(p,o))return false;for(Item held:p.getInventory().items.getItems())if(held!=null&&bar(held.getId()))return open(p,o,held.getId());return false;}
    static int interval(Player p){int delay=Native950ProteanBoosts.delay(p,8);Item tool=Native950InventionSkillDevices.tool(p,Skills.SMITHING);if(Native950InventionSkillDevices.roll(p,tool,Native950InventionPerks.RAPID,.05)){delay--;p.sendFilteredMessage("Your rapid perk speeds up the action process.");}return delay;}
    static final class Training extends Action {
        final Anchor anchor;final Native950Production.Recipe recipe;int remaining;boolean busy;
        Training(Anchor a,Native950Production.Recipe recipe,int count){anchor=a;this.recipe=recipe;remaining=count;}
        public boolean start(Player p){if(remaining<1||remaining>Native950ProteanBoosts.batchLimit(p)||!anchor.same()||!process(p))return false;animate(p);setActionDelay(p,interval(p)-1);return true;}
        public boolean process(Player p){Item held=p.getInventory().getItem(anchor.slot);return remaining>0&&anchor.context()&&held!=null&&held.getId()==anchor.id&&held.getAmount()>0&&Native950ItemState.capture(held).isEmpty()&&recipe.refusal(p)==null;}
        public int processWithDelay(Player p){
            if(busy||!process(p))return -1;busy=true;
            try {
                Item tool=Native950InventionSkillDevices.tool(p,Skills.SMITHING);Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[]{anchor.slot},new int[]{anchor.id},new int[]{1},new Item[0]);
                if(!p.getControlerManager().canDeleteInventoryItem(anchor.id,1)||!process(p)||tool!=Native950InventionSkillDevices.tool(p,Skills.SMITHING)||change.commit().moved==0)return -1;
                double base=base(anchor.id,p.getSkills().getLevelForXp(Skills.SMITHING));Native950ProductionGloves.award(p,Skills.SMITHING,Native950SmithingBoosts.experience(p,base));p.addSmithingActions();
                if(tool!=null){Native950InventionExperience.skilling(p,tool,Skills.SMITHING,base/2);Native950InventionToolPerks.prosper(p,tool,Skills.SMITHING);Native950InventionSkillDevices.charge(p,tool);}
                remaining--;if(remaining<1)return -1;animate(p);return interval(p)-1;
            } finally {busy=false;}
        }
        private void animate(Player p){Item tool=Native950InventionSkillDevices.tool(p,Skills.SMITHING);int animation=tool==null?22143:tool.getId()==39655?30203:30204;p.setNextAnimation(new Animation(animation));p.faceObject(anchor.object);}
        public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,0);}
    }
}
