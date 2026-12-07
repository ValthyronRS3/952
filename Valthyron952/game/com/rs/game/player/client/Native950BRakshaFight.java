package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * One Raksha encounter inside one instance: the boss script (four phases, wiki rotations), shadow anima pools and siphon,
 * shadow bombs and clouds, energy waves, colossal stomp, mind flay orbs, shadow manifestations, the phase-4 gate and grate,
 * shadow detonation with its dome, shattered shadow anima and Inner Power. Every number is an attacks.tsv row
 * (Raksha, the Shadow Colossus/Strategies revid 37179725 unless the row says otherwise).
 */
final class Native950BRakshaFight implements Native950BossEncounter,Native950BossBattle.Script {
    enum Token { AUTO, SWEEP, BOMB, BOMBARD, WAVES, FLAY, DETONATION, SWEEP_OR_BOMB }
    /** Attack rotations, wiki Strategies "Phases" (attack rotation tables). */
    static final Token[][] ROTATIONS={
        {Token.AUTO,Token.SWEEP,Token.AUTO,Token.BOMB,Token.AUTO,Token.SWEEP,Token.AUTO,Token.BOMB,Token.AUTO,Token.WAVES},
        {Token.AUTO,Token.FLAY,Token.AUTO,Token.SWEEP,Token.AUTO,Token.BOMBARD,Token.AUTO,Token.SWEEP,Token.AUTO,Token.WAVES},
        {Token.AUTO,Token.FLAY,Token.AUTO,Token.BOMBARD,Token.AUTO,Token.SWEEP},
        {Token.AUTO,Token.SWEEP_OR_BOMB,Token.AUTO,Token.SWEEP_OR_BOMB,Token.AUTO,Token.DETONATION,Token.AUTO,Token.SWEEP_OR_BOMB,Token.AUTO,Token.SWEEP_OR_BOMB,
            Token.AUTO,Token.SWEEP_OR_BOMB,Token.AUTO,Token.SWEEP_OR_BOMB,Token.AUTO,Token.DETONATION}};
    /** Pool spots beside the four shadow anima cranes (5785,2865 N; 5785,2829 S; 5798,2842 and 5798,2852 E): {x,y,dx,dy}. */
    static final int[][] CLUSTERS={{5783,2861,1,0},{5783,2833,1,0},{5793,2840,0,1},{5793,2850,0,1}};
    static WorldTile clusterTile(int[] c,int i){return new WorldTile(c[0]+c[2]*i,c[1]+c[3]*i,1);}
    static final Native950BossAttacks A=Native950BossAttacks.load(Native950BRaksha.KEY);
    static int k(String name){return A.constant(name);}
    /** fx.properties: presentation role -> 950 id (grade and evidence per id in presentation.tsv); -1 sends nothing. */
    static final Properties FX=new Properties();
    static{try(java.io.InputStream in=Native950BRakshaFight.class.getResourceAsStream(Native950BossDataTable.path(Native950BRaksha.KEY,"fx.properties"))){if(in!=null)FX.load(in);}catch(java.io.IOException e){throw new IllegalStateException(e);}}
    static int fx(String role){return Integer.parseInt(FX.getProperty(role,"-1").trim());}
    /** Inner power buff (struct 45036 "Inner power - Harnessing the shadow anima ..."). */
    static final int INNER_POWER_BUFF=45036;
    /** Raksha's copied scenery the fight animates: the Shackles and the four shadow anima cranes (one per pool cluster). */
    static final WorldTile SHACKLES=new WorldTile(5785,2845,1);
    static final int[][] CRANES={{5785,2865,118564},{5785,2829,118563},{5798,2842,118564},{5798,2852,118563}};
    boolean shows(){return fight!=null&&!battle.closed();}
    void anim(String role){int id=fx(role);if(id>=0&&shows())fight.animate(id);}
    /** A spot animation on Raksha (graphics fill the wire's spot slots in call order, so one per tick lands in slot 0). */
    void gfx(String role){int id=fx(role);if(id>=0&&shows())fight.graphic(id);}
    /** Ends a looping cache spot on Raksha (bombardment launch, stomp dust) by clearing its slot. */
    void clearGfx(){if(shows())fight.graphic(-1);}
    void gfxOn(Player p,String role){int id=fx(role);if(id>=0&&p!=null&&shows())fight.graphic(p,id);}
    void tileGfx(WorldTile t,String role){int id=fx(role);if(id>=0&&t!=null&&!battle.closed())Native950BossPresentation.tileGraphic(t,id);}
    void locAnim(WorldObject o,String role){int id=fx(role);if(id>=0&&o!=null&&!battle.closed())Native950BossPresentation.locAnim(o,id);}
    /** The centre of Raksha's 5x5 footprint: where the presentation launches his projectiles from. */
    WorldTile mouth(){int size=Math.max(1,npc.getSize());return new WorldTile(npc.getCoordFaceX(size),npc.getCoordFaceY(size),npc.getPlane());}
    /**
     * Geometry that lands exactly {@code ticks} ticks after the tick it is sent (the hit's damage tick): the projectile
     * leaves {@code ticks-1} ticks later and flies one tick, using the presentation's own duration formula
     * {@code launchDelay + distance*30/(speed/10)} with the same floored Euclidean distance.
     */
    static Native950BossPresentation.Geometry landing(WorldTile from,WorldTile to,int ticks,int endHeight){
        int dx=to.getX()-from.getX(),dy=to.getY()-from.getY(),distance=(int)Math.sqrt((double)dx*dx+(double)dy*dy),total=Math.max(1,ticks)*30;
        return distance<1?new Native950BossPresentation.Geometry(fx("projectileStartHeight"),endHeight,total,10)
            :new Native950BossPresentation.Geometry(fx("projectileStartHeight"),endHeight,total-30,distance*10);
    }
    void shoot(Player p,String role,int ticks){int id=fx(role);if(id>=0&&p!=null&&shows())fight.projectile(p,id,landing(mouth(),new WorldTile(p),ticks,fx("projectileEndHeight")));}
    void shootTile(WorldTile at,String role,int ticks){int id=fx(role);if(id>=0&&at!=null&&shows())Native950BossPresentation.projectile(mouth(),at,id,landing(mouth(),at,ticks,fx("bombEndHeight")));}
    WorldObject scenery(WorldTile source,int id){WorldTile t=tile(source);if(t==null)return null;World.getRegion(t.getRegionId(),true);WorldObject o=World.getObjectWithType(t,10);return o!=null&&o.getId()==id?o:null;}
    WorldObject shackles(){return scenery(SHACKLES,118562);}
    WorldObject crane(int cluster){int[] c=CRANES[cluster];return scenery(new WorldTile(c[0],c[1],1),c[2]);}

    final Native950BRaksha module;
    final Native950BossInstances.Session session;
    final Native950BossBattle battle;
    final boolean duo;
    NPC npc; Native950BossFight fight;
    int phase,anima,step,autosDone,lastStyle=-1,epoch,shieldMax,shieldLeft,fragmentsSpilled;
    /** While >= 0, incoming damage cannot drop life below this (colossal-stomp phase hold). */
    int damageFloor=-1;
    long busyUntil,wavesUntil,detonateAt=-1,phase4Since=-1;
    boolean complete,transition,pendingPhase,charging,resetting,siphoning,shacklesBroken;
    Native950BossObjects.Handle gate,openGate;
    final List<Pool> pools=new ArrayList<>();
    final List<Cloud> clouds=new ArrayList<>();
    final List<Manifestation> manifestations=new ArrayList<>();
    final Map<Player,Flay> flays=new IdentityHashMap<>();
    final Map<Player,Integer> cloudTicks=new IdentityHashMap<>();
    final Map<Player,int[]> innerPower=new IdentityHashMap<>();
    final Map<Player,Long> innerPowerUntil=new IdentityHashMap<>();
    final Set<Player> achievementInnerPower=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    boolean achievementPhaseOneFullAnima;
    final List<FloorItem> fragments=new ArrayList<>();

