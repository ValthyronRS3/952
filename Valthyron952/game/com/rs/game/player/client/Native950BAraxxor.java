package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/** Araxyte Hive access, public/private arenas, path objects and per-player corpse access. */
final class Native950BAraxxor implements Native950BossModule {
    static final String KEY="araxxor";
    static final WorldTile OUTSIDE=new WorldTile(4486,6266,1), ENTRY=new WorldTile(4490,6265,1), HOME=new WorldTile(4501,6262,1), GRAVE=new WorldTile(4712,6231,1);
    static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(4490,6244,4602,6282,1);
    final Native950BossInstanceSpec spec;
    final Map<Native950BossBattle,Native950BAraxxorEncounter> fights=new IdentityHashMap<>();
    Native950BAraxxorEncounter publicFight;
    static{try{Native950BossDevCommand.register("araxxorfx",Native950BAraxxorVisuals::command);}catch(IllegalStateException alreadyRegistered){}} // av-araxxor: ;;nxt boss araxxorfx <role>|list
    boolean publicDuo;
    long publicCooldown;
    Native950BAraxxor(){
        Native950BossLairState.register(KEY,91500,23060,v->v==0?91502:v==1?91503:-1,false,0);
        spec=Native950BossInstanceSpec.builder(KEY)
            .template(Native950Instances.Template.timed(KEY,new WorldTile(10,57,1),Native950Instances.Copy.extended(560,776,16,16,1,0,0,1,0)))
            .arrival(ENTRY).exit(OUTSIDE).grave(GRAVE).maxPlayers(2).timerMaxPlayers(2).practice(true).spawnSpeeds(false).instanceStruct(28799,-1)
            .onBuilt(s->start(s.open(ARENA,Native950BossRandom.live()),true))
            .entryRefusal(p->Native950BossRewardContainers.contents(p,KEY).isEmpty()?null:"Claim or discard your previous Araxxi rewards at the webbed entrance first.")
            .onEntered(p->{Native950BossLairState.set(p,23060,1);smell(p);}).build();
    }
    public String key(){return KEY;}
    public int[] objectIds(){return new int[]{91557,91553,91661,91500,91502,91672,91667,91668,91669,91670,91673};}
    public int[] itemIds(){return new int[]{33870,33835};}
    Native950BAraxxorEncounter start(Native950BossBattle b,boolean privateFight){
        Native950BAraxxorEncounter e=new Native950BAraxxorEncounter(this,b,privateFight);fights.put(b,e);b.setState(e);b.setScript(e);
        for(int id:new int[]{19458,19459,19460,19468,19469})b.setAddRewards(id,Native950BossBattle.AddRewards.TASKS_ONLY);
        b.setLootPolicy(Native950BossLoot.Policy.custom((battle,npc,kit)->e.allocateLoot(kit)));
        e.initialise();return e;
    }
    Native950BAraxxorEncounter encounter(Player p){
        Native950BossInstances.Session s=Native950BossInstances.of(p);
        Native950BossBattle b=s!=null&&KEY.equals(s.key())?s.battle():Native950BossBattle.ofMember(p);
        return b==null?null:fights.get(b);
    }
    WorldTile source(Player p,WorldTile t){Native950BAraxxorEncounter e=encounter(p);return e==null||e.battle.instance()==null?new WorldTile(t):Native950BossAreas.sourceOf(e.battle.instance(),t);}
    boolean at(WorldTile t,int x,int y,int z){return t!=null&&t.getX()==x&&t.getY()==y&&t.getPlane()==z;}
    public boolean acceptsObject(Player p,WorldObject o,int op){
        if(p==null||o==null||op<1||op>5)return false;WorldTile t=source(p,o);int id=o.getId();
        if(id==91557)return at(t,3699,3421,0)&&op<=2;
        if(id==91553)return (at(t,4512,6290,1)||at(t,4703,6238,1))&&op==1;
        if(id==91661)return at(t,4507,6286,1)&&op==1;
        if(id==91672)return at(t,3696,3423,0)&&op==1;
        if(id==91500||id==91502)return at(t,4487,6265,1)&&encounter(p)==null;
        Native950BAraxxorEncounter e=encounter(p);if(e==null)return false;
        if(id>=91667&&id<=91669)return op==1&&e.isWeb(o,id-91667);
        if(id==91670)return op==1&&e.path==2&&e.rampBroken&&e.ramp!=null&&e.ramp.live()&&Native950BAraxxorEncounter.same(o,e.ramp.object());
        return id==91673&&e.complete&&op<=2&&e.isCorpse(o);
    }
    public WorldTile approach(Player p,WorldObject o,int op){
        if(!acceptsObject(p,o,op))return null;WorldTile s=source(p,o);int id=o.getId();
        if(id==91500||id==91502)return new WorldTile(OUTSIDE);
        if(id==91661)return new WorldTile(p.getX()<=4508?4506:4511,6289,1);
        Native950BAraxxorEncounter e=encounter(p);if(e!=null&&id>=91667&&id<=91669)return e.tile(new int[]{4506,4511,4511}[id-91667],new int[]{6271,6264,6253}[id-91667]);if(e!=null&&id==91673)return e.tile(4591,6261);
        if(e!=null&&id==91670)return e.tile(4554,6264);
        return null;
    }
    public void useObject(Player p,WorldObject o,int op){
        if(!acceptsObject(p,o,op))return;int id=o.getId();
        if(id==91557){p.setNextWorldTile(op==1?new WorldTile(4512,6289,1):new WorldTile(4703,6237,1));return;}
        if(id==91553){p.setNextWorldTile(new WorldTile(3699,3420,0));return;}
        if(id==91661){p.setNextWorldTile(new WorldTile(p.getX()>4508?4506:4511,6289,1));return;}
        if(id==91672){checkCorpse(p);return;}
        if(id==91500||id==91502){
            if(!Native950BossRewardContainers.contents(p,KEY).isEmpty()){recover(p);return;}
            if(op==1){p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Enter the Araxyte Hive","Public encounter","Private encounter","Practice encounter","Cancel");}public void run(int i,int c){end();if(c==OPTION_1)publicPrompt(p);else if(c==OPTION_2)Native950BossInstanceUi.open(p,spec);else if(c==OPTION_3)practice(p);}public void finish(){}});}
            else if(op==2)publicPrompt(p);else if(op==3)Native950BossInstanceUi.open(p,spec);else if(op==4)Native950BossInstanceUi.joinPrompt(p,KEY);else if(op==5)Native950BossInstances.rejoin(p,KEY);return;
        }
        Native950BAraxxorEncounter e=encounter(p);
        if(id>=91667&&id<=91669)e.burn(p,id-91666);
        else if(id==91670)e.enterPhase3(p);
        else if(id==91673){if(op==2)leave(p);else e.search(p);}
    }
    /** "Practice encounter": DIALOGUE-UI opens the 1591 window with its practice box ticked (a direct practice instance if it cannot be shown). */
    void practice(Player p){
        if(Native950BossInstanceWindow.open(p,spec,null,settings->Native950BossInstanceUi.start(p,spec,null,settings))){Native950BossInstanceWindow.preset(p,false,true);return;}
        Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.practice=true;Native950BossInstances.create(p,spec,settings);
    }
    void recover(Player p){p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Unclaimed Araxxi rewards","Take rewards","Bank rewards","Discard rewards","Cancel");}public void run(int i,int c){end();if(c==OPTION_1)Native950BossRewardContainers.claimAvailable(p,KEY,Native950BossLoot.Destination.BACKPACK);else if(c==OPTION_2)Native950BossRewardContainers.claimAvailable(p,KEY,Native950BossLoot.Destination.BANK);else if(c==OPTION_3)Native950BossRewardContainers.discard(p,KEY);}public void finish(){}});}
    void publicPrompt(Player p){
        if(iron(p)){p.sendMessage(IRONMAN_REFUSAL);return;} // BOSSAUTH araxxor: Ironmen "may only enter an instanced encounter" (Webbed entrance UH 12 Jul 2021; text APPROXIMATED)
        if(publicFight!=null&&!publicFight.battle.closed()&&!publicFight.complete){enterPublic(p,true);return;}
        p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("DO YOU WISH TO FIGHT WITH ONE OTHER PERSON?","Yes, allow a friend.","Enter current encounter.","Cancel");}public void run(int i,int c){end();if(c==OPTION_1||c==OPTION_2)enterPublic(p,c==OPTION_1);}public void finish(){}});
    }
    void enterPublic(Player p,boolean duo){
        if(publicFight!=null&&(publicFight.battle.closed()||publicFight.complete)){publicFight.battle.close();publicFight=null;}
        if(publicFight==null){if(Native950BossClock.now()<publicCooldown){p.sendMessage("The web is slowly edging away and the cavern will be clear to enter shortly.");return;}
            publicDuo=duo;publicFight=start(Native950BossBattle.open(this,bossKey(),null,ARENA,Native950BossRandom.live()),false);
        }else if(!publicDuo||publicFight.battle.roster().members().size()>=2||publicFight.phase>1){p.sendMessage("There is already a fight in progress.");return;}
        publicFight.battle.roster().admit(p);p.setNextWorldTile(ENTRY);Native950BossLairState.set(p,23060,1);
        if(!duo)p.sendMessage("You enter the den. Alone."); // BOSSAUTH araxxor: Transcript:Araxxor "Enter current encounter."
        smell(p);
    }
    // ---- BOSSAUTH araxxor: texts and the hive's daily victim count
    static final String IRONMAN_REFUSAL="Ironman accounts must enter a private encounter.";
    static boolean iron(Player p){return p.isIronMan()||p.isHCIronMan()||p.isNoviceIronMan()||p.isExpertIronMan()||p.isIntermediateIronMan();}
    /** "When the player proceeds into Araxxor's lair with the pheromone" (Araxyte pheromone). */
    static void smell(Player p){if(p!=null&&p.getInventory().containsItem(33870,1))p.sendMessage("Araxxor can smell the pheromone in your inventory...");}
    /** Cocooned corpse "Check" (Cocooned corpse): the corpse's last words name the open paths, by rotation 0 = paths 1+2, 1 = 2+3, 2 = 1+3. */
    static final String[] LAST_WORDS={"\"I died covered in acid and spiders.\"","\"I died in a dark acid pool.\"","\"I died in the dark, covered in spiders.\""};
    static long victimsDay=-1;static int victims;
    static long utcDay(){return Math.floorDiv(Native950BossClock.utcMillis(),86400000L);}
    /** One more player killed in the boss fight "that day" (Araxyte Hive); kept in memory (resets with the world). */
    static void victim(){if(utcDay()!=victimsDay){victimsDay=utcDay();victims=0;}victims++;}
    static int victimsToday(){return utcDay()==victimsDay?victims:0;}
    static void checkCorpse(Player p){
        p.sendMessage("If you were to guess, this looks like the victim number "+victimsToday()+" to whatever lurks in the cave below.");
        p.sendMessage(LAST_WORDS[Native950BossRotations.current(KEY)]);
    }
    void leave(Player p){Native950BAraxxorEncounter e=encounter(p);if(e!=null){e.cleanupPlayer(p);e.closeHud(p);}if(!Native950BossInstances.leave(p))p.setNextWorldTile(OUTSIDE);Native950BossLairState.set(p,23060,0);}
    public void afterMovement(Player p,int x,int y,int plane){Native950BAraxxorEncounter e=encounter(p);if(e!=null)e.moved(p);}
    /** av-araxxor: interface 1515 Dodge-Right/-Left/-Down/-Up (click or arrow key) during the darkness-path charge. */
    public boolean handleButton(Player p,com.rs.network.protocol.modern950.Native950Actions.InterfaceAction a){int d=Native950BAraxxorHud.dodgeDirection(p,a);if(d<0)return false;Native950BAraxxorEncounter e=encounter(p);if(e!=null)e.dodge(p,d);return true;}
    public boolean handlesNpc(Player p,NPC n,int op){return n.getId()==19471&&op==1&&encounter(p)!=null;}
    public void interactNpc(Player p,NPC n,int op){Native950BAraxxorEncounter e=encounter(p);if(e!=null&&handlesNpc(p,n,op))e.lure(n,p);}
    public boolean handlesItem(Player p,int id,String option){return id==33870&&"Release".equalsIgnoreCase(option)||id==33835&&"Inspect".equalsIgnoreCase(option);}
    public void useInventory(Player p,int slot,int id,String option){
        if(!handlesItem(p,id,option))return;
        if(id==33835){Native950BAraxxorRewards.inspectEgg(p,slot);return;}
        if(encounter(p)!=null){p.sendMessage("You cannot release the pheromone inside the main arena.");return;}
        if(Native950BossEnrage.get(p,KEY)==0){p.sendMessage("The araxytes are not enraged at you.");return;}
        if(Native950Skilling.exchangeSlot(p,slot,id,1,new Item[0])){Native950BossEnrage.set(p,KEY,0);p.sendMessage("The Araxytes are no longer enraged at you.");}
    }
    public String logoutRequest(Player p){Native950BAraxxorEncounter e=encounter(p);return e!=null&&!e.complete&&e.phase==1&&e.fight!=null?"Araxxor demands your attention.":null;}
    public void onLogout(Player p){Native950BAraxxorEncounter e=encounter(p);if(e!=null){e.cleanupPlayer(p);e.closeHud(p);}Native950BossLairState.set(p,23060,0);}
    public void onPlayerDeath(Player p){Native950BAraxxorEncounter e=encounter(p);if(e!=null){e.cleanupPlayer(p);victim();}}
    public void onLogin(Player p){Native950BossLairState.set(p,23060,encounter(p)==null?0:1);}
    public WorldTile graveTile(Player p){return encounter(p)==null?null:new WorldTile(GRAVE);}
    public WorldTile portalDestination(){return new WorldTile(3699,3420,0);}
    public WorldTile devTile(){return new WorldTile(OUTSIDE);}
    public void worldTick(){fights.keySet().removeIf(Native950BossBattle::closed);}
    public void worldCleared(){fights.clear();publicFight=null;}
    public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BAraxxorRewards.verify();Native950BAraxxorVisuals.verify();Native950BAraxxorHud.verify();if(!Native950BossAreas.floorFree(HOME,5))throw new IllegalStateException("Araxxor home blocked");}
}
