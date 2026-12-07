package com.rs.game.player.client;
import com.rs.game.Animation;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.game.player.actions.Action;
/**
 * Working unfinished smithing items at an anvil (RS3 wiki Smithing "Heat"/"Experience and progress values", Heat
 * "Progress", Unfinished smithing item). SKILLS11: Begin Project consumes the materials into one 47068 per output
 * ({@link Native950Smithing#beginProjects}); each strike every two ticks works the FIRST unfinished item in the backpack:
 * base 10 progress (11 past the metal's extra-base-progress level) multiplied by x2 / x1.6 / x1.3 / x1 on thirds of the
 * un-bonused heat cap, 10 heat lost, and experience paid in proportion to the progress made. When the item is complete it
 * is replaced by the product and the next unfinished item in the backpack is worked on.
 */
public class Native950SmithingAction extends Action {
    private final Native950Production.Recipe begin;private final int station;private int toBegin;
    /** {@code begin} null resumes the unfinished items already carried; otherwise {@code quantity} new projects are begun first. */
    public Native950SmithingAction(int station,Native950Production.Recipe begin,int quantity){
        if(station!=Native950SmithingAssets.ANVIL&&station!=Native950SmithingAssets.BURIAL_ANVIL&&station!=Native950SmithingSkills15.BARBARIAN||begin!=null&&(quantity<1||quantity>10000))throw new IllegalArgumentException(); // SKILLS15: barbarian anvil
        this.station=station;this.begin=begin;toBegin=begin==null?0:quantity;
    }
    protected boolean environment(Player p){return true;}
    protected com.rs.game.WorldObject achievementStation(){return null;}
    /** The station kind worked here; burial projects may not be worked on an ordinary anvil and vice versa. */
    protected int station(){return station;}
    @Override public boolean start(Player p){
        if(!Native950Production.Recipe.ready(p)||!environment(p))return false;
        Action previous=p.getActionManager().getAction();
        if(begin!=null){if(Native950Smithing.beginProjects(p,begin,toBegin,false,()->environment(p)&&p.getActionManager().getAction()==previous)==0)return false;toBegin=0;}
        Native950SmithingProject project=Native950SmithingProject.of(p,station());
        if(project==null){p.sendMessage("You have no unfinished item to work on at this anvil.");return false;}
        if(!hammer(p,project))return false;
        gauges(p,project);
        // ActionManager counts the returned/!set delay down and works on the following tick, so one less than the cadence.
        setActionDelay(p,Native950SmithingMetals.STRIKE_TICKS-1);return true;
    }
    private static boolean hammer(Player p,Native950SmithingProject project){
        Native950SmithingAssets.Row row=Native950Smithing.row(project.productId);
        if(row!=null&&Native950SmithingArmour.owns(row.id)){String why=Native950SmithingArmour.refusal(p,row.id);if(why!=null){p.sendMessage(why);return false;}}
        if(row==null||row.tool<1||p.getInventory().containsItem(row.tool,1)||Native950Toolbelt.has(p,row.tool)||Native950SmithingHammer.substitutes(p,Skills.SMITHING,row.tool))return row!=null;
        p.sendMessage("You need a hammer in your backpack or tool belt.");return false;
    }
    @Override public boolean process(Player p){
        if(!Native950Production.Recipe.ready(p)||!environment(p))return false;
        Native950SmithingProject project=Native950SmithingProject.of(p,station());
        return project!=null&&hammer(p,project);
    }
    @Override public int processWithDelay(Player p){
        if(!process(p))return -1;
        Native950SmithingProject project=Native950SmithingProject.of(p,station());
        project.refreshCap(p);
        if(Native950LeagueRelics.superheated(p))project.heat=project.maximumHeat;
        int level=Native950SmithingProject.smithing(p);
        // Temporary boosts: "progress will be halved as long as the player's Smithing level is lower than the level
        // required ... completed at half speed without any experiences gained" (Smithing "Temporary boosts").
        boolean under=level<project.level;
        int gain=Native950SmithingMetals.progressPerStrike(project.bar,level,project.heat,project.unbonusedCap(p),
                Native950PrayerForms.superheatsSmithing(p),(project.cape?Native950SmithingBoosts.CAPE_BASE_PROGRESS:0)+Native950SmithingWorkshop.injectorBase(p)); // SKILLS11P2: luminite injector +1 base in the workshop
        if(Native950LeagueRelics.superheated(p))gain*=3; // Triple base progress. Heat is already the maximum, whose band doubles that base.
        int heatLoss=Native950SmithingBoosts.rapidHeatLoss(p,Native950InventionSkillDevices.heatLoss(p,Native950SmithingMetals.HEAT_PER_STRIKE));
        gain=Native950SmithingSkills15Core.expert(p,project,gain); // SKILLS15: amulet of the expert +20% burial progress, before Tinker
        gain=Native950Powerbursts.masterstroke(p,Native950InventionSkillDevices.strike(p,gain)); // BIG8P2 invention: hammer-tron Rapid/Tinker/Careless
        gain=Native950SmithingBoosts.doubleProgress(p,project.bar,gain); // Varrock armour / crystal hammer
        if(under)gain=Math.max(1,gain/2);
        int before=project.progress;project.cape=false;
        Native950AchievementSmithing.strike(p,project,Math.max(0,project.heat-heatLoss));
        Native950SmithingAssets.Row row=Native950Smithing.row(project.productId);
        if(Native950LeagueRelics.masterworkOneAction(p)&&row!=null&&row.masterwork)project.progress=project.required;
        else project.progress=Math.min(project.required,before+gain);
        project.heat=Native950LeagueRelics.superheated(p)?project.maximumHeat:Math.max(0,project.heat-heatLoss); // BIG8P2 invention: Careless heat
        if(project.heat==0)Native950SmithingBoosts.autoheat(p,project);
        project.save(p);Native950SmithingHammer.strike(p);
        if(!under){
            double xp=Native950SmithingProject.xpBetween(project.totalXp,project.required,before,project.progress);
            Native950SmithingAssets.Row shaped=Native950Smithing.row(project.productId);
            if(shaped!=null&&shaped.burial&&Native950LeagueRelics.superheated(p))xp*=4;
            if(xp>0){Native950ProductionGloves.award(p,Skills.SMITHING,Native950SmithingBoosts.experience(p,xp));Native950SkillingPets.experience(p,Skills.SMITHING,xp);}
        }
        p.setNextAnimation(new Animation(22143));gauges(p,project);
        if(project.progress>=project.required){
            if(!finish(p,project))return -1;
            Native950SmithingProject next=Native950SmithingProject.of(p,station());
            if(next==null){stopGauges(p);return -1;}
            gauges(p,next);
        }
        return Native950SmithingMetals.STRIKE_TICKS-1;
    }
    /** Replaces the finished unfinished item with its product (burial products are taken away). */
    private boolean finish(Player p,Native950SmithingProject project){
        Native950SmithingAssets.Row row=Native950Smithing.row(project.productId);
        Native950Containers c=Native950Skilling.containers(p);if(row==null||c==null||!c.ownsInventory(p)||p.getInventory().getItem(project.slot)!=project.item)return false;
        if(!Native950FletchingMasterwork.prepare(p,row.id))return false;
        Item made=new Item(row.id,row.quantity);
        Native950Containers.EquipmentChange change=c.prepareItemExchange(new int[]{project.slot},new int[]{Native950SmithingUnfinished.ID},new int[]{1},row.burial?new Item[0]:new Item[]{made});
        if(change==null||change.result.moved<1||change.commit().moved<1){p.sendMessage("Your backpack cannot hold the finished item.");return false;}
        // Burial equipment "produces experience only ... the item is automatically removed from the inventory".
        if(row.burial)p.sendMessage("The "+Native950Production.name(made.getId()).toLowerCase(java.util.Locale.ROOT)+" is taken away for burial.");
        Native950Urns.fill(p,Skills.SMITHING,Native950Urns.barLevel(row.bar),row.xp); // urns: base XP
        Native950InventionSkillDevices.smithed(p,new Item[]{made},row.xp); // BIG8P2 invention: hammer-tron item XP, Breakdown, Prosper
        Native950FletchingMasterwork.completed(p,row.id);
        Native950TutorialIslandLessons.smithed(p,row.id);
        Native950SmithingMasterwork.completed(p,row); // SKILLS11P2: Aetherium achievement pieces, scroll of efficiency refund
        Native950SmithingWorkshop.completed(p,row); // SKILLS11P2: Artisans' Workshop respect
        Native950SmithingSkills15.completed(p,row); // SKILLS15: Ritual of the Murderbat
        Native950AchievementSmithing.completed(p,project,row);
        Native950AchievementCrafting.smithed(p,achievementStation(),row.id);
        Native950QDoricsTaskI.noteSmithed(p,achievementStation(),row.id);
        Native950QDoricsTaskII.noteSmithed(p,achievementStation(),row.id);
        Native950QDoricsTaskIII.noteSmithed(p,achievementStation(),row.id);
        Native950QDoricsTaskIV.noteSmithed(p,achievementStation(),row.id);
        Native950SmithingBoosts.smithingMaterials(p,row.id);
        Native950FireSpirit.rollSmithing(p);
        return true;
    }
    private void gauges(Player p,Native950SmithingProject project){p.getNextHitBars().removeIf(b->b instanceof Native950SmithingGauge);p.getNextHitBars().add(Native950SmithingGauge.heat(project.heatPercent()));p.getNextHitBars().add(Native950SmithingGauge.progress(project.progressPercent()));}
    private static void stopGauges(Player p){p.getNextHitBars().removeIf(b->b instanceof Native950SmithingGauge);p.getNextHitBars().add(Native950SmithingGauge.removeHeat());p.getNextHitBars().add(Native950SmithingGauge.removeProgress());}
    @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));stopGauges(p);setActionDelay(p,1);}
}
