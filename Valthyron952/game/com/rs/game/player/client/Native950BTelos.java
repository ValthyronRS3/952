package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** Ancient-sigil admission, private solo settings and the real lobby font. */
final class Native950BTelos implements Native950BossModule {
    static final String KEY="telos";
    static final WorldTile OUT=new WorldTile(3199,6961,1), LOBBY=new WorldTile(3821,7048,0), ARRIVAL=new WorldTile(3809,7053,0), GRAVE=new WorldTile(4515,7073,0);
    static final Native950BossAreas.Area ARENA=Native950BossAreas.union(
        Native950BossAreas.rect(3786,7050,3810,7074,0),Native950BossAreas.rect(3850,7050,3874,7074,0),
        Native950BossAreas.rect(3786,6986,3810,7010,0),Native950BossAreas.rect(3852,6989,3890,7027,1));
    final Map<Native950BossBattle,Native950BTelosEncounter> encounters=new IdentityHashMap<>();
    final Map<Player,Long> prompts=new IdentityHashMap<>();
    final Map<Player,Boolean> practicePrompt=new IdentityHashMap<>();
    final Native950BossInstanceSpec spec;
    Native950BTelos(){
        Native950BTelosVisuals.registerPreview(); // BOSSAV av-telos: ;;nxt boss telosfx <role|list>
        Native950BossLairState.register(KEY,103565,32629,v->v==1||v==3?103566:103567,false,0);
        Native950BossLairState.register(KEY,103568,32629,v->v==1?103569:103570,false,0);
        spec=Native950BossInstanceSpec.builder(KEY).template(Native950Instances.Template.timed(KEY,new WorldTile(33,77,0),
            Native950Instances.Copy.extended(472,872,16,16,0,0,0,0,0),Native950Instances.Copy.extended(472,872,16,16,1,0,0,1,0)))
            .arrival(ARRIVAL).exit(LOBBY).grave(GRAVE).maxPlayers(1).timerMaxPlayers(1).practice(true).spawnSpeeds(false).instanceStruct(33621,-1)
            .entryRefusal(Native950BTelosRewards::entryRefusal).onBuilt(s->{Native950BossBattle b=s.open(ARENA,Native950BossRandom.live());Player p=s.members().isEmpty()?null:s.members().get(0);start(b,p);}).build();
    }
    public String key(){return KEY;}
    public int[] objectIds(){return new int[]{103559,103520,103521,103565,103566,103567,103568,103569,103570,103560};}
    public int[] npcIds(){return new int[]{22890,22912,22913,22914,22915,22916,22917};}
    public int[] itemIds(){return new int[]{37615,37616,37617,37618};}
    static int state(Player p,int slot){return Native950BossState.getInt(p,KEY,slot,0);}
    static void state(Player p,int slot,int value){if(!Native950BossState.setInt(p,KEY,slot,0,value))throw new IllegalStateException("Telos progress could not be saved");}
    Native950BTelosEncounter encounter(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?encounters.get(s.battle()):null;}
    void start(Native950BossBattle b,Player p){if(p==null)throw new IllegalStateException("Telos needs its solo owner");Native950BTelosEncounter e=new Native950BTelosEncounter(this,b,p,Native950BossEnrage.get(p,KEY));encounters.put(b,e);b.setState(e);b.setScript(e);b.setManualCredit(true);b.setRecordTime(e.enrage>=100);for(int id:new int[]{22905,22906,22907,22918,22919})b.setAddRewards(id,Native950BossBattle.AddRewards.NONE);b.setLootPolicy(Native950BossLoot.Policy.custom((bb,n,k)->Native950BTelosRewards.won(e,k)));e.initialise();}
    WorldTile source(Player p,WorldTile t){Native950BTelosEncounter e=encounter(p);return e==null?new WorldTile(t):e.source(t);}
    static boolean at(WorldTile t,int x,int y,int z){return t!=null&&t.getX()==x&&t.getY()==y&&t.getPlane()==z;}
    public boolean acceptsObject(Player p,WorldObject o,int op){if(p==null||o==null||op<1||op>4)return false;WorldTile s=source(p,o);switch(o.getId()){
        case 103559:return op<=2&&at(o,3199,6962,1);case 103520:return op==1&&at(o,3820,7045,0);case 103521:return at(o,3813,7053,0);
        case 103565:case 103566:case 103567:return op==1&&at(o,3818,7055,0);case 103560:return op==1&&at(o,4515,7075,0);
        case 103568:case 103569:case 103570:Native950BTelosEncounter e=encounter(p);return op<=2&&e!=null&&e.complete&&e.exit!=null&&Native950BTheMagister.same(e.exit.object(),o);default:return false;}}
    public WorldTile approach(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op))return null;if(o.getId()==103559)return OUT;if(o.getId()==103568||o.getId()==103569||o.getId()==103570){Native950BTelosEncounter e=encounter(p);return e==null?null:e.tile(3870,6998,1);}if(o.getId()==103521)return new WorldTile(3814,7053,0);return null;}
    public void useObject(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op))return;int id=o.getId();if(id==103559){if(op==2){p.setNextWorldTile(GRAVE);return;}if(state(p,0)==0){if(!p.getInventory().containsItem(37614,1)){p.sendMessage("The entrance is sealed. Assemble an ancient sigil from all four generals and bring it here.");return;}Native950BossState.Prepared save=Native950BossState.prepare(p,KEY,0,java.nio.ByteBuffer.allocate(4).putInt(1).array());if(!Native950Skilling.exchange(p,new Item[]{new Item(37614)},new Item[0]))return;save.next.commit(p);}p.setNextWorldTile(LOBBY);return;}
        if(id==103520||id==103560){p.setNextWorldTile(OUT);return;}if(id==103521){if(op==1)menu(p);else if(op==2)enter(p,state(p,1),false);else if(op==3){state(p,2,state(p,2)==0?1:0);p.sendMessage(state(p,2)==1?"Colourblind preference saved.":"Default stream colour preference saved.");}else Native950BossInstances.rejoin(p,KEY);return;}
        if(id==103565||id==103566||id==103567){Native950BTelosRewards.open(p);return;}if(op==1&&id!=103570)Native950BTelosRewards.open(p);else leave(p);
    }
    void menu(Player p){p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Telos, the Warden", "Continue current challenge ("+Native950BossEnrage.get(p,KEY)+"%)","Choose custom enrage","Practice at custom enrage","Rejoin last instance","Cancel");}public void run(int i,int c){end();if(c==OPTION_1)enter(p,Native950BossEnrage.get(p,KEY),false);else if(c==OPTION_2||c==OPTION_3)prompt(p,c==OPTION_3);else if(c==OPTION_4)Native950BossInstances.rejoin(p,KEY);}public void finish(){}});}
    void prompt(Player p,boolean practice){if(p.getRealChannel()==null)return;prompts.put(p,Native950BossClock.now());practicePrompt.put(p,practice);p.getRealChannel().write(Native950Packets.openSub(1477,750,1418,true));p.getRealChannel().write(Native950Packets.openSub(1418,2,1469,true));p.getInterfaceManager().registerNativeOpen(1418,1477,750);p.getInterfaceManager().registerNativeOpen(1469,1418,2);p.getRealChannel().write(Native950Packets.hideInterface(1477,748,false));p.getRealChannel().write(Native950Packets.runClientScript(110,"Enter Telos enrage (0 to 4000):"));}
    public boolean text(Player p,Native950Actions.StringDialogueAction a){Long opened=prompts.remove(p);if(opened==null)return false;boolean practice=Boolean.TRUE.equals(practicePrompt.remove(p));boolean live=a!=null&&!a.isNameDialogue()&&Native950BossClock.now()-opened<=200&&p.getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2);if(p.getRealChannel()!=null){p.getRealChannel().write(Native950Packets.runClientScript(1548,9));p.getRealChannel().write(Native950Packets.closeSub(1418,2));p.getRealChannel().write(Native950Packets.closeSub(1477,750));p.getRealChannel().write(Native950Packets.hideInterface(1477,748,true));p.getRealChannel().write(Native950Packets.runClientScript(1364));}p.getInterfaceManager().unregisterNativeOpen(1469);p.getInterfaceManager().unregisterNativeOpen(1418);if(!live)return true;try{int value=Integer.parseInt(a.text().trim());if(value<0||value>4000)throw new NumberFormatException();state(p,1,value);enter(p,value,practice);}catch(NumberFormatException bad){p.sendMessage("Choose an enrage from 0 to 4000.");}return true;}
    static Native950BTelosEncounter of(Player p){Native950BossModule m=Native950BossRegistry.module(KEY);return m instanceof Native950BTelos?((Native950BTelos)m).encounter(p):null;}
    void start(Player p,int enrage,boolean practice){Native950BTelosEncounter old=encounter(p);if(old!=null){if(!old.complete){p.sendMessage("Finish this encounter first.");return;}leave(p);}enter(p,enrage,practice);}
    void enter(Player p,int enrage,boolean practice){String refusal=Native950BTelosRewards.entryRefusal(p);if(refusal!=null){p.sendMessage(refusal);return;}if(enrage<0||enrage>4000)return;if(Native950BossEnrage.streak(p,KEY)>0&&enrage!=Native950BossEnrage.get(p,KEY)){p.sendMessage("Claim or reset your current streak before choosing another enrage.");return;}Native950BossEnrage.set(p,KEY,enrage);Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.practice=practice;Native950BossInstances.create(p,spec,settings);}
    public boolean handlesItem(Player p,int id,String op){return id>=37615&&id<=37618&&"Assemble".equalsIgnoreCase(op);}
    public void useInventory(Player p,int slot,int id,String op){if(!handlesItem(p,id,op))return;Item[] parts={new Item(37615),new Item(37616),new Item(37617),new Item(37618)};for(Item part:parts)if(!p.getInventory().containsItem(part.getId(),1)){p.sendMessage("You need all four ancient sigil pieces.");return;}Native950Skilling.exchange(p,parts,new Item[]{new Item(37614)});}
    public boolean handlesPair(Player p,int a,int b){return a!=b&&a>=37615&&a<=37618&&b>=37615&&b<=37618;}
    public boolean combine(Player p,int sa,int a,int sb,int b){if(!handlesPair(p,a,b))return false;useInventory(p,sa,a,"Assemble");return true;}
    public boolean handlesNpc(Player p,NPC n,int op){if(n.getId()==22890)return n.getPlane()==1&&Math.abs(n.getX()-3198)<=2&&Math.abs(n.getY()-6961)<=3&&(op==1||op==3||op==4); /* BOSSAUTH telos: Sybil's wiki pin 3198,6961 is a blocked tile on plane 1 (cache clipping), so a placement beside it (3199-3200,6958-6961) is hers too */Native950BTelosEncounter e=encounter(p);return op==1&&e!=null&&e.mechanics.ownsFont(n);}
    public void interactNpc(Player p,NPC n,int op){if(!handlesNpc(p,n,op))return;if(n.getId()==22890){Native950BTelosSybil.open(p,op==3?Native950BTelosSybil.Mode.RESET:op==4?Native950BTelosSybil.Mode.CLAIM:Native950BTelosSybil.Mode.TALK);} /* BOSSAUTH telos: Sybil's Talk-to / Reset enrage / Claim loot follow Transcript:Soothsayer Sybil (Claim loot is bugged on RS3: "You have no items to claim.") */else encounter(p).mechanics.useFont(n);}
    public boolean handleButton(Player p,Native950Actions.InterfaceAction a){return Native950BTelosRewards.handleButton(p,a);}
    void leave(Player p){Native950BTelosEncounter e=encounter(p);Native950BossInstances.leave(p);if(e!=null)e.battle.close();Native950BTelosRewards.refresh(p);}
    public void afterMovement(Player p,int x,int y,int z){Native950BTelosEncounter e=encounter(p);if(e!=null)e.tryWake();}
    // BOSSAUTH telos: teleports stay blocked after the kill until the trove is claimed or continued - "attempting to do so beforehand will prompt the Trove of Telos interface to appear" (wiki Telos, Drop mechanics). The red text is the wiki's (Telos, Strategies); no separate post-kill text is published, so the same refusal is reused (APPROXIMATED).
    public String teleportRefusal(Player p,WorldTile to){Native950BTelosEncounter e=encounter(p);if(e==null||e.complete&&Native950BTelosRewards.meta(p).status!=Native950BTelosRewards.OPEN)return null;if(e.complete&&p.getInterfaceManager().getInterfaceParentId(Native950BTelosRewards.FACE)!=((1477<<16)|736))Native950BTelosRewards.open(p);return "<col=ff0000>A magical force prevents your teleport!";}
    public void onPlayerDeath(Player p){Native950BTelosEncounter e=encounter(p);if(e!=null)e.playerDied(e.fight,p);}
    public void onLogout(Player p){prompts.remove(p);practicePrompt.remove(p);Native950BTelosEncounter e=encounter(p);if(e!=null)e.mechanics.clearPlayer();}
    public void onLogin(Player p){Native950BTelosRewards.refresh(p);}
    public void worldTick(){encounters.keySet().removeIf(Native950BossBattle::closed);}
    public void worldCleared(){encounters.clear();prompts.clear();practicePrompt.clear();}
    public WorldTile graveTile(Player p){return encounter(p)==null?null:GRAVE;}
    public WorldTile portalDestination(){return OUT;}public WorldTile devTile(){return OUT;}
    public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BTelosVisuals.verify();} // BOSSAV av-telos: every wired role is allow-listed
}
