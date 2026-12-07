package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/** Solo QBD portal, four artefacts and the separate reward chamber copied into one native scene. */
final class Native950BQueenBlackDragon implements Native950BossModule {
    static final String KEY="queen-black-dragon";
    static final WorldTile HOME=tile(1439,6373),ENTRY=tile(1441,6364),OUTSIDE=new WorldTile(1198,6499,0),VAULT=new WorldTile(1311,6116,0);
    static final int[][] ARTEFACTS={{1441,6367},{1432,6357},{1450,6357},{1441,6357}};
    static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(1428,6356,1455,6381,1);
    // Plane0 holds the visible platform/claw support objects below the combat floor.
    static final Native950BossAreas.Area SCENE=Native950BossAreas.union(ARENA,Native950BossAreas.rect(1428,6356,1455,6381,0));
    final Native950BossInstanceSpec spec;
    final Map<Native950BossInstances.Session,Native950BQueenBlackDragonEncounter> encounters=new IdentityHashMap<>();
    final Map<Player,Long> restartPending=new IdentityHashMap<>();
    Native950BQueenBlackDragon(){
        spec=Native950BossInstanceSpec.builder(KEY).template(Native950Instances.Template.timed(KEY,new WorldTile(33,28,1),
            new Native950Instances.Copy(176,792,8,8,0,0,0,0,0),new Native950Instances.Copy(176,792,8,8,1,0,0,1,0),
            Native950Instances.Copy.extended(160,760,8,8,0,8,0,0,0)))
            .arrival(ENTRY).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(1).timerMaxPlayers(1).practice(true).instanceStruct(30559,-1)
            .entryRefusal(this::entryRefusal).onBuilt(this::build).build();
        Native950BossLairState.register(KEY,70815,16239,v->v==2?70817:v>=0&&v<=3?70816:-1,false,0);
        Native950BQueenBlackDragonEncounter.registerDragonfire();
    }
    public String key(){return KEY;}
    static WorldTile tile(int x,int y){return new WorldTile(x,y,1);}
    /** BOSSAUTH zamorak: Transcript:Summoning portal, "Without 60 Summoning": {{Colour|#87100C|Activating this portal requires a Summoning level of 60 or higher.}} */
    static final String SUMMONING_REFUSAL="<col=87100c>Activating this portal requires a Summoning level of 60 or higher.</col>";
    /** BOSSAUTH zamorak: Transcript:Summoning portal, "Investigate (Grotworm Lair)". */
    static final String INVESTIGATE="You will be sent to the heart of this cave complex - alone. There is no way out other than victory, teleportation, or death. Only those who can endure dangerous encounters (combat level 100 or more) should proceed.";
    private String entryRefusal(Player p){return p.getSkills().getLevel(Skills.SUMMONING)<60?SUMMONING_REFUSAL:null;}
    private void build(Native950BossInstances.Session s){
        Native950BossBattle b=s.open(SCENE,Native950BossRandom.live());b.setManualCredit(true);
        b.setLootPolicy(Native950BQueenBlackDragonRewards.policy());
        Native950BQueenBlackDragonEncounter encounter=new Native950BQueenBlackDragonEncounter(this,b);encounters.put(s,encounter);encounter.build();
    }
    Native950BQueenBlackDragonEncounter encounter(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s==null?null:encounters.get(s);}
    public int[] objectIds(){return new int[]{70776,70777,70778,70779,70780,70781,70782,70783,70784,70785,70786,70787,70790,70792,70793,70794,70795,70796,70797,70798,70799,70812,70813,70814,70815,70816,70817};}
    public int[] itemIds(){return new int[]{24337};}
    boolean at(Player p,WorldObject o,int x,int y,int z){
        WorldTile t=new WorldTile(x,y,z);Native950BossInstances.Session s=Native950BossInstances.of(p);
        if(s!=null&&KEY.equals(s.key()))t=s.instance().tileOf(t);
        return t!=null&&o.getX()==t.getX()&&o.getY()==t.getY()&&o.getPlane()==t.getPlane();
    }
    int artefact(Player p,WorldObject o){for(int i=0;i<4;i++)if(o.getId()>=70776+i*3&&o.getId()<=70778+i*3&&at(p,o,ARTEFACTS[i][0],ARTEFACTS[i][1],1))return i;return -1;}
    public boolean acceptsObject(Player p,WorldObject o,int option){
        if(p==null||o==null||option<1||option>3)return false;int id=o.getId();
        if(id==70812&&at(p,o,1200,6498,0))return true;
        if(id>=70792&&id<=70799&&o.getPlane()==0&&Native950BossInstances.of(p)==null)return option==1;
        Native950BQueenBlackDragonEncounter e=encounter(p);if(e==null)return false;
        if(artefact(p,o)>=0)return option==1;
        if(id==70790&&at(p,o,1439,6365,1))return option==1;
        if((id==70815||id==70816||id==70817)&&at(p,o,1310,6108,0))return option<=2;
        if(id==70813&&at(p,o,1319,6108,0))return option<=2;
        return id==70814&&at(p,o,1310,6117,0)&&option==1;
    }
    public void useObject(Player p,WorldObject o,int option){
        if(!acceptsObject(p,o,option))return;int id=o.getId();
        if(id==70812){if(option==3){if(!Native950BossInstances.rejoin(p,KEY))p.sendMessage("You have no live Queen Black Dragon instance to rejoin.");}else if(option==2)enter(p,false);else prompt(p);return;}
        if(id>=70792&&id<=70799){lair(p,o);return;}
        Native950BQueenBlackDragonEncounter e=encounter(p);int artefact=artefact(p,o);
        if(artefact>=0){e.activate(p,artefact);return;}
        if(!e.complete){p.sendMessage("Restore the enchantment before entering the reward chamber.");return;}
        if(id==70790){p.setNextWorldTile(e.battle.tile(VAULT));p.sendMessage("You descend the stairs that appeared when you defeated the Queen Black Dragon.");return;} // BOSSAUTH zamorak: 910 text (INFERRED)
        if(id==70815||id==70816||id==70817){
            if(option==2){Native950BossRewardContainers.claimAvailable(p,KEY,Native950BossLoot.Destination.BANK);return;}
            Native950BossLairState.set(p,16239,2);
            if(!Native950BossRewardContainers.claimAvailable(p,KEY,Native950BossLoot.Destination.BACKPACK)&&Native950BossRewardContainers.contents(p,KEY).isEmpty())p.sendMessage("The coffer is empty.");return;
        }
        if(id==70814){p.sendMessage("That exit is locked. Use the summoning portal to leave.");return;}
        if(option==2){if(!Native950BossRewardContainers.contents(p,KEY).isEmpty()){p.sendMessage("Collect your coffer rewards before starting another fight.");return;}Native950BossInstances.leave(p);restartPending.put(p,Native950BossClock.now()+10);}
        // BOSSAUTH zamorak: Transcript:Summoning portal "Pass through (rewards chamber)": "Teleport to:" - "Underground portal." (the
        // summoning portal in the Grotworm Lair) / "Surface." (master: "Leave the reward chamber" / "Return to the Grotworm Lair." /
        // "Return to the surface." / "Stay here.").
        else p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Teleport to:","Underground portal.","Surface.");}
            public void run(int face,int component){if(face!=1188)return;end();if(component==OPTION_1)Native950BossInstances.leave(p);else if(component==OPTION_2){Native950BossInstances.leave(p);p.setNextWorldTile(new WorldTile(2988,3234,0));}}public void finish(){}});
    }
    /**
     * DIALOGUE-UI: wiki Instance, "proceed through the dialogue to access the interface (for practice mode)" - the 1591 window
     * (struct 30559, solo); the chat choice is the fallback. BOSSAUTH zamorak: the dialogue is Transcript:Summoning portal's -
     * the description box, then (without 60 Summoning) the red refusal, else "Select an Option": "Proceed." (instance interface)
     * / "Step away from the portal." (master printed a different warning to chat and opened the window at once).
     */
    private void prompt(Player p){
        final WorldTile at=new WorldTile(p);
        p.getDialogueManager().startDialogue(new Dialogue(){int stage;
            public void start(){sendDialogue(INVESTIGATE);}
            public void run(int face,int component){
                if(stage==0){
                    if(p.getSkills().getLevel(Skills.SUMMONING)<60){stage=2;sendDialogue(SUMMONING_REFUSAL);return;}
                    stage=1;sendOptionsDialogue("Select an Option","Proceed.","Step away from the portal.");return;
                }
                end();
                if(stage!=1||face!=1188||component!=OPTION_1||!p.withinDistance(at,3))return;
                proceed(p);
            }
            public void finish(){}});
    }
    private void proceed(Player p){
        if(Native950BossInstanceWindow.open(p,spec,null,settings->{if(Native950Instances.of(p)!=null){p.sendMessage("Leave your current instance first.");return;}Native950BossInstanceUi.start(p,spec,null,settings);}))return;
        p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Queen Black Dragon","Enter the encounter.","Enter practice mode.","Stay outside.");}
            public void run(int face,int component){if(face!=1188)return;end();if(component==OPTION_1||component==OPTION_2)enter(p,component==OPTION_2);}public void finish(){}});}
    void enter(Player p,boolean practice){if(Native950Instances.of(p)!=null){p.sendMessage("Leave your current instance first.");return;}
        Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.practice=practice;Native950BossInstances.create(p,spec,settings);}
    private void lair(Player p,WorldObject o){int x=o.getX(),y=o.getY();WorldTile dest=null;
        switch(o.getId()){
            case 70792:if(x==2988&&y==3236){String refusal=Native950BossQuestGates.refusal(p,192,"enter the Grotworm Lair");if(refusal!=null){p.sendMessage(refusal);return;}dest=new WorldTile(1206,6370,0);}break;
            case 70793:if(x==1207&&y==6370)dest=new WorldTile(2988,3234,0);break;
            case 70794:if(x==1088&&y==6359)dest=new WorldTile(1341,6380,0);break;
            case 70797:if(x==1341&&y==6379)dest=new WorldTile(1089,6359,0);break;
            case 70796:if(x==1341&&y==6487)dest=new WorldTile(1089,6496,0);break;
            case 70798:if(x==1088&&y==6496)dest=new WorldTile(1341,6486,0);break;
            case 70795:if(x==1179&&y==6355){if(p.getSkills().getLevel(Skills.AGILITY)<50){p.sendMessage("You need level 50 Agility to use the shortcut.");return;}dest=new WorldTile(1206,6506,0);}break;
            case 70799:if(x==1207&&y==6506)dest=new WorldTile(1178,6355,0);break;
        }
        if(dest!=null&&Native950BossAreas.floorFree(dest,1))p.setNextWorldTile(dest);else p.sendMessage("That passage cannot be reached from here.");
    }
    public boolean handlesItem(Player p,int id,String option){return id==24337&&"Brandish".equalsIgnoreCase(option);}
    public void useInventory(Player p,int slot,int id,String option){if(!handlesItem(p,id,option))return;Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id)return;
        // BOSSAUTH zamorak: Transcript:Royal crossbow (unforged), "Brandish" - outside an instance, otherwise, and during the extreme
        // breath (wiki "as long as the player has 70 Smithing"; no separate low-level message is transcribed). Master invented
        // "You need level 70 Smithing ..." and "The Queen's flames fuse the parts into a royal crossbow.".
        Native950BQueenBlackDragonEncounter e=encounter(p);
        if(e==null){p.sendMessage("You must be near a source of flames hot enough to forge the crossbow to perform this action.");return;}
        p.sendMessage("You brandish the royal crossbow in front of you.");
        if(!e.forgeWindow(p)||p.getSkills().getLevel(Skills.SMITHING)<70)return;
        p.getInventory().getItems().set(slot,new Item(24338,1));p.getInventory().refresh(slot);p.sendMessage("<col=00ff00>Exposed to the Queen Black Dragon's strong flames, the royal crossbow is now complete!</col>");
    }
    public WorldTile graveTile(Player p){return encounter(p)!=null?new WorldTile(OUTSIDE):null;}
    public WorldTile portalDestination(){return new WorldTile(OUTSIDE);}
    public WorldTile devTile(){return new WorldTile(OUTSIDE);}
    public void worldTick(){encounters.keySet().removeIf(s->s.instance().released());
        for(Map.Entry<Player,Long> entry:new ArrayList<>(restartPending.entrySet())){Player p=entry.getKey();
            if(p.hasFinished()||p.isDead()||Native950BossClock.now()>entry.getValue()){restartPending.remove(p);continue;}
            if(Native950Instances.of(p)==null&&p.getNextWorldTile()==null){restartPending.remove(p);if(p.matches(OUTSIDE))enter(p,false);}
        }
    }
    public void onLogout(Player p){restartPending.remove(p);Native950BQueenBlackDragonEncounter e=encounter(p);
        if(e!=null&&e.complete&&Native950BossLairState.value(p,16239)==2)Native950BossRewardContainers.claimAvailable(p,KEY,Native950BossLoot.Destination.BANK);}
    public void onPlayerDeath(Player p){restartPending.remove(p);}
    public void worldCleared(){encounters.clear();restartPending.clear();}
    public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BQueenBlackDragonRewards.verify();Native950QuestPinFile.verify(Native950BossDataTable.path(KEY,"pins.properties"));}
}