    Native950BRakshaFight(Native950BRaksha module,Native950BossInstances.Session session,Native950BossBattle battle,boolean duo){
        this.module=module;this.session=session;this.battle=battle;this.duo=duo;
    }
    long now(){return Native950BossClock.now();}
    int scale(){return duo?2:1;}
    WorldTile tile(WorldTile source){return battle.tile(source);}
    WorldTile source(WorldTile real){return Native950BossAreas.sourceOf(battle.instance(),real);}
    /** Members alive inside this battle's arena. */
    List<Player> players(){List<Player> out=new ArrayList<>();if(battle.closed())return out;for(Player p:session.members())if(p!=null&&!p.hasFinished()&&!p.isDead()&&battle.arena().contains(p))out.add(p);return out;}
    void say(String text){if(fight!=null&&!battle.closed())fight.say(text);}
    void tell(String text){for(Player p:players())p.sendMessage(text);}
    void keeper(String text){tell("The Keeper: "+text);}
    void later(int ticks,String label,Runnable action){final int generation=epoch;battle.after(ticks,label,b->{if(epoch==generation&&!battle.closed()&&!complete&&!resetting)action.run();});}

    // ------------------------------------------------------------------ lifecycle
    void install(){
        battle.setState(this);battle.setScript(this);
        battle.setLootPolicy(Native950BossLoot.Policy.custom((b,killed,kit)->rewards(kit)));
        gate=battle.placeObject(Native950BRaksha.GATE_INSTANCE,10,0,Native950BRaksha.GATE_TILE,0);
        spawnShackled();
    }
    void spawnShackled(){phase=0;anima=0;step=0;autosDone=0;lastStyle=-1;complete=false;transition=false;pendingPhase=false;charging=false;siphoning=false;damageFloor=-1;busyUntil=0;wavesUntil=0;detonateAt=-1;phase4Since=-1;
        achievementInnerPower.clear();achievementPhaseOneFullAnima=false;
        if(shacklesBroken){shacklesBroken=false;locAnim(shackles(),"shacklesIdle");}
        npc=battle.spawn(Native950BRaksha.SHACKLED,Native950BRaksha.HOME,this);}
    public boolean allowsBlockedHome(){return true;}
    public void attached(Native950BossFight f){fight=f;npc=f.npc();f.setRespawn(Native950BossFight.Respawn.NEVER);f.setUntargetable(true);f.setNextAttack(5);}
    public boolean wantsIdleTicks(Native950BossFight f){return true;}
    public String attackRequested(Native950BossFight f,Player p){return phase==0?"Raksha is still shackled.":null;}
    public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){
        // "Raksha will no longer change target randomly in duo mode, and will instead focus one target until provoked." (14 Dec 2020)
        if(threat!=null)for(Player p:eligible)if(p!=current&&threat.provokeRequested(p))return p;
        if(current!=null&&eligible.contains(current))return current;
        return f.nearest(eligible);
    }
    void tryWake(){
        if(phase!=0||fight==null||transition||complete)return;
        Player near=null;for(Player p:players())if(fight.distance(p)>=0&&fight.distance(p)<=k("wakeRange")){near=p;break;}
        if(near==null)return;
        transition=true;say("GRRR..");anim("breakFree");locAnim(shackles(),"shacklesBreak");shacklesBroken=true;closeGate();
        final Player first=near;
        later(2,"Raksha breaks free",()->{
            say("RAAAARRRRR!!");keeper("The flow has been interrupted! He is roused!");
            fight.transform(Native950BRaksha.RAKSHA,false);
            if(duo)fight.setProfile(Native950BossProfiles.derive(Native950BRaksha.KEY,Native950BRaksha.RAKSHA,new Native950BossProfiles.Scale().lifePoints(k("duoLifePoints"))),false);
            fight.setDefences(Native950BossProfiles.defences(Native950BRaksha.KEY,Native950BRaksha.RAKSHA));
            fight.setUntargetable(false);phase=1;battle.setPhase(1);step=0;autosDone=0;transition=false;
            Native950BossHud.track(battle,npc,45037);Native950BossHud.phase(battle,0);
            Native950BossHud.mode(battle,duo?2:1); // 17553: Solo/Duo, not Normal/Hard
            // Strategies: the life-point HUD is replaced by the dome's health while it charges.
            Native950BossHud.lifeSource(battle,()->charging?Math.max(0,shieldLeft):fight.lifePoints(),()->charging?shieldMax:fight.maxLifePoints());
            Player t=players().contains(first)?first:fight.nearest(players());fight.setTarget(t);if(t!=null)fight.aggress(t);fight.setNextAttack(2);battle.startClock();
        });
    }
    boolean live(){return !battle.closed()&&!complete&&!resetting;}

    // ------------------------------------------------------------------ combat loop
    public boolean move(Native950BossFight f){
        if(phase==0||transition||phase==4||charging||now()<busyUntil){f.npc().resetWalkSteps();Player t=f.target();if(t!=null&&phase!=0)f.face(t);return true;}
        return false; // "He will chase after his primary target if they are out of melee distance."
    }
    public boolean tick(Native950BossFight f){
        if(phase==0){tryWake();return false;}
        if(!live()||transition||charging||now()<busyUntil||now()<f.nextAttackTick())return false;
        Player t=f.target();List<Player> ps=players();
        if(t==null||!ps.contains(t)){t=f.nearest(ps);f.setTarget(t);}
        if(t==null)return false;
        Token[] rotation=ROTATIONS[phase-1];Token token=rotation[step%rotation.length];
        if(token==Token.AUTO){
            // "4 auto-attacks + shadow manifestation spawn": the anchor sequence (2 ticks) plays before the first auto.
            if(autosDone==0&&phase==3&&step==0&&manifest()){fight.setNextAttack(2);return false;}
            auto(t);autosDone++;
            if(autosDone>=(phase==4?k("autosPhase4"):k("autosPerBlock"))){autosDone=0;step=(step+1)%rotation.length;}
            return false;
        }
        step=(step+1)%rotation.length;autosDone=0;
        // Phase 3: "he hastens the rate of his siphoning by absorbing the pools after every special attack" - the pools
        // left by the previous special are absorbed as the next special begins.
        if(phase==3)siphon();
        switch(token){
            case SWEEP:sweepOrCharge(t);break;
            case BOMB:singleBombs();break;
            case BOMBARD:bombard(t);break;
            case WAVES:energyWaves();break;
            case FLAY:mindFlay();break;
            case DETONATION:detonation();break;
            case SWEEP_OR_BOMB:if(fight.distance(t)>=0&&fight.distance(t)<=k("sweepReach"))tailSweep(t);else singleBombs();break;
            default:break;
        }
        return false;
    }
    /** Shadow infused power: damage +1 % per 1 % shadow anima (up to +100 %). */
    double power(){return powerAt(anima);}
    static double powerAt(int anima){return 1D+k("powerAtFull")/100D*anima/100D;}
    /** Shadow infused hide: damage taken -0.25 % per 1 % shadow anima (up to -25 %). */
    double hide(){return hideAt(anima);}
    static double hideAt(int anima){return 1D-k("hideAtFull")/100D*anima/100D;}
    Native950BossAttack.Builder scaled(String name,boolean empowered){
        Native950BossAttack base=A.attack(name);double m=empowered?power():1D;
        Native950BossAttack.Builder b=Native950BossAttack.of(base.type()).name(name).range((int)Math.round(base.minLifePoints()*m),(int)Math.round(base.maxLifePoints()*m))
            .accuracy(base.accuracy()).oversized();
        if(base.typeless())b.hardness(base.hardness());else b.prayer(base.prayer());
        return b;
    }
    void auto(Player t){
        boolean melee=fight.distance(t)==1||fight.distance(t)==0;
        int style;
        if(melee){int[] others=new int[3];int n=0;for(int s=0;s<3;s++)if(s!=lastStyle)others[n++]=s;style=others[battle.random().between(0,n-1)];}
        else style="Ranged".equals(A.pick(battle.random(),"outOfMelee"))?1:2;
        autoStyle(t,style,melee);
    }
    /** One auto-attack of a chosen style (0 melee, 1 ranged, 2 magic): its sequence, launch spot, projectiles and hits. */
    void autoStyle(Player t,int style,boolean melee){
        lastStyle=style;String name=style==0?"Melee":style==1?"Ranged":"Magic";anim(style==0?"melee":style==1?"ranged":"magic");
        if(style==2)gfx("magicLaunch");
        List<Player> targets=!melee&&duo?players():Collections.singletonList(t);
        int tele=A.telegraphTicks(name);
        for(Player p:targets){
            // Ranged spikes and the magic shadow ball fly as projectiles that land on the damage tick.
            if(style==1)shoot(p,"rangedProjectile",tele);else if(style==2)shoot(p,"magicProjectile",tele);
            Native950BossAttack.Builder b=scaled(name,true);if(style==2)b.onLand(l->gfxOn(l.target(),"magicImpact"));
            fight.hitLater(p,b.build(),tele);
        }
        fight.setNextAttack(A.cooldownTicks(name));
    }
    Native950BossAttack stunning(String name,int ticks){return stunning(name,ticks,null);}
    /** Stun, bind and the prayer disable land with the hit; {@code stunGfx} (a role) plays on a player it stunned. */
    Native950BossAttack stunning(String name,int ticks,String stunGfx){
        final int disable=ticks;
        return scaled(name,true).stuns(ticks).binds(ticks).onLand(l->{if(l.result()!=null&&l.result().applied()&&!l.result().missed()){fight.disablePrayers(l.target(),disable);if(stunGfx!=null)gfxOn(l.target(),stunGfx);}}).build();
    }
    void sweepOrCharge(Player t){if(fight.distance(t)>=0&&fight.distance(t)<=1)tailSweep(t);else charge(t);}
    void tailSweep(Player t){
        say("GAHH!!!");anim("tailSweep");gfx("tailSweepGfx");gfx("tailSweepGfx2");int tele=A.telegraphTicks("Tail sweep");busyUntil=now()+tele+1;fight.setNextAttack(A.cooldownTicks("Tail sweep"));
        later(tele,"Raksha tail sweep",()->{boolean any=false;for(Player p:players()){int d=fight.distance(p);if(d>=0&&d<=k("sweepReach")){fight.hit(p,stunning("Tail sweep",k("stunBind")));any=true;}}frail(any);afterSweep();});
    }
    void charge(Player t){
        say("RRRR...");anim("charge");final WorldTile aim=new WorldTile(t);int tele=A.telegraphTicks("Trampling charge");busyUntil=now()+tele+1;fight.setNextAttack(A.cooldownTicks("Trampling charge"));
        later(tele,"Raksha trampling charge",()->{
            List<WorldTile> path=chargePath(aim);boolean any=false;
            for(Player p:players())if(swept(path,p)){fight.hit(p,stunning("Trampling charge",k("stunBind")));any=true;}
            if(!path.isEmpty()){WorldTile end=path.get(path.size()-1);fight.teleport(end);fight.setHome(end);}
            frail(any);afterSweep();
        });
    }
    /** South-west corners of each 5x5 footprint the charge passes, stopping at the first blocked footprint. */
    List<WorldTile> chargePath(WorldTile aim){
        List<WorldTile> out=new ArrayList<>();int x=npc.getX(),y=npc.getY(),z=npc.getPlane();
        int dx=aim.getX()-(x+2),dy=aim.getY()-(y+2),n=Math.max(Math.abs(dx),Math.abs(dy));
        for(int i=1;i<=n;i++){WorldTile p=new WorldTile(x+(int)Math.round(dx*(double)i/n),y+(int)Math.round(dy*(double)i/n),z);
            if(!battle.arena().contains(p)||!Native950BossAreas.floorFree(p,5))break;out.add(p);}
        return out;
    }
    boolean swept(List<WorldTile> path,Player p){if(p.getPlane()!=npc.getPlane())return false;List<WorldTile> all=new ArrayList<>(path);all.add(0,new WorldTile(npc));
        for(WorldTile c:all)if(p.getX()>=c.getX()&&p.getX()<c.getX()+5&&p.getY()>=c.getY()&&p.getY()<c.getY()+5)return true;return false;}
    void frail(boolean hit){if(hit&&phase>=2)say("SUCH A FRAIL CREATURE.");}
    void afterSweep(){if(phase>=1&&phase<=3)drip(duo?k("poolsPerDripDuo"):k("poolsPerDrip"));}

    // shadow bombs and clouds -------------------------------------------------
    void singleBombs(){say("GAH!!");anim("bomb");gfx("bombLaunch");int tele=A.telegraphTicks("Shadow bomb");busyUntil=now()+tele;fight.setNextAttack(A.cooldownTicks("Shadow bomb"));for(Player p:players())bomb(new WorldTile(p));}
    static int bombardCount(int anima){return Math.min(k("bombardMax"),k("bombardBase")+anima/k("animaPerExtra"));}
    void bombard(Player t){
        say("FLEE, INSECT.");anim("bombardment");gfx("bombardmentLaunch");t.sendMessage("Raksha begins to bombard you with shadow bombs. Watch out!");
        int n=bombardCount(anima),gap=k("bombardInterval"),tele=A.telegraphTicks("Shadow bomb");
        busyUntil=now()+(long)(n-1)*gap+tele;fight.setNextAttack((n-1)*gap+A.cooldownTicks("Shadow bomb"));
        final Player target=t;bomb(new WorldTile(t));
        for(int i=1;i<n;i++)later(i*gap,"Raksha shadow bombardment",()->{if(players().contains(target))bomb(new WorldTile(target));});
        // The bombardment launch spot loops its last 30 cycles (one orb per loop); it ends as the last bomb lands.
        later((n-1)*gap+tele,"Raksha bombardment ends",this::clearGfx);
    }
    /** One shadow bomb: orb projectile to the marked tile (Detonate-like arrows each tick), impact + cloud on landing. */
    void bomb(final WorldTile at){
        final int tele=A.telegraphTicks("Shadow bomb");
        shootTile(at,"bombProjectile",tele);tileGfx(at,"bombTarget");
        for(int i=1;i<tele;i++)later(i,"Raksha bomb target",()->tileGfx(at,"bombTarget"));
        later(tele,"Raksha shadow bomb",()->{
            tileGfx(at,"bombImpact");tileGfx(at,"bombCloud");
            for(Player p:players())if(chebyshev(p,at)<=1)fight.hit(p,stunning("Shadow bomb",k("bombStun"),"bombStun"));
            clouds.add(new Cloud(at,now()+k("cloudTicks")));
        });
    }
    static int chebyshev(WorldTile a,WorldTile b){return a.getPlane()!=b.getPlane()?Integer.MAX_VALUE:Math.max(Math.abs(a.getX()-b.getX()),Math.abs(a.getY()-b.getY()));}
    /** 800 hard typeless, +400 for every further tick in the cloud, capped at 2,000. */
    static int cloudDamage(int ticksInside){return Math.min(A.attack("Shadow anima cloud").maxLifePoints(),A.attack("Shadow anima cloud").minLifePoints()+k("cloudStep")*Math.max(0,ticksInside-1));}
    void tickClouds(){
        clouds.removeIf(c->now()>=c.until);
        for(Player p:players()){boolean inside=false;for(Cloud c:clouds)if(chebyshev(p,c.tile)<=k("cloudRadius")){inside=true;break;}
            if(!inside){cloudTicks.remove(p);continue;}
            int n=cloudTicks.getOrDefault(p,0)+1;cloudTicks.put(p,n);int lp=cloudDamage(n);
            battle.hazardHit(p,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Shadow anima cloud").hardness(Native950BossAttack.Hardness.HARD).range(lp,lp).build());}
    }

    // energy waves ------------------------------------------------------------
    void energyWaves(){
        tell("Raksha prepares to send out 5 waves of energy.");anim("energyWaves");
        WorldTile centre=tile(Native950BRaksha.CENTRE);if(centre!=null&&!Native950BRaksha.at(centre,npc))try{fight.teleport(centre);fight.setHome(centre);}catch(IllegalArgumentException blocked){}
        siphon();anim("siphon");siphoning=true;
        // "Raksha siphons health from the pools and then sends out energy waves": the waves follow the siphon sequence
        // (waveDelay, APX-raksha-20), then one every waveInterval ticks while the siphon loops; the siphon ends after the last.
        int n=k("waveCount"),gap=k("waveInterval"),delay=k("waveDelay"),last=delay+(n-1)*gap;
        wavesUntil=now()+last+1;busyUntil=wavesUntil;fight.setNextAttack(last+2);
        for(int i=0;i<n;i++){final boolean first=i==0;later(delay+i*gap,"Raksha energy wave",()->{
            if(first){anim("siphonLoop");gfx("siphonGfx");}
            tileGfx(mouth(),"waveGfx");
            for(Player p:players())fight.hit(p,scaled("Energy wave",true).build());});}
        later(last+1,"Raksha siphon ends",this::endSiphon);
    }
    void endSiphon(){if(!siphoning)return;siphoning=false;anim("siphonEnd");gfx("siphonEndGfx");}

    // pools ----------------------------------------------------------------------
    void drip(int count){
        say(phase==3?"GRRARRR!!!":"ROOOAAARRR!!");keeper("Do not let him absorb the shadow!");
        int start=battle.random().between(0,CLUSTERS.length-1);
        for(int i=0;i<count;i++){int[] c=CLUSTERS[(start+i)%CLUSTERS.length];spawnPool(c,(start+i)%CLUSTERS.length);}
        for(int i=0;i<Math.min(count,CLUSTERS.length);i++)locAnim(crane((start+i)%CLUSTERS.length),"craneDrip");
    }
    void spawnPool(int[] cluster,int index){
        int spot=-1;int limit=k("poolsVisiblePerCluster");
        for(int s=0;s<limit&&spot<0;s++){boolean used=false;for(Pool p:pools)if(p.cluster==index&&p.spot==s&&!p.dead)used=true;if(!used)spot=s;}
        if(spot<0)spot=battle.random().between(0,limit-1); // "additional pools will stack underneath the visible ones"
        Pool pool=new Pool(index,spot);pools.add(pool);pool.npc=battle.spawn(Native950BRaksha.POOL,clusterTile(cluster,spot),pool);
    }
    int livePools(){int n=0;for(Pool p:pools)if(!p.dead)n++;return n;}
    /** Absorbs every pool: heal (5,000 in phases 1-2, 2,500 in phase 3) and 5 % shadow anima each. */
    void siphon(){
        int n=0;for(Pool p:new ArrayList<>(pools))if(!p.dead){p.dead=true;battle.remove(p.npc);n++;}
        pools.clear();if(n==0)return;
        anima=Math.min(100,anima+n*k("animaPerPool"));
        if(phase==1&&anima==100)achievementPhaseOneFullAnima=true;
        fight.heal(n*(phase==3?k("poolHealPhase3"):k("poolHealEarly")));
    }
    void tickPools(){
        if(now()%A.cooldownTicks("Shadow anima pool")!=0)return;
        for(Player p:players())for(Pool pool:pools)if(!pool.dead&&pool.npc!=null&&pool.npc.getX()==p.getX()&&pool.npc.getY()==p.getY()&&pool.npc.getPlane()==p.getPlane()){
            battle.hazardHit(p,scaled("Shadow anima pool",false).build());break;}
    }

    // colossal stomp ---------------------------------------------------------------
    void stomp(){
        tell("Raksha begins to stamp the ground in anger. Watch out!");anim("stomp");gfx("stompGfx");
        int gap=k("rockInterval"),scatter=k("rockScatter");
        for(Player p:players()){final Player target=p;for(int i=0;i<k("rocksPerPlayer");i++){final boolean aimed=i==0;
            later(i*gap,"Raksha rock warning",()->{if(!players().contains(target))return;WorldTile at=aimed?new WorldTile(target):new WorldTile(target.getX()+battle.random().between(-scatter,scatter),target.getY()+battle.random().between(-scatter,scatter),target.getPlane());
                tileGfx(at,"rockFall"); // the falling rock lasts the whole 3-tick telegraph
                later(A.telegraphTicks("Colossal stomp rock"),"Raksha rockfall",()->{tileGfx(at,"rockImpact");for(Player q:players())if(chebyshev(q,at)<=k("rockRadius"))fight.hit(q,scaled("Colossal stomp rock",true).build());});});}}
        int end=(k("rocksPerPlayer")-1)*gap+A.telegraphTicks("Colossal stomp rock");
        busyUntil=Math.max(busyUntil,now()+end);
        // The stomp sequence and its dust loop their tails while the rocks fall; both end as the last rock drops (one tick
        // before it lands, so the next attack's sequence on the landing tick is never overwritten by the stomp end).
        later(Math.max(1,end-1),"Raksha stomp ends",()->{anim("stompEnd");clearGfx();});
        // Strategies: still attackable (flanking) during rockfall, but the next phase's 200k opens only after the stomp.
        final int held=damageFloor;
        later(end,"Raksha phase hold ends",()->{if(damageFloor==held)damageFloor=-1;});
    }

    // mind flay ----------------------------------------------------------------------
    static int orbCount(int anima){return Math.min(k("orbMax"),k("orbBase")+anima/k("animaPerExtra"));}
    void mindFlay(){
        say("YOUR THOUGHTS BETRAY YOU.");anim("mindFlay");int ticks=k("mindFlayTicks");busyUntil=now()+ticks;fight.setNextAttack(ticks+1);
        for(Player p:players()){
            p.sendMessage("Raksha begins to poison your mind with shadow energy.");p.sendMessage("The Keeper: You must not let him poison your mind. It will kill you!");
            gfxOn(p,"flayGfx");
            Flay flay=new Flay(now()+ticks);flays.put(p,flay);
            flay.lock=fight.effect(p,"raksha-mind-flay",1,ticks,new Native950BossStatus.Spec().lockWalk(true).refusal("The shadow energy holds you in place. Expel it first."));
            // Orbs appear around the player: the four touching tiles first (the Expel option is used from the held tile), then diagonals.
            List<WorldTile> edge=new ArrayList<>(),corner=new ArrayList<>();for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){if(dx==0&&dy==0)continue;WorldTile t=new WorldTile(p.getX()+dx,p.getY()+dy,p.getPlane());if(Native950BossAreas.floorFree(t,1))(dx==0||dy==0?edge:corner).add(t);}
            for(int i=0;i<orbCount(anima)&&(!edge.isEmpty()||!corner.isEmpty());i++){List<WorldTile> from=edge.isEmpty()?corner:edge;WorldTile t=from.remove(battle.random().between(0,from.size()-1));flay.orbs.add(battle.place(Native950BRaksha.ENERGY,source(t)));}
        }
        later(ticks,"Raksha mind flay ends",()->{say("RRRAR!!!");for(Map.Entry<Player,Flay> e:new ArrayList<>(flays.entrySet())){Player p=e.getKey();int left=e.getValue().orbs.size();
            for(NPC orb:e.getValue().orbs)tileGfx(new WorldTile(orb),"orbGfx"); // every remaining orb bursts
            for(int i=0;i<left;i++)if(players().contains(p))fight.hit(p,scaled("Mind flay explosion",true).build());endFlay(p);}});
    }
    boolean isOrb(NPC n){for(Flay f:flays.values())if(f.orbs.contains(n))return true;return false;}
    boolean ownsOrb(Player p,NPC n){Flay f=flays.get(p);return f!=null&&f.orbs.contains(n);}
    void expel(Player p,NPC orb){Flay f=flays.get(p);if(f==null||!f.orbs.remove(orb))return;tileGfx(new WorldTile(orb),"orbGfx");battle.remove(orb);p.sendMessage("You expel the poisonous shadow energy from your mind.");if(f.orbs.isEmpty()){endFlay(p);return;}
        // Engine route rule: a diagonal orb can only be reached with one step, so the hold ends once no touching orb is left.
        boolean touching=false;for(NPC o:f.orbs)if(Math.abs(o.getX()-p.getX())+Math.abs(o.getY()-p.getY())==1)touching=true;if(!touching&&f.lock!=null){f.lock.clear();f.lock=null;}}
    void endFlay(Player p){Flay f=flays.remove(p);if(f==null)return;for(NPC orb:f.orbs)battle.remove(orb);f.orbs.clear();if(f.lock!=null)f.lock.clear();}
    void tickFlays(){for(Map.Entry<Player,Flay> e:new ArrayList<>(flays.entrySet()))if(!e.getValue().orbs.isEmpty()&&players().contains(e.getKey()))fight.hit(e.getKey(),scaled("Mind flay",true).build());}

    // shadow manifestations ---------------------------------------------------------------
    /** "Shadow Anchor": one manifestation per player who has none; true when one was summoned (the anchor sequence plays). */
    boolean manifest(){
        boolean anchored=false;
        for(Player p:players()){int alive=0;for(Manifestation m:manifestations)if(!m.dead)alive++;if(alive>=players().size())break;
            WorldTile at=null;for(int r=2;r<=4&&at==null;r++)for(int dx=-r;dx<=r&&at==null;dx++)for(int dy=-r;dy<=r;dy++){WorldTile t=new WorldTile(p.getX()+dx,p.getY()+dy,p.getPlane());if(battle.arena().contains(t)&&Native950BossAreas.floorFree(t,1)){at=t;break;}}
            if(at==null)continue;Manifestation m=new Manifestation();manifestations.add(m);m.npc=battle.spawn(Native950BRaksha.MANIFESTATION,source(at),m);anchored=true;}
        if(anchored){tell("Raksha anchors you to the shadows.");anim("anchor");}
        return anchored;
    }

    // phase 4: shadow detonation, fragments and Inner Power ------------------------------------
    static int shieldHealth(int anima,boolean duo){return (k("shieldBase")+k("shieldPerPercent")*anima)*(duo?2:1);}
    void detonation(){
        say("I WILL DRAG YOU INTO EREBUS.");anim("detonation");keeper("Hide behind the posts!");
        charging=true;shieldMax=shieldLeft=shieldHealth(anima,duo);fragmentsSpilled=0;detonateAt=now()+k("detonationTicks");busyUntil=detonateAt;fight.setNextAttack(k("detonationTicks")+2);
        // "as a blue dome surrounds him": the guide's dome forms (60 cycles), then its loop holds until it breaks or blasts.
        gfx("domeGfx");final long charge=detonateAt;later(2,"Raksha dome holds",()->{if(charging&&detonateAt==charge)gfx("domeLoopGfx");});
    }
    int fragmentTotal(){return duo?k("fragmentsDuo"):k("fragmentsSolo");}
    void shieldHit(double lp){
        shieldLeft-=(int)Math.round(lp);
        // "When the dome is attacked, it will spill out fragments ... and spills out even more when the dome is shattered"
        int due=(int)Math.floor(fragmentTotal()*2D/3D*Math.min(1D,(shieldMax-Math.max(0,shieldLeft))/(double)shieldMax));
        spill(due-fragmentsSpilled);
        if(shieldLeft<=0){charging=false;detonateAt=-1;busyUntil=now()+1;fight.setNextAttack(3);spill(fragmentTotal()-fragmentsSpilled);gfx("domeBreakGfx");
            tell("You interrupt Raksha's powerful attack before he could finish charging it.");say("RRRAAAAR!");keeper("Collect that shadow!");}
    }
    void spill(int n){
        for(int i=0;i<n;i++){WorldTile at=null;for(int tries=0;tries<40&&at==null;tries++){WorldTile s=new WorldTile(battle.random().between(5732,5758),battle.random().between(2834,2858),1),t=tile(s);if(t!=null&&(Native950BossAreas.floorFree(t,1)||insideRaksha(t)))at=t;}
            if(at==null)continue;FloorItem f=World.addGroundItem(new Item(Native950BRaksha.FRAGMENT,1),at);if(f!=null)fragments.add(f);fragmentsSpilled++;}
    }
    boolean insideRaksha(WorldTile t){return npc!=null&&t.getPlane()==npc.getPlane()&&t.getX()>=npc.getX()&&t.getX()<npc.getX()+npc.getSize()&&t.getY()>=npc.getY()&&t.getY()<npc.getY()+npc.getSize();}
    void collectFragments(Player p){
        int radius=k("fragmentRadius"),n=0;
        for(FloorItem f:new ArrayList<>(fragments))if(chebyshev(p,f.getTile())<=radius){fragments.remove(f);World.removeGroundItem(f);n++;}
        if(n>0)absorbFragments(p,n);
    }
    void absorbFragments(Player p,int n){
        if(phase!=4||!players().contains(p))return;
        int[] stacks=innerPower.computeIfAbsent(p,x->new int[1]);boolean first=stacks[0]==0;
        stacks[0]=Math.min(k("innerPowerMax"),stacks[0]+n);innerPowerIcon(p,stacks[0],first?k("innerPowerTicks"):-1);
        if(first){p.sendMessage("As the shadow anima is drawn to you, an inner power surfaces. Activating 'Inner Power' will increase damage dealt to Raksha by 10% per stack.");
            // The extra action button is not derived (LIMIT): Inner Power activates on the first absorption and lasts 30 seconds.
            innerPowerUntil.put(p,now()+k("innerPowerTicks"));achievementInnerPower.add(p);}
    }
    double innerPowerMultiplier(Player p){if(p==null)return 1D;Long until=innerPowerUntil.get(p);int[] s=innerPower.get(p);if(until==null||s==null||now()>=until)return 1D;return 1D+k("innerPowerPercent")/100D*s[0];}
    void tickInnerPower(){for(Player p:new ArrayList<>(innerPowerUntil.keySet()))if(now()>=innerPowerUntil.get(p)){innerPowerUntil.remove(p);innerPower.remove(p);innerPowerIcon(p,0,0);}}
    /**
     * Inner power on the buff bar: struct 45036 (11073 countdown, written by 4252).
     * Script 11077's current-cache case45036 reads varp9668 for its stack count.
     */
    void innerPowerIcon(Player p,int stacks,int ticks){
        if(p==null)return;
        if(battle.roster().contains(p)||battle.participants().containsKey(p))Native950BossPresentation.var(p,9668,Math.max(0,stacks),false);
        if(stacks<=0){Native950BossPresentation.clearBuff(p,INNER_POWER_BUFF);return;}
        if(ticks>0)Native950BossPresentation.buff(p,INNER_POWER_BUFF,ticks);
    }
    void tickDetonation(){
        if(!charging||detonateAt<0||now()<detonateAt)return;
        charging=false;detonateAt=-1;busyUntil=now()+1;gfx("domeBreakGfx"); // the dome is spent in the blast
        // Hiding behind one of the four hydraulic posts breaks line of sight to Raksha (projectile-clipping posts).
        for(Player p:players())if(fight.lineOfSight(p,32))fight.hit(p,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Shadow detonation").hardness(Native950BossAttack.Hardness.HARD)
            .instakill().bypass(Native950BossAttack.Bypass.LIFE_SIGNS).interactions(Native950PlayerDefensives.Interaction.RESONANCE_NONE).range(A.attack("Shadow detonation").minLifePoints(),A.attack("Shadow detonation").maxLifePoints()).oversized().build());
    }
    void clearFragments(){for(FloorItem f:fragments)World.removeGroundItem(f);fragments.clear();}

    // ------------------------------------------------------------------ damage in
    static int floor(int phase,boolean duo){int s=duo?2:1;return phase==1?k("phase1Floor")*s:phase==2?k("phase2Floor")*s:phase==3?k("phase3Floor")*s:0;}
    /** Wiki phase caps, or the phase-boundary hold during colossal stomp. */
    int effectiveFloor(){return damageFloor>=0?damageFloor:floor(phase,duo);}
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){
        if(phase==0||transition||complete||resetting||f.npc()!=npc){hit.setLifePoints(0);return;}
        double lp=hit.lifePoints()*innerPowerMultiplier(hit.source());
        if(charging){shieldHit(lp);hit.setLifePoints(lp);hit.absorb();return;}
        lp*=hide();
        if(now()<wavesUntil&&hit.kind()!=Native950BossFight.Kind.REFLECTED)lp*=k("waveDamageTakenPercent")/100D;
        // Strategies phase caps: exactly 200k LP per phase (800->600->400->200). Never advance early.
        if(phase>=1&&phase<=3){
            int cap=effectiveFloor(),have=f.lifePoints();
            if(have<=cap){lp=0;if(damageFloor<0)pendingPhase=true;}
            else{
                double room=have-cap;
                if(lp>=room){lp=room;if(damageFloor<0)pendingPhase=true;}
            }
        }
        hit.setLifePoints(lp);
    }
    public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){return phase<4||transition||charging||damageFloor>=0?Math.max(1,effectiveFloor()):0;}

    // ------------------------------------------------------------------ phases
    void advance(){
        pendingPhase=false;if(!live()||phase<1||phase>3||fight==null)return;
        // Refuse a spurious advance: wiki floors are absolute LP; require HP to actually be on the cap.
        int cap=floor(phase,duo);
        if(damageFloor<0&&fight.lifePoints()>cap+Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP)return;
        for(Player p:new ArrayList<>(flays.keySet()))endFlay(p); // their end timer belongs to the old epoch
        epoch++;charging=false;wavesUntil=0;if(siphoning){siphoning=false;gfx("siphonEndGfx");} // the siphon loop spot must not outlive the waves
        if(phase<3){
            // Strategies: "After going into the next phase for 2 and 3, Raksha will violently stomp".
            // Hold life at the boundary (600k / 400k) through the rockfall so the next 200k cannot melt during it;
            // Raksha stays targetable (wiki flanking during rockfall).
            int hold=cap;
            phase++;battle.setPhase(phase);step=0;autosDone=0;busyUntil=now()+1;damageFloor=hold;
            Native950BossHud.phase(battle,phase-1);
            if(phase==2){keeper("You may think you hear it speaking. Ignore it and focus!");say("THERE YOU ARE.");}
            else{keeper("The shadow grows thicker. You must defeat him quickly!");say("YOU ARE MY PREY.");}
            for(int i=0;i<k("transitionPools");i++){int c=i%CLUSTERS.length;spawnPool(CLUSTERS[c],c);}
            for(int c=0;c<CLUSTERS.length;c++)locAnim(crane(c),"craneDrip");
            stomp();fight.setNextAttack((int)Math.max(2,busyUntil-now()));return;
        }
        beginPhaseFour();
    }
    void beginPhaseFour(){
        transition=true;damageFloor=-1;fight.setUntargetable(true);fight.setTarget(null);fight.disengage();
        for(Pool p:pools)if(!p.dead){p.dead=true;battle.remove(p.npc);}pools.clear();clouds.clear();cloudTicks.clear();
        for(Player p:new ArrayList<>(flays.keySet()))endFlay(p);
        for(Manifestation m:manifestations)if(!m.dead){m.dead=true;battle.kill(m.npc,true);}manifestations.clear();
        say("RRRAR!");keeper("It's too dangerous. I'll open the gates. Lure him through!");say("YOU ARE UNWISE TO FREE ME.");
        openGate();phase4Since=now();
    }
    /** Strategies: phase 4 "begins with 400,000" (duo x2) - set exactly, not only heal-up. */
    void restorePhaseFourHealth(){
        int want=k("phase4Health")*scale(),have=fight.lifePoints();
        if(have<want)fight.heal(want-have);
        else if(have>want&&npc!=null)
            npc.setHitpoints(Math.max(1,Native950CombatUnits.engine(want,1.0D)));
    }
    boolean inAntechamber(Player p){WorldTile s=source(p);return s!=null&&Native950BRaksha.ANTECHAMBER.contains(s);}
    boolean inOubliette(Player p){WorldTile s=source(p);return s!=null&&Native950BRaksha.OUBLIETTE.contains(s);}
    /** Safe tile just west of the security gate (inside the antechamber, clear of the grate and blocker). */
    WorldTile antechamberRescue(){return tile(new WorldTile(5748,2847,1));}
    void tickPhaseFourEntry(){
        if(phase4Since<0)return;
        List<Player> ps=players();
        boolean allIn=!ps.isEmpty();
        for(Player p:ps)if(!inAntechamber(p))allIn=false;
        // Charge as soon as everyone has lured west; otherwise wait the full walk time from the east platform.
        if(!allIn&&now()-phase4Since<k("phase4Delay"))return;
        phase4Since=-1;
        WorldTile grate=tile(Native950BRaksha.GRATE),rescue=antechamberRescue();
        // Anyone still east of the gate (or standing on the grate) is pulled into the antechamber so the close cannot soft-lock them.
        for(Player p:ps){
            if(rescue==null)break;
            boolean onGrate=grate!=null&&p.getPlane()==grate.getPlane()&&p.getX()>=grate.getX()&&p.getX()<grate.getX()+5&&p.getY()>=grate.getY()&&p.getY()<grate.getY()+5;
            if(onGrate||inOubliette(p)||!inAntechamber(p))p.setNextWorldTile(rescue);
        }
        // BOSSAUTH vorago: "Raksha charges towards the western chamber, and is trapped above the metal grate on the floor." is the
        // transcript's {{Qact}} narration of what happens, not a game message (Transcript revid 35819855) - no chat line is sent.
        // The charge into the antechamber is an instant reposition (LIMIT: no NPC force movement); a teleported NPC reaches
        // the players' NPC list a tick later, so the visible reaction is the trapped roar two ticks later.
        fight.teleportScripted(grate);fight.setHome(grate);fight.setBlocksTiles(true);
        say("GRR.");later(2,"Raksha trapped",()->{say("NO! RELEASE ME! RELEASE ME!");anim("trapped");keeper("You must finish him quickly. The secondary defences will not hold for long!");});
        restorePhaseFourHealth();
        phase=4;battle.setPhase(4);step=0;autosDone=0;transition=false;damageFloor=-1;fight.setUntargetable(false);busyUntil=now()+2;fight.setNextAttack(3);
        Native950BossHud.phase(battle,3);
        Player t=fight.nearest(players());fight.setTarget(t);if(t!=null)fight.aggress(t);
        closeGate();
    }
    void openGate(){if(openGate==null||!openGate.live()){openGate=Native950BossObjects.hide(battle,Native950BRaksha.BLOCKER,10,Native950BRaksha.BLOCKER_TILE);gateAnim("gateOpen");}}
    /** The instance Security gate 118557 plays its open (hold) / close (hold) loc sequence as the passage opens and shuts. */
    void gateAnim(String role){int id=fx(role);if(id>=0&&gate!=null&&gate.live()&&!battle.closed())gate.animate(id);}
    /** Restores the gate blocker unless someone stands in the opening (they would be trapped in it). */
    void closeGate(){
        if(openGate==null)return;WorldTile b=tile(Native950BRaksha.BLOCKER_TILE);
        for(Player p:session.members())if(b!=null&&p.getPlane()==b.getPlane()&&p.getX()>=b.getX()&&p.getX()<=b.getX()+1&&p.getY()>=b.getY()&&p.getY()<=b.getY()+4){later(1,"Raksha gate closes",this::closeGate);return;}
        openGate.remove();openGate=null;gateAnim("gateClose");
    }

    // ------------------------------------------------------------------ script, death, reset
    public void tick(Native950BossBattle b){
        if(battle.closed()||resetting||fight==null)return;
        if(pendingPhase)advance();
        if(phase>0&&!complete){
            if(players().isEmpty()&&!resetting){resetFight();return;}
            tickClouds();tickPools();tickFlays();tickInnerPower();tickDetonation();tickPhaseFourEntry();
            for(Player p:players())collectFragments(p);
        }
    }
    void moved(Player p){if(phase==4)collectFragments(p);}
    public void died(Native950BossFight f,Player credited){
        if(f.npc()!=npc||complete)return;complete=true;epoch++;
        Native950BossHud.close(battle);
        clearHazards();
        say("The pain... subsides...");keeper("Well done. I will return Raksha to his confinement."); // BOSSAUTH vorago: "Raksha collapses on the ground." is {{Qact}} narration, not a message
        for(Player p:battle.participants().keySet())if(p!=null&&!p.hasFinished())Native950BRaksha.recordMode(p,duo);
        // Rewards land at the projector, not the corpse. Combat may skip Native950BossRewards.death when the
        // most-damage source is null; PAID blocks a later duplicate when both paths fire.
        payKillRewards(credited);
        final WorldTile at=source(new WorldTile(npc));
        battle.after(Math.max(1,f.profile().deathTicks),"Raksha subdued",bb->{
            if(battle.closed())return;final NPC subdued=battle.place(Native950BRaksha.SUBDUED,at);openGate();
            battle.after(k("confinementDelay"),"Raksha confinement",bbb->{if(battle.closed())return;battle.remove(subdued);battle.resetParticipants();spawnShackled();});
        });
    }
    public void playerDied(Native950BossFight f,Player p){if(f.npc()==npc)playerGone(p,true);}
    public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){if(f.npc()==npc&&why!=Native950BossFight.Leave.LEASH)playerGone(p,why==Native950BossFight.Leave.DEATH);}
    void playerGone(Player p,boolean death){
        if(death&&phase>0&&!complete&&fight!=null)say(phase==1?"RRRROOOOOAARRR!":"JOIN ME IN TORMENT.");
        endFlay(p);cloudTicks.remove(p);if(innerPower.remove(p)!=null)innerPowerIcon(p,0,0);innerPowerUntil.remove(p);Native950BossStatus.clear(p,"raksha-armour-break");
    }
    void clearHazards(){
        charging=false;detonateAt=-1;wavesUntil=0;phase4Since=-1;
        for(Pool p:pools)if(!p.dead){p.dead=true;battle.remove(p.npc);}pools.clear();clouds.clear();cloudTicks.clear();
        for(Player p:new ArrayList<>(flays.keySet()))endFlay(p);
        for(Manifestation m:manifestations)if(!m.dead){m.dead=true;battle.remove(m.npc);}manifestations.clear();
        clearFragments();for(Player p:new ArrayList<>(innerPower.keySet()))innerPowerIcon(p,0,0);innerPower.clear();innerPowerUntil.clear();
    }
    /** Nobody left inside: Raksha returns to his shackles at full health (a fresh attempt on the next approach). */
    void resetFight(){
        Native950BossHud.close(battle);
        resetting=true;epoch++;clearHazards();phase=0;
        if(npc!=null&&Native950BossBattle.of(npc)==battle)battle.remove(npc);
        battle.resetParticipants();npc=null;fight=null;
        battle.after(1,"Raksha returns to his shackles",b->{if(battle.closed())return;resetting=false;spawnShackled();closeGate();});
    }
    public void closed(Native950BossBattle b){epoch++;clearFragments();for(Player p:new ArrayList<>(flays.keySet()))endFlay(p);}

    // ------------------------------------------------------------------ rewards
    /**
     * Ensures the projector loot (and Beasts KC) fire even when the combat credit is missing or the kill
     * NPC's damage ledger was emptied before {@link Native950BossRewards#death}.
     */
    void payKillRewards(Player credited){
        if(battle.practice()||npc==null)return;
        // Kill-NPC ledger can be empty by the time death fires; participants() still has the damagers.
        Map<Player,Integer> rank=Native950BossLoot.ranking(battle,npc);
        if(rank.isEmpty())rank=Native950BossLoot.ranking(battle);
        Player payTo=credited!=null&&rank.containsKey(credited)?credited:null;
        if(payTo==null&&!rank.isEmpty())payTo=rank.keySet().iterator().next();
        if(payTo==null)return;
        if(!Native950BossLoot.ranking(battle,npc).isEmpty()){Native950BossRewards.death(npc,payTo);return;}
        // Empty kill ledger: BossRewards.pay would no-op after setting PAID - place loot ourselves, then
        // death() marks PAID so a later combat credit cannot double-drop.
        for(Player p:rank.keySet())Native950BossKillCount.record(p,battle.key(),battle.hardMode(),battle.recordTicks());
        Native950BossLoot.drop(battle,npc,payTo);
        Native950BossRewards.death(npc,payTo);
    }

    /** "the Keeper will place an item in front of the security projector"; "In duo encounters, each player receives their own reward". */
    void rewards(Native950BossLoot.Kit kit){
        WorldTile at=tile(Native950BRaksha.REWARD);
        Map<Player,Integer> recipients=new LinkedHashMap<>(kit.ranking());
        // Ranking can be empty if the kill NPC ledger was cleared early; fall back to living arena damagers.
        if(recipients.isEmpty())for(Map.Entry<Player,Integer> row:battle.participants().entrySet())
            if(row.getKey()!=null&&!row.getKey().hasFinished()&&row.getKey().isNative950()&&row.getValue()!=null&&row.getValue()>0
                    &&battle.arena()!=null&&battle.arena().contains(row.getKey()))recipients.put(row.getKey(),row.getValue());
        for(Player p:recipients.keySet()){
            if(!duo&&!battle.practice()){
                if(anima==0)Native950AchievementEvents.mark(p,2951,0);
                if(achievementPhaseOneFullAnima)Native950AchievementEvents.mark(p,2952,0);
                if(!achievementInnerPower.contains(p))Native950AchievementEvents.mark(p,2953,0);
            }
            List<Item> items=new ArrayList<>(kit.roll("main"));
            for(Item i:new ArrayList<>(items))if(i.getId()==44815)items.add(new Item(44814,i.getAmount())); // light and dark animica "dropped together in the same quantities"
            items.addAll(kit.roll("uniques"));items.addAll(kit.roll("tertiary"));
            kit.awardAt(p,at,items);
            p.sendMessage("The Keeper places a reward in front of the security projector.");
        }
    }

    // ------------------------------------------------------------------ live-check previews (;;nxt boss rakshafx)
    static final List<String> SELF_GFX=Arrays.asList("magicLaunch","tailSweepGfx","tailSweepGfx2","stompGfx","bombLaunch","bombardmentLaunch","siphonGfx","siphonEndGfx","domeGfx","domeLoopGfx","domeBreakGfx");
    static final List<String> PLAYER_GFX=Arrays.asList("magicImpact","bombStun","flayGfx");
    static final List<String> TILE_GFX=Arrays.asList("bombTarget","bombImpact","bombCloud","waveGfx","rockFall","rockImpact","orbGfx");
    static final List<String> GEOMETRY=Arrays.asList("projectileStartHeight","projectileEndHeight","bombEndHeight");
    static final List<String> NPC_SEQ=Arrays.asList("melee","ranged","magic","tailSweep","charge","bomb","bombardment","stomp","stompEnd","mindFlay","detonation","siphon","siphonLoop","siphonEnd","anchor","trapped","breakFree","death");
    static final List<String> ADD_SEQ=Arrays.asList("manifestAttack","manifestFrenzy");
    static final List<String> PROJECTILES=Arrays.asList("magicProjectile","rangedProjectile","bombProjectile");
    static final List<String> LOC_SEQ=Arrays.asList("shacklesBreak","shacklesIdle","gateOpen","gateClose","craneDrip");
    /** The skeleton (frame base) an animaya sequence animates: its keyframe file in index 56 starts u8 version, u16 base. */
    static int skeleton(int sequence){
        byte[] raw=com.rs.cache.Cache.STORE.getIndexes()[20].getFile(sequence>>>7,sequence&127);if(raw==null)return -1;
        com.rs.cache.loaders.AnimationDefinitions d=com.rs.cache.loaders.AnimationDefinitions.decodeStrict947(sequence,raw,null);if(d.modernInt25<0)return -1;
        byte[] keys=com.rs.cache.Cache.STORE.getIndexes()[56].getFile(d.modernInt25,0);return keys==null||keys.length<3?-1:((keys[1]&255)<<8)|(keys[2]&255);
    }
    static int standOf(int render){
        com.rs.cache.loaders.RenderAnimDefinitions r=com.rs.cache.loaders.RenderAnimDefinitions.decodeStrict947(render,com.rs.cache.Cache.STORE.getIndexes()[2].getFile(32,render),null);
        return r.standAnimation>=0?r.standAnimation:r.loopAnimations!=null&&r.loopAnimations.length>0?r.loopAnimations[0]:-1;
    }
    /** Every bound role is a presentation.tsv row of its kind, and every NPC sequence runs on its actor's own skeleton. */
    static void verifyFx(){
        int raksha=skeleton(standOf(4494)),dinosaur=skeleton(standOf(4390)),pool=skeleton(standOf(4497));
        if(raksha!=5100||dinosaur!=5010||pool!=5103)throw new IllegalStateException("Raksha fx skeletons changed: "+raksha+"/"+dinosaur+"/"+pool);
        for(String role:FX.stringPropertyNames()){int id=fx(role);if(id<0||GEOMETRY.contains(role))continue;
            String kind=NPC_SEQ.contains(role)||ADD_SEQ.contains(role)?"SEQ":PROJECTILES.contains(role)?"PROJ":LOC_SEQ.contains(role)?"LOCSEQ":SELF_GFX.contains(role)||PLAYER_GFX.contains(role)||TILE_GFX.contains(role)?"SPOT":null;
            if(kind==null)throw new IllegalStateException("Raksha fx role without a kind: "+role);
            if(!Native950BossPresentation.allows(Native950BRaksha.KEY,kind,id))throw new IllegalStateException("Raksha fx "+role+"="+id+" is not a presentation.tsv "+kind+" row");
            if(NPC_SEQ.contains(role)&&skeleton(id)!=raksha||ADD_SEQ.contains(role)&&skeleton(id)!=dinosaur)throw new IllegalStateException("Raksha fx "+role+"="+id+" is not on its actor's skeleton");}
        int[][] deaths={{Native950BRaksha.RAKSHA,raksha},{Native950BRaksha.POOL,pool},{Native950BRaksha.MANIFESTATION,dinosaur}};
        for(int[] d:deaths){int seq=Native950BossProfiles.profile(Native950BRaksha.KEY,d[0]).deathAnim;if(seq>=0&&(skeleton(seq)!=d[1]||!Native950BossPresentation.allows(Native950BRaksha.KEY,"SEQ",seq)))throw new IllegalStateException("Raksha death sequence "+seq+" of "+d[0]+" is unproven");}
        if(!Native950BuffBar.driven(INNER_POWER_BUFF))throw new IllegalStateException("Inner power buff 45036 is not on the buff bar");
    }
    /** Plays one fx.properties role (visual only, no damage) on this instance's Raksha, the caller or the caller's tile. */
    String preview(Player p,String role){
        if(!shows()||npc==null)return "No live Raksha in your instance.";
        if("clear".equals(role)){clearGfx();return "Cleared Raksha's first spot slot.";}
        int id=fx(role);if(id<0||GEOMETRY.contains(role))return "Unknown or unbound role \""+role+"\". Try ;;nxt boss rakshafx list";
        String where="on Raksha";
        if(SELF_GFX.contains(role))gfx(role);
        else if(PLAYER_GFX.contains(role)){gfxOn(p,role);where="on you";}
        else if(TILE_GFX.contains(role)){tileGfx(new WorldTile(p),role);where="on your tile";}
        else if("bombProjectile".equals(role)){shootTile(new WorldTile(p),role,A.telegraphTicks("Shadow bomb"));where="to your tile";}
        else if(role.endsWith("Projectile")){shoot(p,role,2);where="at you (lands in 2 ticks)";}
        else if(role.startsWith("shackles")){locAnim(shackles(),role);where="on the Shackles";}
        else if("craneDrip".equals(role)){for(int c=0;c<CRANES.length;c++)locAnim(crane(c),role);where="on the four cranes";}
        else if(role.startsWith("gate")){gateAnim(role);where="on the Security gate";}
        else if(role.startsWith("manifest")){Native950BossFight add=null;for(Manifestation m:manifestations)if(!m.dead&&battle.fight(m.npc)!=null)add=battle.fight(m.npc);if(add==null)return "No live shadow manifestation (phase 3).";add.animate(id);where="on a shadow manifestation";}
        else fight.animate(id);
        return "Played "+role+" = "+id+" "+where+".";
    }
    /** A raw allow-listed id (presentation.tsv), for checking the UNBOUND candidates live. */
    String previewRaw(Player p,boolean sequence,int id){
        if(!shows()||npc==null)return "No live Raksha in your instance.";
        if(!Native950BossPresentation.allows(Native950BRaksha.KEY,sequence?"SEQ":"SPOT",id))return (sequence?"Sequence ":"Spot animation ")+id+" is not a Raksha presentation.tsv row.";
        if(sequence)fight.animate(id);else fight.graphic(id);
        return "Played "+(sequence?"sequence ":"spot animation ")+id+" on Raksha.";
    }

    // ------------------------------------------------------------------ helpers / adds
    static final class Cloud {final WorldTile tile;final long until;Cloud(WorldTile t,long u){tile=new WorldTile(t);until=u;}}
    static final class Flay {final long until;final List<NPC> orbs=new ArrayList<>();Native950BossStatus.Effect lock;Flay(long u){until=u;}}
    final class Pool implements Native950BossEncounter {
        final int cluster,spot;NPC npc;boolean dead;
        Pool(int cluster,int spot){this.cluster=cluster;this.spot=spot;}
        public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);}
        public boolean move(Native950BossFight f){return true;}
        public boolean tick(Native950BossFight f){return false;}
        public boolean aggressive(Native950BossFight f){return false;}
        public void died(Native950BossFight f,Player credited){dead=true;}
    }
    final class Manifestation implements Native950BossEncounter {
        NPC npc;boolean dead;int attacks;
        public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);f.setNextAttack(A.cooldownTicks("Shadow manifestation"));
            List<Player> ps=players();if(!ps.isEmpty()){Player t=ps.get(battle.random().between(0,ps.size()-1));f.setTarget(t);f.aggress(t);}} // "their aggression is completely random in duo encounters"
        public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){return current!=null&&eligible.contains(current)?current:f.randomOf(eligible);}
        public boolean tick(Native950BossFight f){
            Player t=f.target();if(dead||t==null||!live()||now()<f.nextAttackTick()||f.distance(t)!=1)return false;
            if(attacks>=k("manifestFrenzyAfter")){attacks=0;int hits=k("manifestFrenzyHits");f.setNextAttack(hits+A.cooldownTicks("Shadow manifestation"));
                int frenzy=fx("manifestFrenzy");if(frenzy>=0)f.animate(frenzy);
                for(int i=0;i<hits;i++){final Player target=t;later(i,"Shadow manifestation frenzy",()->{if(!dead&&players().contains(target))f.hit(target,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Shadow manifestation frenzy").range(0,A.attack("Shadow manifestation frenzy").maxLifePoints()).prayer(A.attack("Shadow manifestation frenzy").prayer())
                    .onLand(l->{if(l.result()!=null&&l.result().applied()&&!l.result().missed())armourBreak(l.target());}).build());});}
                return false;}
            attacks++;f.setNextAttack(A.cooldownTicks("Shadow manifestation"));
            int swing=fx("manifestAttack");if(swing>=0)f.animate(swing);
            f.hit(t,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Shadow manifestation").range(0,A.attack("Shadow manifestation").maxLifePoints()).prayer(A.attack("Shadow manifestation").prayer())
                .onLand(l->{if(l.result()!=null&&l.result().applied()&&!l.result().missed())drain(l.target());}).build());
            return false;
        }
        public void died(Native950BossFight f,Player credited){dead=true;}
    }
    /** "their attacks drain combat stats by 3 levels each and shorten the duration of overload timers". */
    void drain(Player p){
        if(p.getOverloadDelay()>0){p.setOverloadDelay(Math.max(0,p.getOverloadDelay()-k("manifestOverloadTicks")));return;}
        for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC})Native950BossPlayer.drainSkill(p,skill,k("manifestDrain"));
    }
    void armourBreak(Player p){Native950BossStatus.apply(p,"raksha-armour-break",1,k("armourBreakTicks"),new Native950BossStatus.Spec().maxStacks(100).armourReduction(.01));}
}
