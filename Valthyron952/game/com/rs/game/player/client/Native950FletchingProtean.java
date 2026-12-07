package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.actions.firemaking.Firemaking;
import java.util.ArrayList;
import java.util.List;

/** XP-only recipes authored by native enum9884, using the RS3 Wiki protean level table. */
public final class Native950FletchingProtean {
    public static final int LOGS=34528, UNSTABLE=56649;
    static final int[] LEVELS={1,10,20,25,35,40,50,55,65,70,80,85,90,95};
    static final double[] XP={18,37,61,92,111,138,167,194,225,250,278,305,337,388};
    private Native950FletchingProtean() { }
    public static boolean logs(int id){return id==LOGS||id==UNSTABLE;}
    public static boolean handles(int id,String option){return logs(id)&&"Craft".equalsIgnoreCase(option);}
    static double unstable(double base,boolean unstable){return unstable?Math.floor(base*11+1e-7)/10:base;}
    static double experience(int level,boolean unstable,boolean hybrid){int band=0;for(int i=0;i<LEVELS.length;i++)if(level>=LEVELS[i])band=i;double xp=unstable(XP[band],unstable);return hybrid?Math.floor(xp*5+1e-7)/10:xp;}
    static double fireExperience(int level,boolean unstable){return Math.floor(unstable(Native950ProteanLogs.lineExperience(level),unstable)*5+1e-7)/10;}
    static Native950Production.Recipe recipe(int id,boolean hybrid){return new Native950Production.Recipe(hybrid?"Fletch & burn protean logs":"Fletch protean logs",Skills.FLETCHING,1,0,id==UNSTABLE?(hybrid?35806:35807):(hybrid?26267:26269),8,new Item[]{new Item(id)},new Item[0],hybrid?new int[]{946,590}:new int[]{946});}
    /** Workbench training keeps the exact live station; a portable additionally requires its existing attunement. */
    static boolean stationCurrent(Player p,WorldObject station){
        return station==null||Native950PortableFletcher.attuned(p)==station
                ||Native950FletchingProjects.reachable(p,station)&&com.rs.game.World.getObjectWithType(station,station.getType())==station;
    }
    public static boolean open(Player p,int slot,WorldObject station){
        if(!Native950ProteanBoosts.live(p)||slot<0||slot>=28||!stationCurrent(p,station))return false;Item selected=p.getInventory().getItem(slot);if(selected==null||!logs(selected.getId())||!Native950ItemState.capture(selected).isEmpty())return false;
        Native950QuestPinFile.verify("/native950/protean-950.properties");Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;
        final Item copy=Native950ItemState.copy(selected);final WorldTile tile=new WorldTile(p);final Object controller=p.getControlerManager().getControler();final io.netty.channel.Channel owner=p.getRealChannel();
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(int mode=0;mode<2;mode++){
            final boolean hybrid=mode==1;Native950Production.Recipe r=recipe(selected.getId(),hybrid);int display=selected.getId()==LOGS?(hybrid?34531:34529):(hybrid?56651:56650);
            choices.add(new Native950ProductionMenu.Choice(r.label,r,display,()->Native950ProteanBoosts.batchLimit(p),count->{
                if(!Native950ProteanBoosts.live(p)||p.getRealChannel()!=owner||p.getControlerManager().getControler()!=controller||!tile.matches(p)||p.getInventory().getItem(slot)!=selected||!Native950ItemState.same(selected,copy)||!stationCurrent(p,station))return;
                p.getActionManager().setAction(new Training(p,slot,r,count,hybrid,station));
            }));
        }
        menu.openChoices("Protean logs",choices);return true;
    }
    static double outfit(Player p){int pieces=0;for(int[] row:new int[][]{{0,36899},{4,36898},{7,36897},{9,36896},{10,36895}}){Item item=p.getEquipment().getItem(row[0]);if(item!=null&&item.getId()==row[1])pieces++;}return (pieces+(pieces==5?1:0))*.01;}
    static final class Training extends Action {
        final int slot,id;final Native950Production.Recipe recipe;final boolean hybrid;final WorldTile tile;final Object controller;final io.netty.channel.Channel owner;final WorldObject station;
        int remaining;boolean busy;
        Training(Player p,int slot,Native950Production.Recipe r,int count,boolean hybrid,WorldObject station){this.slot=slot;id=r.consumed()[0].getId();recipe=r;remaining=count;this.hybrid=hybrid;this.station=station;tile=new WorldTile(p);controller=p.getControlerManager().getControler();owner=p.getRealChannel();}
        public boolean start(Player p){if(remaining<1||remaining>Native950ProteanBoosts.batchLimit(p)||!process(p))return false;animate(p);setActionDelay(p,Native950ProteanBoosts.delay(p,8)-1);return true;}
        public boolean process(Player p){Item item=p.getInventory().getItem(slot);return remaining>0&&Native950ProteanBoosts.live(p)&&p.getRealChannel()==owner&&p.getControlerManager().getControler()==controller&&tile.matches(p)&&item!=null&&item.getId()==id&&recipe.refusal(p)==null&&stationCurrent(p,station);}
        public int processWithDelay(Player p){
            if(busy||!process(p))return -1;busy=true;
            try {
                WorldObject portable=Native950PortableFletcher.attuned(p);boolean workroom=Native950ConstructionFortBenefits.inWorkroom(p);int tier=workroom?Native950ConstructionFortBenefits.tier(p,"ranger"):0;
                boolean save=portable!=null&&Native950PortableFletcher.rolls.getAsInt()<(Native950HerbloreSkills11P2.broochOfTheGods(p)?20:10);
                boolean fortSave=tier>0&&Native950ConstructionFortBenefits.random.getAsDouble()<.02;save|=fortSave;
                Native950Containers c=Native950Skilling.containers(p);Native950Containers.EquipmentChange change=save?c.prepareStateCheck():c.prepareItemExchange(new int[]{slot},new int[]{id},new int[]{1},new Item[0]);
                if(!p.getControlerManager().canDeleteInventoryItem(id,1)||!process(p)||portable!=Native950PortableFletcher.attuned(p)||workroom!=Native950ConstructionFortBenefits.inWorkroom(p)||tier!=(workroom?Native950ConstructionFortBenefits.tier(p,"ranger"):0)||change.commit().moved==0)return -1;
                double base=experience(p.getSkills().getLevelForXp(Skills.FLETCHING),id==UNSTABLE,hybrid);
                double boosted=base*(1+Native950FletchingSkills15.passiveBonus(p)+(portable!=null?.10:0)+(tier>=3?.05:0)); // SKILLS15 fletching: outfit + Amulet of Offerings ("any Crafting and Fletching experience"); unstable logs play 35806/35807 (cache: unstable protean logs held)
                p.getSkills().addXp(Skills.FLETCHING,boosted);p.addItemsFletched();
                if(hybrid){p.getSkills().addXp(Skills.FIREMAKING,Firemaking.increasedExperience(p,fireExperience(p.getSkills().getLevelForXp(Skills.FIREMAKING),id==UNSTABLE)));Native950FiremakingBoosts.spendBrawlingCharge(p);p.addLogsBurned();}
                if(save)p.sendFilteredMessage(fortSave?"The workroom's tools let you save your protean log.":"The portable fletcher saves you a protean log.");
                remaining--;if(remaining<1)return -1;animate(p);return Native950ProteanBoosts.delay(p,8)-1;
            } finally {busy=false;}
        }
        private void animate(Player p){p.setNextAnimation(new Animation(recipe.animation));if(hybrid)p.setNextGraphics(new Graphics(5460));}
        public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,0);}
    }
}
