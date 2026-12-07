package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Four 25,000-LP pools; final artefact completes the encounter without killing the Queen. */
final class Native950BQueenBlackDragonEncounter implements Native950BossEncounter,Native950BossBattle.Script {
    static final String KEY=Native950BQueenBlackDragon.KEY;
    final Native950BQueenBlackDragon module;final Native950BossBattle battle;
    final Native950BossAreas.Area combatArea;
    final Native950BossAttacks attacks=Native950BossAttacks.load(KEY);
    final Native950BossObjects.Handle[] artefacts=new Native950BossObjects.Handle[4];
    final List<Wall> walls=new ArrayList<>();final List<Cloud> clouds=new ArrayList<>();
    final List<Native950BossAttack> heldHits=new ArrayList<>();final Set<Long> blockedWater=new HashSet<>();
    final Map<Player,Long> waterSince=new IdentityHashMap<>();
    NPC queen,caster;Native950BossFight fight;Native950BossObjects.Handle platform,westClaw,eastClaw,stairs;
    Native950AchievementQbd.Trace achievement=new Native950AchievementQbd.Trace();
    int phase=1,form=15454,worms,cycle,stopLine;boolean unguarded,complete,siphon;
    long wakeAt,nextAttack,breathAt,formUntil,nextWorm,extremeStart=-100,stopStart=-1,stopUntil=-1,stopCharge=-1;
    Native950BQueenBlackDragonEncounter(Native950BQueenBlackDragon m,Native950BossBattle b){module=m;battle=b;combatArea=Native950BQueenBlackDragon.ARENA.mapped(b.instance());}
    public Native950BossAreas.Area arena(Native950BossFight f){return combatArea;}
    void build(){
        queen=battle.spawn(15454,Native950BQueenBlackDragon.HOME,Native950BossProfiles.derive(KEY,15454,new Native950BossProfiles.Scale().lifePoints(25000)),this);
        fight=battle.fight(queen);battle.setScript(this);wakeAt=Native950BossClock.now()+12;nextAttack=wakeAt;hud();
        for(int i=0;i<4;i++)artefacts[i]=battle.placeObject(70776+i*3,10,0,Native950BQueenBlackDragon.tile(Native950BQueenBlackDragon.ARTEFACTS[i][0],Native950BQueenBlackDragon.ARTEFACTS[i][1]),0);
        platform=battle.placeObject(70842,10,0,new WorldTile(1432,6357,0),0);
        westClaw=battle.placeObject(70822,10,0,new WorldTile(1429,6371,0),0);
        eastClaw=battle.placeObject(70818,10,0,new WorldTile(1447,6371,0),0);
        blockWater();fight.setUntargetable(true);fight.animate(16714);
    }
    public void attached(Native950BossFight f){fight=f;f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(KEY,15454));}
    public boolean allowsBlockedHome(){return true;}
    public boolean move(Native950BossFight f){if(f.target()!=null)f.face(f.target());return true;}
    public boolean tick(Native950BossFight f){return false;}
    public boolean wantsIdleTicks(Native950BossFight f){return true;}
    void hud(){Native950BossHud.track(battle,queen,4912,false);Native950BossHud.phase(battle,phase-1);Native950BossHud.lifeSource(battle,()->complete?0:(4-phase)*25000+(unguarded?0:fight.lifePoints()),()->100000);}
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){
        if(complete||unguarded||f.now()<wakeAt){hit.setLifePoints(0);return;}
        Native950AchievementQbd.incoming(this,hit);
        if(form==15506)hit.setLifePoints(hit.lifePoints()*(hit.style()==2?.75:1.25));
        else if(form==15507)hit.setLifePoints(hit.lifePoints()*(hit.style()==2?1.25:.75));
    }
    public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){
        if(!unguarded&&!complete){unguarded=true;siphon=false;worms=0;nextWorm=f.now()+10;f.setUntargetable(true);f.setInvulnerable(true);
            artefacts[phase-1].replace(70777+(phase-1)*3);if(phase>1)platform.replace(70842+phase*2-2);
            // BOSSAUTH zamorak: no wiki/transcript line; the 910 encounter's own text (legacy QueenBlackDragon.sendDeath, INFERRED)
            // replaces master's invented "The Queen is weakened. Activate the unguarded dragonkin artefact!".
            for(Player p:battle.roster().members())p.sendMessage("The Queen Black Dragon's concentration wavers; the "+UNGUARDED[phase-1]+" artefact is now unguarded.");}
        return 10;
    }
    void activate(Player p,int index){
        if(complete||index!=phase-1||!unguarded){p.sendMessage("The Queen's enchantment still protects this artefact.");return;}
        artefacts[index].replace(70778+index*3);
        if(phase==4){finish(p);return;}
        phase++;battle.setPhase(phase);unguarded=false;worms=0;siphon=false;fight.setInvulnerable(false);fight.setUntargetable(false);queen.setHitpoints(2500);Native950BossHud.phase(battle,phase-1);
        unlockPlatforms();platform.replace(70842+(phase-1)*2-1);nextAttack=fight.now()+20;fight.setNextAttack(20);fight.animate(16748);
        
        // BOSSAUTH zamorak: master's invented "The artefact restores part of the enchantment. A magical platform appears." removed (no source).
    }
    void finish(Player p){
        if(complete)return;complete=true;unguarded=false;battle.creditKill(queen,p);clearHazards();killAdds();Native950BossHud.untrack(battle,queen);
        fight.setUntargetable(true);fight.setInvulnerable(true);fight.animate(16742);Native950BossPresentation.transform(queen,15509,battle);
        platform.replace(70849);stairs=battle.placeObject(70790,10,0,Native950BQueenBlackDragon.tile(1439,6365),0);
        battle.placeObject(70775,10,0,new WorldTile(1439,6365,0),0);
        Native950BossLairState.set(p,16239,0);p.sendMessage("<col=33ffff>The enchantment is restored! Queen Black Dragon falls back into her cursed slumber.</col>"); // BOSSAUTH zamorak: 910 text (INFERRED), was invented
    }
    Player player(){for(Player p:battle.roster().members())if(!p.isDead()&&!p.hasFinished()&&combatArea.contains(p))return p;return null;}
    public void tick(Native950BossBattle ignored){
        if(complete||fight==null)return;Player p=player();if(p==null)return;long now=fight.now();
        if(now<wakeAt)return;if(!unguarded&&fight.untargetable())fight.setUntargetable(false);
        if(form!=15454&&now>=formUntil)transform(15454);
        Native950AchievementQbd.equipment(this,p);
        tickTimeStop(p);if(p.isDead()||player()!=p)return;tickExtreme(p);if(p.isDead()||player()!=p)return;tickWalls(p);if(p.isDead()||player()!=p)return;
        if(!frozen()){tickClouds(p);if(p.isDead()||player()!=p)return;tickPlatform(p);if(p.isDead()||player()!=p)return;}
        if(unguarded){
            if(now>=nextWorm){nextWorm=now+(worms<11?10:4);if(worms++<11)worm(p);else{p.sendMessage("The power of the unprotected artefact leaks out and damages you!");hit(p,attacks.attack("Convulsion"));}}return;
        }
        if(siphon)for(NPC n:battle.npcs())if(n.getId()==15510&&!n.isDead()&&n!=caster){fight.graphic(n,3148);fight.damageNpc(n,100,Hit.HitLook.REGULAR_DAMAGE);fight.heal(200);}
        if(now<nextAttack)return;nextAttack=now+6;fight.setNextAttack(6);cycle++;
        int choice=fight.random().between(0,9);
        if(choice==0){firewall(p);return;}
        if(choice==1&&now>=breathAt){breathAt=now+17;fight.animate(16721);fight.graphic(3143);hit(p,fire("Dragonfire","QBD_BREATH"));return;}
        if(choice==2&&phase>=2){souls(p);return;}
        // A form lasts its full minute (Strategies); the roll only starts one from her normal form.
        if(choice==3&&phase>=3&&form==15454){transform(fight.random().chance(.5)?15506:15507);return;}
        if(choice==4&&phase>=3&&hasSoul()&&!siphon){siphon=true;p.sendMessage("The Queen Black Dragon starts to siphon the energy of her mages.");return;}
        if(choice==5&&phase==4&&now>extremeStart+12){extreme(p);return;}
        if(choice==6&&phase==4&&stopCharge<0&&!frozen()){startTimeStop(p);return;}
        if(source(p).getY()>=6369){fight.animate(16717);hit(p,attacks.attack("Bite"));}
        else{fight.animate(16720);hit(p,attacks.attack("Swipe"));}
    }
    boolean frozen(){return stopUntil>fight.now();}
    void hit(Player p,Native950BossAttack attack){if(frozen())heldHits.add(attack);else fight.hit(p,attack);}
    private Native950BossAttack fire(String attack,String tier){return fire(attack,tier,null);}
    private Native950BossAttack fire(String attack,String tier,java.util.function.Consumer<Native950BossFight.Landing> landed){Native950BossAttack base=attacks.attack(attack);Native950BossAttack.Builder builder=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name(attack).range(base.minLifePoints(),base.maxLifePoints()).accuracy(Native950BossAttack.Accuracy.ALWAYS).prayer(0).deflectable(false).dragonfire(tier);if(landed!=null)builder.onLand(landed);return builder.build();}
    // Full form profiles describe 100,000 LP; changing form must preserve this 25,000 LP phase pool.
    void transform(int id){int hp=queen.getHitpoints();form=id;formUntil=fight.now()+100;fight.transform(id,true);fight.setProfile(Native950BossProfiles.derive(KEY,id,new Native950BossProfiles.Scale().lifePoints(25000)),false);queen.setHitpoints(Math.min(hp,queen.getMaxHitpoints()));
        westClaw.replace(id==15506?70823:id==15507?70824:70822);eastClaw.replace(id==15506?70819:id==15507?70820:70818);
        Player p=player();if(p!=null)if(id!=15454)p.sendMessage(id==15506?"<col=75a3ba>The Queen Black Dragon takes on the consistency of crystal; she is more resistant to magic, but weaker to physical damage.</col>":"<col=69a345>The Queen Black Dragon hardens her carapace; she is more resistant to physical damage, but more vulnerable to magic.</col>");}
    // BOSSAUTH zamorak: chat colours from Queen Black Dragon/Strategies rev 37107887 (RSFont colours): fire wall #f30, souls #90c,
    // crystal #75A3BA, carapace #69A345, extreme breath #b56d00.
    void firewall(Player p){fight.animate(16746);p.sendMessage("<col=ff3300>The Queen Black Dragon takes a huge breath.</col>");
        Native950AchievementQbd.Volley volley=new Native950AchievementQbd.Volley(Math.min(3,phase));achievement.volleys.add(volley);
        int last=-1;for(int count=0;count<Math.min(3,phase);count++){if(gapBag.isEmpty())gapBag.addAll(Arrays.asList(1436,1440,1446));List<Integer> choices=new ArrayList<>(gapBag);if(choices.size()>1)choices.remove(Integer.valueOf(last));int gap=choices.get(fight.random().between(0,choices.size()-1));gapBag.remove(Integer.valueOf(gap));last=gap;walls.add(new Wall(gap,fight.now()+2+count*7,volley));}}
    /** Strategies: a gap is not repeated until the other two have been used, across volleys as well as within one. */
    final List<Integer> gapBag=new ArrayList<>();
    private void tickWalls(Player p){WorldTile source=source(p);
        for(Wall wall:new ArrayList<>(walls)){long age=fight.now()-wall.start;if(age<0)continue;int y=6373-(int)age;if(y<6356){walls.remove(wall);wall.volley.ended++;continue;}
            for(int x=1432;x<=1450;x++)if(x!=wall.gap)fight.tileGraphic(battle.tile(Native950BQueenBlackDragon.tile(x,y)),x<wall.gap?3158:3160);
            if(source.getX()!=wall.gap&&(source.getY()==y||source.getY()==y+1)&&source.getX()>=1432&&source.getX()<=1450){
                wall.pending++;
                hit(p,fire("Firewall","QBD_WALL",landing->{wall.pending--;if(landing.result().lifePoints()>0)wall.damaged=true;if(landing.result().applied()&&!landing.result().missed())achievement.firewallHit=true;}));
            }}
        Native950AchievementQbd.waves(this,p);
    }
    void extreme(Player p){extremeStart=fight.now();fight.animate(16745);fight.graphic(3152);p.sendMessage("<col=b56d00>The Queen Black Dragon gathers her strength to breathe extremely hot flames.</col>");}
    private void tickExtreme(Player p){long age=fight.now()-extremeStart;if(age>=4&&age<=6){boolean centre=centre(p);hit(p,fire(centre?"Extreme centre":"Extreme edge",centre?"QBD_EXTREME_CENTRE":"QBD_EXTREME_EDGE"));}}
    // BOSSAUTH zamorak: Strategies rev 37107887 (Extreme dragon breath): "Standing in the middle (the first artefact) and the two
    // columns of tiles on either side of the actual platform will deal increased damage" - the artefact column 1441 and two
    // columns either side (1439..1443) on the actual platform (y 6364+); master used nine columns (1437..1445). attacks.tsv const rows.
    boolean centre(Player p){WorldTile t=source(p);return t.getX()>=attacks.constant("extremeCentreWest")&&t.getX()<=attacks.constant("extremeCentreEast")&&t.getY()>=attacks.constant("platformSouth");}
    boolean forgeWindow(Player p){long age=fight.now()-extremeStart;return !complete&&phase==4&&age>=4&&age<=6&&centre(p);}
    void souls(Player p){siphon=false;int[][] offsets=phase==2?new int[][]{{-1,0}}:phase==3?new int[][]{{-1,0},{1,0}}:new int[][]{{-1,-1},{1,-1},{-1,1},{1,1}};
        p.sendMessage("<col=9900cc>The Queen Black Dragon summons "+(phase==2?"one":"several")+" of her captive, tortured souls.</col>");
        WorldTile anchor=source(p);if(anchor.getY()<6364)anchor=Native950BQueenBlackDragon.tile(1441,6367);
        List<NPC> living=new ArrayList<>();for(NPC n:battle.npcs())if(n.getId()==15510&&!n.isDead()&&!n.hasFinished())living.add(n);
        for(int i=0;i<offsets.length;i++){int[] d=offsets[i];WorldTile spawn=free(anchor.getX()+d[0],anchor.getY()+d[1],1);if(spawn==null)continue;
            if(i<living.size()){NPC n=living.get(i);if(n==caster)continue;Native950BossFight sf=battle.fight(n);if(sf!=null){sf.teleport(battle.tile(spawn));sf.animate(16861);sf.graphic(3147);if(sf.encounter() instanceof Soul)((Soul)sf.encounter()).nextCloud=fight.now()+1;}}
            else battle.spawn(15510,spawn,new Soul(this,p));}}

    boolean hasSoul(){for(NPC n:battle.npcs())if(n.getId()==15510&&!n.isDead()&&n!=caster)return true;return false;}
    void worm(Player p){fight.animate(16722);WorldTile chosen=free(fight.random().between(1433,1448),fight.random().between(6364,6369),2);if(chosen==null)return;
        fight.tileGraphic(battle.tile(chosen),3142);battle.after(5,"QBD worm lands",b->{if(!complete)b.spawn(15464,chosen,new Worm(this));});}
    WorldTile free(int x,int y,int size){for(int radius=0;radius<=4;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
        WorldTile t=Native950BQueenBlackDragon.tile(x+dx,y+dy),mapped=battle.tile(t);if(t.getY()<6364||t.getY()>6370||t.getX()<1432||t.getX()+size-1>1450)continue;
        if(mapped!=null&&Native950BossAreas.floorFree(mapped,size))return t;}return null;}
    WorldTile source(WorldTile mapped){WorldTile home=battle.tile(Native950BQueenBlackDragon.HOME);return Native950BQueenBlackDragon.tile(mapped.getX()-home.getX()+1439,mapped.getY()-home.getY()+6373);}
    void cloud(Native950BossFight soul,Player p){WorldTile a=source(soul.npc()),t=source(p);
        int dx=0,dy=0;if(Math.abs(a.getX()-t.getX())>Math.abs(a.getY()-t.getY()))dx=a.getX()>t.getX()?1:-1;else dy=a.getY()>t.getY()?1:-1;
        if(t.getX()+dx==a.getX()&&t.getY()+dy==a.getY()){dx=-dx;dy=-dy;}
        clouds.add(new Cloud(soul.npc(),battle.tile(Native950BQueenBlackDragon.tile(t.getX()+dx,t.getY()+dy)),fight.now()+1));}

    private void tickClouds(Player p){for(Cloud c:new ArrayList<>(clouds)){if(c.owner.isDead()||c.owner.hasFinished()||fight.now()>c.started+40){clouds.remove(c);continue;}if(fight.now()<c.started)continue;
        c.tile=new WorldTile(c.tile.getX()+Integer.signum(p.getX()-c.tile.getX()),c.tile.getY()+Integer.signum(p.getY()-c.tile.getY()),p.getPlane());fight.tileGraphic(c.tile,3146);
        NPC struck=null;for(NPC n:battle.npcs())if(n!=queen&&!n.isDead()&&n.getPlane()==c.tile.getPlane()&&c.tile.getX()>=n.getX()&&c.tile.getX()<n.getX()+n.getSize()&&c.tile.getY()>=n.getY()&&c.tile.getY()<n.getY()+n.getSize()){struck=n;break;}
        if(struck!=null){fight.damageNpc(struck,fight.random().between(1050,1500),Hit.HitLook.REGULAR_DAMAGE);clouds.remove(c);}else if(p.matches(c.tile)){fight.hit(p,attacks.attack("Cloud"));clouds.remove(c);if(p.isDead()||player()!=p)return;}}}
    void startTimeStop(Player p){
        caster=null;for(NPC n:battle.npcs())if(n.getId()==15510&&!n.isDead()){caster=n;break;}
        if(caster==null){WorldTile at=free(1432,6364,1);if(at!=null)caster=battle.spawn(15510,at,new Soul(this,p));}
        if(caster==null)return;WorldTile edge=free(fight.random().chance(.5)?1432:1450,6364,1);Native950BossFight sf=battle.fight(caster);if(edge!=null&&sf!=null)sf.teleport(battle.tile(edge));
        stopCharge=fight.now();stopLine=0;siphon=false;
    }
    private void tickTimeStop(Player p){
        if(stopUntil>=0&&fight.now()>=stopUntil){Native950AchievementQbd.Trace attempt=achievement;boolean full=stopStart>=0;stopUntil=-1;stopStart=-1;Native950BossStatus.endFreeze(p);for(Native950BossAttack hit:new ArrayList<>(heldHits))fight.hit(p,hit);heldHits.clear();caster=null;if(full)Native950AchievementQbd.survivedTimeStop(this,p,attempt);}
        if(stopCharge<0)return;if(caster==null||caster.isDead()||caster.hasFinished()){stopCharge=-1;caster=null;return;}
        long age=fight.now()-stopCharge;String[] lines={"Kill me mortal...quickly! HURRY! BEFORE THE SPELL IS COMPLETE!","Time is short!","She is pouring her energy into me...hurry!","The spell is nearly complete!"};
        if(stopLine<4&&age>=stopLine*4){Native950BossFight sf=battle.fight(caster);if(sf!=null)sf.say(lines[stopLine]);stopLine++;}
        if(age>=17){stopCharge=-1;stopStart=fight.now();stopUntil=fight.now()+17;Native950BossStatus.freeze(p,17);p.sendMessage("The tortured soul has stopped time for everyone except himself and the Queen Black Dragon.");} // BOSSAUTH zamorak: 910 text (INFERRED), was "Time stops around you."
    }
    private void blockWater(){for(int x=1432;x<=1450;x++)for(int y=6358;y<=6363;y++){
        WorldTile mapped=battle.tile(Native950BQueenBlackDragon.tile(x,y));Region r=World.getRegion(mapped.getRegionId(),true);if(!(r instanceof Native950InstanceRegion))throw new IllegalStateException("QBD water must be instance-scoped");
        if((r.getMask(mapped.getPlane(),mapped.getXInRegion(),mapped.getYInRegion())&262144)==0){r.forceGetRegionMap().addMask(mapped.getPlane(),mapped.getXInRegion(),mapped.getYInRegion(),262144);blockedWater.add(key(mapped));}}}
    private static long key(WorldTile t){return ((long)t.getPlane()<<32)|((long)t.getX()<<16)|t.getY();}
    private boolean platformTile(int x,int y){
        if(phase>=2&&(x>=1432&&x<=1434&&y>=6358||x>=1435&&x<=1436&&y>=6359||x>=1437&&x<=1438&&y>=6360||x>=1439&&x<=1440&&y>=6361||x>=1441&&x<=1442&&y>=6362||x==1443&&y==6363))return true;
        if(phase>=3&&(x>=1448&&x<=1450&&y>=6358||x>=1446&&x<=1447&&y>=6359||x>=1444&&x<=1445&&y>=6360||x==1443&&y>=6360&&y<=6362||x==1442&&y==6361))return true;
        return phase>=4&&(y==6360&&x>=1439&&x<=1443||y==6359&&x>=1440&&x<=1443||y==6358&&x>=1440&&x<=1442||y==6361&&x>=1441&&x<=1444||y==6362&&x>=1443&&x<=1444);
    }
    private void unlockPlatforms(){for(int x=1432;x<=1450;x++)for(int y=6358;y<=6363;y++)if(platformTile(x,y)){
        WorldTile t=battle.tile(Native950BQueenBlackDragon.tile(x,y));if(blockedWater.remove(key(t)))World.getRegion(t.getRegionId(),true).forceGetRegionMap().removeMask(t.getPlane(),t.getXInRegion(),t.getYInRegion(),262144);}}
    private void tickPlatform(Player p){WorldTile t=source(p);if(t.getY()>=6364){waterSince.remove(p);return;}Long first=waterSince.get(p);if(first==null){waterSince.put(p,fight.now());return;}
        if(fight.now()-first>=8&&(fight.now()-first)%4==0){fight.hit(p,attacks.attack("Platform"));p.sendMessage("You are damaged for standing too long on the raw magical platforms.");}} // BOSSAUTH zamorak: 910 text (INFERRED)
    private void killAdds(){for(NPC n:battle.npcs())if(n!=queen&&!n.isDead())battle.kill(n,true);}
    private void clearHazards(){walls.clear();clouds.clear();heldHits.clear();waterSince.clear();stopCharge=stopUntil=stopStart=-1;caster=null;siphon=false;extremeStart=-100;
        for(Player p:battle.roster().members())Native950BossStatus.endFreeze(p);}
    public void reset(Native950BossFight f){if(complete)return;clearHazards();killAdds();achievement=new Native950AchievementQbd.Trace();phase=1;unguarded=false;worms=0;cycle=0;form=15454;formUntil=0;
        transform(15454);queen.setHitpoints(2500);fight.setInvulnerable(false);wakeAt=fight.now()+12;nextAttack=wakeAt;fight.setUntargetable(true);
        for(int i=0;i<4;i++)artefacts[i].replace(70776+i*3);platform.replace(70842);blockWater();battle.resetParticipants();hud();}
    public void closed(Native950BossBattle b){clearHazards();}
    static final String[] UNGUARDED={"first","second","third","last"};
    static final class Wall {
        final int gap;final long start;final Native950AchievementQbd.Volley volley;int pending;boolean damaged;
        Wall(int gap,long start,Native950AchievementQbd.Volley volley){this.gap=gap;this.start=start;this.volley=volley;volley.walls.add(this);}
    }
    static final class Cloud {final NPC owner;WorldTile tile;final long started;Cloud(NPC owner,WorldTile tile,long started){this.owner=owner;this.tile=tile;this.started=started;}}
    static final class Soul implements Native950BossEncounter {
        /** BOSSAUTH zamorak: Transcript:Tortured soul (Queen Black Dragon), "Before releasing chaotic cloud" - one of six lines (master always said the first). */
        static final String[] CLOUD_LINES={"NO MORE! RELEASE ME, MY QUEEN! I BEG YOU!","How long has it been...since I was taken...","The cycle is neverending, mortal...",
            "We lost our free will long ago...","We will never be free while she lives...","The memory of her song...so enticing...even after eternity...has passed..."};
        final Native950BQueenBlackDragonEncounter owner;final Player target;long nextCloud;boolean initial=true,lethalHit,queenLethal,otherNpcDamage;
        Soul(Native950BQueenBlackDragonEncounter e,Player p){owner=e;target=p;}
        public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(KEY,15510));f.setRespawn(Native950BossFight.Respawn.NEVER);nextCloud=f.now()+1;}
        public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(hit.lifePoints()>0&&hit.npcSource()!=null&&hit.npcSource()!=owner.queen)otherNpcDamage=true;}
        public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){lethalHit=true;queenLethal=hit.kind()==Native950BossFight.Kind.NPC&&hit.npcSource()==owner.queen;return 0;}
        public void died(Native950BossFight f,Player credited){Native950AchievementQbd.soulDied(this,f);}
        public boolean move(Native950BossFight f){return owner.frozen()||f.npc()==owner.caster||f.now()%2!=0;}
        public boolean tick(Native950BossFight f){if(owner.complete||owner.frozen()||f.npc()==owner.caster)return false;
            if(f.now()>=nextCloud){nextCloud=f.now()+40;if(!initial){WorldTile t=owner.free(owner.source(target).getX()-1,owner.source(target).getY(),1);if(t!=null){f.teleport(owner.battle.tile(t));f.animate(16861);f.graphic(3147);initial=true;nextCloud=f.now()+1;return false;}}initial=false;
                f.say(CLOUD_LINES[f.random().between(0,CLOUD_LINES.length-1)]);f.animate(16864);f.graphic(3145);owner.cloud(f,target);}
            if(f.target()!=null&&f.inMelee(f.target())&&f.now()>=f.nextAttackTick()){f.setNextAttack(5);f.hit(f.target(),Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Tortured soul").range(0,600).build());}return false;}
    }
    static final class Worm implements Native950BossEncounter {
        final Native950BQueenBlackDragonEncounter owner;Worm(Native950BQueenBlackDragonEncounter e){owner=e;}
        public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(KEY,15464));f.setRespawn(Native950BossFight.Respawn.NEVER);}
        public void died(Native950BossFight f,Player credited){Native950AchievementQbd.worm(owner,f,credited);if(credited!=null)Native950BossLoot.dropExtra(f.battle(),credited,new WorldTile(f.npc()),526,1);}
        public boolean move(Native950BossFight f){return owner.frozen()||f.now()%2!=0||f.target()!=null&&f.lineOfSight(f.target(),7);}
        public boolean tick(Native950BossFight f){if(owner.complete||owner.frozen()||f.target()==null||f.now()<f.nextAttackTick())return false;
            f.setNextAttack(5);f.animate(16782);f.graphic(3162);f.projectileHit(f.target(),Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Giant worm").range(0,600).build(),3164,Native950BossPresentation.Geometry.DEFAULT);return false;}
    }
    static boolean tiers;
    static void registerDragonfire(){if(tiers)return;tiers=true;
        for(String tier:new String[]{"QBD_BREATH","QBD_WALL","QBD_EXTREME_CENTRE","QBD_EXTREME_EDGE"}){List<String[]> cells=new ArrayList<>();
            for(int potion=0;potion<3;potion++)for(boolean shield:new boolean[]{false,true})for(boolean prayer:new boolean[]{false,true}){
                boolean strong=potion==2||shield;int cap;
                if(tier.equals("QBD_BREATH"))cap=strong?450:potion==1?1240:2480;
                else if(tier.equals("QBD_EXTREME_CENTRE"))cap=strong?1950:potion==1?2500:6500;
                else cap=strong?750:potion==1?1875:2500;
                cells.add(new String[]{String.valueOf(potion),String.valueOf(shield),String.valueOf(prayer),"cap",String.valueOf(cap),potion>0||shield?"Your dragonfire protection reduces the flames.":"You are burned by the Queen's flames.","https://runescape.wiki/w/Queen_Black_Dragon/Strategies?oldid=37107887"});}
            Native950Dragonfire.registerTier(tier,new Native950Dragonfire.Table(cells));}
    }
}
