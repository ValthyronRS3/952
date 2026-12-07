package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/** Four-stage native Araxxor fight. Values without a published timing are listed in LIMITATIONS.md. */
final class Native950BAraxxorEncounter implements Native950BossEncounter, Native950BossBattle.Script {
    final Native950BAraxxor owner; final Native950BossBattle battle; final boolean privateFight;
    final Native950AchievementAraxxor.Trace achievement=new Native950AchievementAraxxor.Trace();
    Native950BossFight fight; NPC npc;
    final List<NPC> minions=new ArrayList<>(); final List<Bomb> bombs=new ArrayList<>(); final List<AcidCarrier> carriers=new ArrayList<>();
    final Map<Player,Cocoon> cocoons=new IdentityHashMap<>(); final Map<Player,Sludge> sludge=new IdentityHashMap<>();
    final Set<Player> looted=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    final Set<Player> eligibleLoot=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    final Native950BossObjects.Handle[] webs=new Native950BossObjects.Handle[3], blockers=new Native950BossObjects.Handle[3];
    final WorldTile[] webTiles={new WorldTile(4506,6273,1),new WorldTile(4513,6264,1),new WorldTile(4511,6252,1)};
    final Map<Player,Integer> darkHits=new IdentityHashMap<>(),dodges=new IdentityHashMap<>();
    Native950BossObjects.Handle corpse,light,acidPool,wall,ramp;
    int rotation,path,phase=1,startForm,baseRage,gain,acidRage,acidLeft,acidHeld,rampAcid,spawned,healingPool,phase1Left,lastSpecial=-1,autos,nextSpecial;
    int wallDamage,chargeDirection,chargeGeneration,roofHealed,araxxiAcid,carriersSpawned; boolean gavin;
    long burnEnds,holdUntil,webUntil,lastIncoming=-1,darkUntil,nextLight,nextCharge,chargeEnds,spawnAt;
    WorldTile lightTile; Player lootPlayer;
    boolean rampBroken,complete,transition,half,quarter,gavinHelper;
    // BOSSAUTH araxxor: cited constants (attacks.tsv const: rows), the Cowardice counter and the noxious-fumes state
    static final Native950BossAttacks A=Native950BossAttacks.load(Native950BAraxxor.KEY);
    int cowardTicks;long fumesAt;final Map<Player,Integer> fumeHits=new IdentityHashMap<>();
    // av-araxxor (BOSS AV): presentation roles from fx.properties (Native950BAraxxorVisuals) and the 1515 overlay state
    long chargeShownAt=-1; boolean burnBar;
    static final int DEVOUR_TICKS=16; // the takeover sequence 24062 / spot 5000 run 485 / 484 client cycles = 16 ticks
    static final int WEB_TICKS=16; // boss guide struct 30562: "A web shielding will cover the boss for 10 seconds" (web spot 4987 = 480 cycles)
    int fx(String role){return Native950BAraxxorVisuals.fx(role);}
    boolean araxxi(){return npc!=null&&npc.getId()==19464;}
    void anim(String role){int id=fx(role);if(id>=0&&fight!=null&&!battle.closed())fight.animate(id);}
    void gfx(String role){int id=fx(role);if(id>=0&&fight!=null&&!battle.closed())fight.graphic(id);}
    void gfxOn(com.rs.game.Entity on,String role){int id=fx(role);if(id>=0&&fight!=null&&on!=null&&!battle.closed())fight.graphic(on,id);}
    void playerAnim(Player p,String role){int id=fx(role);if(id>=0&&p!=null&&!battle.closed())Native950BossPresentation.animate(p,id,battle);}
    void tileGfx(WorldTile t,String role){int id=fx(role);if(id>=0&&t!=null&&!battle.closed())Native950BossPresentation.tileGraphic(t,id);}
    /** A projectile from Araxxor that lands exactly {@code ticks} ticks from now. */
    int shoot(com.rs.game.Entity to,String role,int ticks,int startHeight,int flightCycles){int id=fx(role);if(id<0||fight==null||to==null||battle.closed())return 0;
        return fight.projectile(to,id,Native950BAraxxorVisuals.landing(Native950BAraxxorVisuals.mouth(npc),new WorldTile(to),ticks,startHeight,fx("projectileEndHeight"),flightCycles));}
    /** A projectile between two tiles of this battle's arena (spiders on the ceiling, a minion, a tile telegraph). */
    int shootTile(WorldTile from,WorldTile to,String role,int ticks,int startHeight,int endHeight,int flightCycles){int id=fx(role);if(id<0||from==null||to==null||battle.closed()||!battle.arena().contains(from)||!battle.arena().contains(to))return 0;
        return Native950BossPresentation.projectile(from,to,id,Native950BAraxxorVisuals.landing(from,to,ticks,startHeight,endHeight,flightCycles));}
    /** A tile above and beside {@code t} inside the arena, for attacks from the ceiling; null when none. */
    WorldTile above(WorldTile t,int dx,int dy){for(int[] o:new int[][]{{dx,dy},{-dx,dy},{dx,-dy},{-dx,-dy},{0,dy},{dx,0}}){WorldTile c=new WorldTile(t.getX()+o[0],t.getY()+o[1],t.getPlane());if(battle.arena().contains(c))return c;}return null;}
    Native950BAraxxorEncounter(Native950BAraxxor owner,Native950BossBattle battle,boolean privateFight){this.owner=owner;this.battle=battle;this.privateFight=privateFight;rotation=Native950BossRotations.current(Native950BAraxxor.KEY);}
    static String rotationName(int index){return new String[]{"Minions and Acid","Acid and Darkness","Minions and Darkness"}[index];}
    WorldTile tile(int x,int y){return battle.tile(new WorldTile(x,y,1));}
    WorldTile source(WorldTile t){return battle.instance()==null?new WorldTile(t):Native950BossAreas.sourceOf(battle.instance(),t);}
    List<Player> players(){List<Player> out=new ArrayList<>();for(Player p:battle.roster().members())if(!p.isDead()&&!p.hasFinished()&&battle.arena().contains(p)&&(battle.instance()==null||Native950Instances.of(p)==battle.instance()))out.add(p);return out;}
    boolean duo(){return battle.roster().atStart().size()>1||battle.roster().members().size()>1;}
    int rage(){return Math.max(0,baseRage+gain+acidRage);}
    double multiplier(){return 1D+rage()/100D;}
    void message(String text){for(Player p:players())p.sendMessage(text);}
    void initialise(){
        spawnAt=Native950BossClock.now()+15;
        for(int i=0;i<3;i++){
            WorldTile t=webTiles[i];
            if(Native950BossRotations.araxxorPathOpen(rotation,i+1))webs[i]=battle.placeObject(91667+i,10,0,t,0);
            blockers[i]=battle.placeObject((open(i+1)?new int[]{91504,91509,91511}:new int[]{91508,91510,91512})[i],10,0,new WorldTile(new int[]{4504,4512,4507}[i],new int[]{6272,6261,6248}[i],1),0);
        }
    }
    void spawnBoss(){
        List<Player> ps=players();if(ps.isEmpty()){spawnAt=Native950BossClock.now()+1;return;}
        Player leader=ps.get(0);baseRage=0;for(Player p:ps)baseRage=Math.max(baseRage,Native950BossEnrage.get(p,Native950BAraxxor.KEY));
        boolean preferred=privateFight||leader.getInventory().containsItem(33870,1);
        int style=Native950MeleeCombat.loadout(leader).style();
        boolean armed=leader.getEquipment().getWeaponId()!=-1;
        startForm=preferred&&armed&&style>=0&&style<=2?new int[]{19463,19462,19457}[style]:new int[]{19457,19462,19463}[battle.random().between(0,2)];
        npc=battle.spawn(startForm,Native950BAraxxor.HOME,this);spawnAt=Long.MAX_VALUE;nextSpecial=battle.random().between(1,5);acidLeft=100*(duo()?2:1);
    }
    public void attached(Native950BossFight f){fight=f;f.setRespawn(Native950BossFight.Respawn.NEVER);f.setRun(true);f.setDefences(defences());anim("dropIn");gfx("dropInGfx");f.setNextAttack(4);if(fx("hudAraxxor")>=0)Native950BossHud.track(battle,f.npc(),fx("hudAraxxor"));}
    Native950BossDefences defences(){return Native950BossDefences.builder().stunImmune(true).bindImmune(true).poisonImmune(true).drainImmune(true).deflectImmune(true).immuneToFamiliars(true).build();}
    public boolean wantsIdleTicks(Native950BossFight f){return true;}
    public boolean move(Native950BossFight f){if(phase==4||phase==2&&path==3||f.now()<holdUntil||f.now()<webUntil||transition)return true;Player p=f.target();return p!=null&&f.distance(p)<= (f.profile().damageType==0?3:7)&&f.lineOfSight(p,7);}
    public boolean tick(Native950BossFight f){
        Player p=f.target();if(p==null||complete||transition||f.now()<holdUntil||f.now()<webUntil||f.now()<f.nextAttackTick())return false;
        if(phase==4){if(!half&&f.lifePoints()<=50000){half=true;message("Araxxi starts to get enraged.");}if(!quarter&&f.lifePoints()<=(duo()?35000:25000)){quarter=true;gain+=20;message("Araxxi unleashes a putrid acid wave!");for(Player q:players()){f.drainAdrenaline(q,500);sludge.put(q,new Sludge(f.now(),new WorldTile(npc)));}}}
        // BOSSAUTH araxxor: "putrid" (Transcript:Araxxi); on the darkness-path ceiling "He also uses the egg bomb attack" (Araxxi/Strategies),
        // so the special count runs there too; an auto that cannot be made (no line of sight, melee form out of reach) keeps the
        // attack timer (he strikes as soon as he can) and feeds Cowardice
        if((phase<4||!half)&&autos>=nextSpecial){special(p);autos=0;cowardTicks=0;return false;}
        if(!f.lineOfSight(p,10)||!autoAttack(p)){coward(p);return false;}
        cowardTicks=0;autos++;if(phase==4&&quarter)gain+=5;else if(phase==4&&half&&autos%2==0)gain++;
        f.setNextAttack(phase==2&&path==3?12:phase==3||phase==4&&half?3:4);return false;
    }
    void auto(Player p){autoAttack(p);}
    /** One auto-attack; false when none could be made (the melee form out of reach). */
    boolean autoAttack(Player p){
        int style=fight.profile().damageType;
        if(phase==2&&path==3)style=autos%2==0?1:2;
        else if(phase==4)style=fight.distance(p)<=1?(battle.random().chance(.5)?0:2):Native950CombatPrayer.protecting(p,2)?1:2;
        else if(fight.distance(p)<=1)style=0;
        if(style==0&&fight.distance(p)>3)return false;
        final int used=style;final boolean ceiling=phase==2&&path==3,ax=araxxi();fight.face(p);
        if(!ceiling){anim(style==0?(ax?"araxxiMelee":"autoMelee"):style==1?(ax?"araxxiRanged":"autoRanged"):(ax?"araxxiMagic":"autoMagic"));if(style==2)gfx("magicLaunch");else if(style==1)gfx("rangedLaunch");}
        int maximum=(int)Math.min(100000,(phase==4?1653:1341)*multiplier());
        Native950BossAttack attack=Native950BossAttack.of(style==0?Native950BossAttack.Type.MELEE:style==1?Native950BossAttack.Type.RANGED:Native950BossAttack.Type.MAGIC)
            .name("Araxyte auto").range(0,maximum).oversized().prayer(.5).accuracyValue((int)Math.min(Integer.MAX_VALUE,2458D*(1+rage()/50D))).onLand(l->{
                Player q=l.target();if(used==2)gfxOn(q,"magicImpact");else if(used==1)gfxOn(q,"rangedImpact");if(used==1){if(q.getPoisonImmune()>com.rs.utils.Utils.currentTimeMillis())q.setPoisonImmune(q.getPoisonImmune()-600);else fight.poison(q,250,17,Native950BossDot.Decay.LINEAR);}
                if(used==2){fight.drainRunEnergy(q,5);if(q.getOverloadDelay()>0)q.setOverloadDelay(Math.max(1,q.getOverloadDelay()-1));else if(q.getSupremeOverloadDelay()>0)q.setSupremeOverloadDelay(Math.max(1,q.getSupremeOverloadDelay()-1));else for(int stat:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC})Native950BossPlayer.drainSkill(q,stat,1);}
                if(q.getPrayer().usingPrayer(1,Native950CombatPrayer.SOUL_SPLIT)){if(phase==4)fight.drainPrayer(q,Math.max(1,l.result().lifePoints()/10));else fight.heal(Math.max(1,l.result().lifePoints()/10));}
                if(used==0&&phase<4&&battle.random().chance(.25))fight.dot(q,Native950BossDot.builder("araxxor-melee-bleed").maxHits(battle.random().between(3,5)).interval(2).lifePoints((bleed,random)->100*multiplier()).type(Native950BossAttack.Type.TYPELESS,Native950BossAttack.Hardness.HARD).freedomClears(true).build());
            }).build();
        List<Player> ps=players();if(duo()){Player other=null;for(Player q:ps)if(q!=p)other=q;if(other==null||Math.max(Math.abs(other.getX()-p.getX()),Math.abs(other.getY()-p.getY()))>3){fight.hitLater(p,attack,style==2?1:2);fight.hitLater(p,attack,style==2?1:2);}else{fight.hitLater(p,attack,style==2?1:2);fight.hitLater(other,attack,style==2?1:2);}}
        else fight.hitLater(p,attack,style==2?1:style==1?2:0);
        if(style!=0){int delay=style==2?1:2;Set<Player> shot=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());shot.add(p);
            if(duo())for(Player q:ps)if(q!=p&&Math.max(Math.abs(q.getX()-p.getX()),Math.abs(q.getY()-p.getY()))<=3)shot.add(q);
            for(Player q:shot)autoProjectile(q,style==1?"rangedProjectile":"magicProjectile",delay,ceiling);}
        return true;
    }
    /** The auto-attack projectile lands on the hit's own tick; on the darkness path it falls from the ceiling beside the target. */
    void autoProjectile(Player q,String role,int ticks,boolean ceiling){
        if(ceiling){WorldTile from=above(new WorldTile(q),4,2);if(from!=null&&shootTile(from,new WorldTile(q),role,ticks,fx("ceilingStartHeight"),fx("projectileEndHeight"),ticks*30)>0)return;}
        shoot(q,role,ticks,fx("projectileStartHeight"),ticks*30);
    }
    Native950BossAttack hard(String name,int lp){return Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name(name).hardness(Native950BossAttack.Hardness.HARD).range(lp,lp).oversized().build();}
    void special(Player p){
        int chosen;
        if(phase==2&&path==3)chosen=3; // BOSSAUTH araxxor: on the ceiling the egg bomb is his only special (Araxxi/Strategies, Darkness path notes)
        else if(phase==4)chosen=araxxiSpecial();
        else{
            List<Integer> pool=new ArrayList<>(Arrays.asList(0,1,2));if(phase==2&&path==2)pool.remove(Integer.valueOf(2));
            if(phase>=2)pool.add(3);
            if((phase==2&&path==1||phase>=3&&open(1))&&spawned<(duo()?40:20))pool.add(4);
            if((phase==2&&path==2||phase==3&&open(2)))pool.add(5);
            if(phase>=3&&open(3))pool.add(6);
            if(phase==3&&open(2)&&acidLeft>0)pool.add(7);
            if(phase<3)pool.remove(Integer.valueOf(lastSpecial));
            chosen=pool.get(battle.random().between(0,pool.size()-1));
            if(phase==2&&path==1&&spawned==0&&lastSpecial<0)chosen=3;
        }
        lastSpecial=chosen;nextSpecial=chosen==2?4:chosen==5||chosen==6?7:5;fight.setNextAttack(phase==2&&path==3?12:4);
        switch(chosen){case 0:cleave(p);break;case 1:webShield();break;case 2:cocoon();break;case 3:eggBomb(p);break;case 4:summon();break;case 5:bomb(p);break;case 6:darkness(17);break;case 7:acidCarrier();break;case 8:int amount=Math.min(acidLeft,battle.random().weighted(Arrays.asList(25,50,75),new double[]{A.constant("araxxiAcid25Weight"),A.constant("araxxiAcid50Weight"),A.constant("araxxiAcid75Weight")})); /* BOSSAUTH araxxor: "most commonly does so in batches of 50 units" */acidLeft-=amount;acidRage+=(int)(amount/2.5);araxxiAcid+=amount;message("Araxxi absorbs some of the left over acid.");break;}
    }
    /** BOSSAUTH araxxor: Araxxi's specials (Araxxi/Strategies, "Araxxi's special attacks"): path-specific specials take priority over the
     *  standard ones - acid absorption, then minions, then darkness - she never uses the same special twice in a row, and cleave is her
     *  most common standard special (weights APPROXIMATED, attacks.tsv). */
    int araxxiSpecial(){
        for(int s:new int[]{8,4,6})if(s!=lastSpecial&&(s==8?open(2)&&acidLeft>0:s==4?open(1)&&spawned<(duo()?40:20):open(3)))return s;
        int[][] table={{0,A.constant("araxxiCleaveWeight")},{1,A.constant("araxxiWebWeight")},{2,A.constant("araxxiCocoonWeight")}};
        List<Integer> standard=new ArrayList<>();double[] w=new double[table.length];int n=0;
        for(int[] row:table)if(row[0]!=lastSpecial){standard.add(row[0]);w[n++]=row[1];}
        return battle.random().weighted(standard,Arrays.copyOf(w,n));
    }
    boolean open(int path){return Native950BossRotations.araxxorPathOpen(rotation,path);}
    void cleave(Player target){
        anim(araxxi()?"araxxiCleave":"cleave");gfx("cleaveGfx");holdUntil=fight.now()+4;
        if(fight.distance(target)>1&&!immune(target)&&!(phase==2&&path==2)){WorldTile near=new WorldTile(npc.getX()+2,npc.getY()-1,npc.getPlane());if(Native950BossAreas.floorFree(near,1))fight.knockback(target,near,1);}
        battle.after(4,"Araxxor cleave",b->{if(complete||transition)return;for(Player p:players()){int d=fight.distance(p);if(d<=2)fight.hit(p,hard("Cleave",(int)(4000*multiplier()*(duo()?2:1)*(d<=1?1:.5))));}
            // BOSSAUTH araxxor: "Letting Araxxor cleave his minions (5% rage plus 5% rage for each minion cleaved)"; "The range of cleave is four
            // squares against spider minions" (Araxxi/Strategies) - measured from his footprint
            int cleaved=0;for(NPC n:new ArrayList<>(minions))if(!n.isDead()&&!n.hasFinished()&&footDistance(n)<=A.constant("cleaveMinionRange")){fight.damageNpc(n,4000*multiplier(),Hit.HitLook.REGULAR_DAMAGE);cleaved++;}
            if(cleaved>0)gain+=A.constant("cleaveRageBase")+A.constant("cleaveRagePerMinion")*cleaved;rotateTarget();});
    }
    void webShield(){anim("webShield");gfx("webGfx");webUntil=fight.now()+WEB_TICKS;for(int i=1;i<=5;i++)battle.after(i*3,"Araxxor web heal",b->{if(!complete&&fight.now()<=webUntil&&lastIncoming!=fight.now())fight.heal(duo()?2000:1000);});}
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){
        if(transition||phase==2&&path==3){hit.setLifePoints(0);return;}
        if(mirrorAlive()&&hit.npcSource()==null){hit.setLifePoints(0);return;}
        if(f.now()<webUntil&&hit.lifePoints()>0){lastIncoming=f.now();hit.setLifePoints(hit.lifePoints()*.5);if(hit.source()!=null&&hit.kind()!=Native950BossFight.Kind.CONJURE&&hit.kind()!=Native950BossFight.Kind.REFLECTED&&!(hit.ability()!=null&&hit.ability().contains("Puncture")))f.hit(hit.source(),hard("Web shield reflection",(int)Math.min(1000000D,hit.lifePoints()*Math.min(2,1+rage()/900D))));/* BOSSAUTH araxxor: clamp to the attack range (an oversized fixture hit threw and isolated the hook) */}
        if(phase==4&&f.lifePoints()<=50000&&f.lifePoints()>(duo()?35000:25000)&&hit.lifePoints()>5000)hit.setLifePoints(5000+(hit.lifePoints()-5000)*.25);
    }
    boolean mirrorAlive(){for(NPC n:minions)if(n.getId()==19468&&!n.isDead()&&!n.hasFinished())return true;return false;}
    public int lethal(Native950BossFight f,Native950BossFight.Incoming h){if(phase<=2){
        // Devotion37167177 explicitly counts Araxxor reaching zero in phases1/2.
        // NPC-origin mirrorback damage has no player source; do not award a nearby player.
        if(h.source()!=null)Native950DefensiveAbilities.killed(h.source());
        message("The spiders above in the cavern refuse to allow Araxxor to die!");ceilingHeal();return 5000;
    }if(phase==3){if(healingPool>0){int heal=Math.min(30000,healingPool);healingPool-=heal;roofHealed+=heal;ceilingHeal();if(healingPool==0)message("The spiders above run out of energy to heal Araxxor.");return heal;}finalPhase();return 1;}return 0;}
    void cocoon(){anim("cocoon");gfx("cocoonGfx");for(Player p:players()){cleanupCocoon(p);int needed=immune(p)?duo()?4:2:5;cocoons.put(p,new Cocoon(needed,fight.now()));fight.effect(p,"araxxor-cocoon",1,1000,new Native950BossStatus.Spec().lockWalk(true).lockAttack(true).freedomClears(false).refusal("You can't attack while transmogrified into this form."));fight.defensiveReset(p,15);gfxOn(p,"cocoonPlayerGfx");}rotateTarget();}
    void rotateTarget(){Player current=fight.target();if(current==null||!duo()||fight.threat().provokeRequested(current))return;for(Player p:players())if(p!=current){fight.aggress(p);break;}}
    boolean immune(Player p){return p.isStunImmune()||p.isFreezeImmune()||Native950Abilities.stunImmune(p);}
    public boolean escapeClick(Native950BossFight f,Player p,NPC clicked){Cocoon c=cocoons.get(p);if(c==null||clicked!=null&&clicked!=npc)return false;if(!c.inescapable&&--c.clicks<=0){cleanupCocoon(p);p.sendMessage("You successfully struggle free from the cocoon.");gfxOn(p,"cocoonRelease");}return true;}
    void cleanupCocoon(Player p){cocoons.remove(p);Native950BossStatus.clear(p,"araxxor-cocoon");}
    void cleanupPlayer(Player p){cleanupCocoon(p);sludge.remove(p);darkHits.remove(p);dodges.remove(p);}
    public void playerDied(Native950BossFight f,Player p){cleanupPlayer(p);if(duo())for(Cocoon c:cocoons.values())c.inescapable=true;}
    public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){cleanupPlayer(p);closeHud(p);if(battle.instance()==null)battle.roster().release(p);}
    public void reset(Native950BossFight f){if(players().isEmpty()){owner.publicCooldown=f.now()+10;battle.close();}}
    void eggBomb(Player target){
        anim("eggBomb");gfx("eggGfx");List<Native950BossObjects.Handle> eggs=new ArrayList<>();
        // BOSSAUTH araxxor: "Spiders drop three eggs on the ground near Araxxor" (Araxxi/Strategies, Egg bomb) - around his footprint; never two
        // eggs on one tile (av-araxxor: that made the deferred placement fail)
        Set<Long> used=new HashSet<>();for(int i=0;i<3;i++){WorldTile t=nearBoss(A.constant("eggDropRing"),used);if(t!=null&&used.add(code(t))){eggs.add(battle.placeObject(91641,22,0,t,0));tileGfx(battle.tile(t),"eggDrop");}}
        fight.defensiveReset(target,11);shoot(target,"eggProjectile",5,fx("eggStartHeight"),fx("eggFlightTicks")*30);
        // BOSSAUTH araxxor: "can hit up to five targets around the player in a 5x5 AoE" (eggs, then minions); "1% rage plus 1% rage for each egg
        // destroyed" - no rage when no egg is destroyed (Araxxi/Strategies)
        battle.after(5,"Araxxor egg bomb",b->{if(complete)return;WorldTile centre=new WorldTile(target);tileGfx(centre,"eggImpact");int cap=A.constant("eggBombTargets"),count=0,destroyed=0;for(Native950BossObjects.Handle egg:eggs)if(count<cap&&egg.live()&&distance(egg.object(),centre)<=2){count++;destroyed++;tileGfx(egg.object(),"eggDestroyed");egg.remove();}
            for(NPC n:new ArrayList<>(minions))if(count<cap&&!n.isDead()&&!n.hasFinished()&&distance(n,centre)<=2){count++;fight.damageNpc(n,3000,Hit.HitLook.REGULAR_DAMAGE);}
            if(destroyed>0)gain+=A.constant("eggRageBase")+A.constant("eggRagePerEgg")*destroyed;for(Player p:players())if(distance(p,centre)<=2)fight.hit(p,hard("Egg bomb",Math.max(0,3000-900*count)*(duo()?2:1)));
            battle.after(8,"Araxxor egg hatch",bb->{for(Native950BossObjects.Handle egg:eggs)if(egg.live()){WorldTile t=source(egg.object());WorldTile at=new WorldTile(egg.object());egg.remove();if(!complete&&battle.random().chance(.5)){tileGfx(at,"eggHatch");spawnMinion(19458+battle.random().between(0,2),t);}}});
        });
    }
    void summon(){anim(araxxi()?"araxxiRanged":"summon");int n=duo()?10:5;int total=duo()?40:20;for(int j=0;j<n&&spawned<total;j++){int index=spawned++;boolean special=duo()?Arrays.asList(9,18,19,23,29,32,39).contains(index):index==2||index==6||index==10;int id=special?(battle.random().chance(.5)?19468:19469):19458+battle.random().between(0,2);battle.after(j*A.constant("minionSpawnInterval"),"Araxxor minion",b->{if(!complete){WorldTile t=freeNear(source(npc),7,1);if(t!=null)spawnMinion(id,t);}});}}
    void spawnMinion(int id,WorldTile t){NPC n=battle.spawn(id,t,new Minion(id,minions.size()%2==1));minions.add(n);}
    /** Spawn sequence on a placed (fightless) araxyte; the facade admits it as this battle's NPC. */
    void placedAnim(NPC n,String role){int id=fx(role);if(id>=0&&n!=null&&!n.hasFinished()&&!battle.closed())Native950BossPresentation.animate(n,id,battle);}
    /** A placed actor joins the world at the end of the pass, so its arrival sequence goes out on the next tick. */
    final Set<NPC> exploding=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
    void arrival(NPC n,String role){battle.after(1,"Araxyte arrival",b->{if(!exploding.contains(n))placedAnim(n,role);});}
    /** The explosion sequence plays, then the actor is removed two ticks later (the removal was immediate before). */
    void explode(NPC n){exploding.add(n);placedAnim(n,"acidExplode");battle.after(2,"Acidic spider explosion",b->{b.remove(n);exploding.remove(n);});}
    void bomb(Player p){anim("acidSpider");WorldTile target=freeNear(source(p),5,1);if(target==null)return;WorldTile at=battle.tile(target);if(at!=null)shootTile(Native950BAraxxorVisuals.mouth(npc),at,"acidProjectile",1,fx("projectileStartHeight"),0,30);
        battle.after(1,"Acidic puddle",b->{if(complete)return;tileGfx(at,"acidOoze");b.placeObject(91671,10,0,target,4);});
        battle.after(5,"Acidic spider emerge",b->{if(complete)return;NPC n=b.place(19470,target);n.enableNative950Movement();/* BOSSAUTH araxxor: a placed NPC is stationary unless enabled - the spider must "move towards you" (Araxxi/Strategies) */arrival(n,"minionSpawn");bombs.add(new Bomb(n,p,fight.now()+12,b.random().chance(.5)?A.constant("acidicSpiderWalk"):A.constant("acidicSpiderRun"))); /* BOSSAUTH araxxor: "it can move at walk or run speed" (Araxxi/Strategies) */});}
    void acidCarrier(){int amount=Math.min(25,acidLeft);if(amount==0)return;acidLeft-=amount;WorldTile t=freeNear(source(npc),7,1);if(t!=null&&battle.tile(t)!=null&&distance(battle.tile(t),npc)<=4)t=outside(source(npc),5,7); /* av-araxxor: not inside the absorption range, or it is absorbed the tick it appears */if(t!=null){anim("carrier");NPC n=battle.place(19471,t);n.enableNative950Movement();/* BOSSAUTH araxxor: lured spiders "follow the player" (Araxxi/Strategies) */arrival(n,"minionSpawn");carriers.add(new AcidCarrier(n,amount));carriersSpawned++;message("A highly acidic spider appears nearby!");}}
    void lure(NPC n,Player p){for(AcidCarrier a:carriers)if(a.npc==n)a.target=p;}
    void darkness(int ticks){darkUntil=fight.now()+ticks;nextLight=0;darkHits.clear();message((phase==4?"Araxxi":"Araxxor")+" plunges the area into temporary darkness!");}
    void chooseLight(){if(light!=null)light.remove();WorldTile centre=phase==2&&path==3?new WorldTile(4520+battle.random().between(0,18),6248,1):source(players().isEmpty()?npc:players().get(0));WorldTile t=freeNear(centre,2,1);if(t==null)t=centre;light=battle.placeObject(91665,10,0,t,0);lightTile=battle.tile(new WorldTile(t.getX()+1,t.getY()+1,1));nextLight=fight.now()+(duo()?17:33);}
    boolean isWeb(WorldObject o,int index){return webs[index]!=null&&webs[index].live()&&same(o,webs[index].object());}
    boolean isCorpse(WorldObject o){return corpse!=null&&corpse.live()&&same(o,corpse.object());}
    static boolean same(WorldTile a,WorldTile b){return a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
    void burn(Player p,int chosen){if(path!=0){p.sendMessage("You have already chosen a path.");return;}if(!open(chosen))return;path=chosen;burnEnds=fight==null?Native950BossClock.now()+100:fight.now()+100;webs[chosen-1].remove();blockers[chosen-1].replace(new int[]{91505,91506,91507}[chosen-1]);burnBar=true;} // BOSSAUTH araxxor: no burn text exists (Transcript:Araxxor); the 1515 burn bar shows it
    void moved(Player p){if(complete||fight==null||transition)return;WorldTile t=source(p);if(t==null)return;
        Native950AchievementAraxxor.light(this);
        if(phase==1&&path>0&&fight.now()>=burnEnds&&(path==1&&t.getY()>=6274||path==2&&t.getX()>=4515||path==3&&t.getY()<=6250))enterPhase2();
        if(phase==2&&path==1&&t.getX()>=4552)enterPhase3(p);
    }
    void enterPhase2(){if(phase!=1)return;phase1Left=fight.lifePoints();phase=2;battle.setPhase(2);phase1Left=phase1Left<1000?0:(int)Math.round(phase1Left/1000D)*1000;autos=0;lastSpecial=-1;nextSpecial=1;fight.setHome(tile(path==1?4525:path==2?4530:4535,path==1?6275:path==2?6263:6247));
        if(path!=3)fight.heal(100000);else{fight.setUntargetable(true);darkUntil=Long.MAX_VALUE;nextCharge=fight.now()+100;chooseLight();anim("retreat");gfx("retreatGfx");}
        if(path==2)acidPool=battle.placeObject(91520,10,0,new WorldTile(4536,6260,1),0);
        if(path==3)wall=battle.placeObject(91513,10,0,new WorldTile(4550,6246,1),0);
        message(path==3?"The spiders above are watching Araxxor as he retreats upwards, blocking out the light!":"The spiders above are watching Araxxor...");
    }
    void enterPhase3(Player p){if(phase!=2||path==2&&!rampBroken||path==3&&wallDamage<100)return;int second=path==3?0:fight.lifePoints()<1000?0:(int)Math.round(fight.lifePoints()/1000D)*1000;healingPool=(int)(.8*(phase1Left+second));
        if(path==1&&spawned<(duo()?40:20)){int left=(duo()?40:20)-spawned;gain+=left<=5?15:left<=10?20:left<=15?25:30;}
        Native950AchievementAraxxor.phaseThree(this);
        // BOSSAUTH araxxor: "any leftover acid from the pool that was not drained onto the barrier will be sent into the respective amount of
        // spiders" (Highly acidic spider) - the acid still on Araxxor joins the pool (the achievement snapshot above is the pool alone)
        phase=3;battle.setPhase(3);acidLeft+=acidHeld;acidRage=0;acidHeld=0;fumesAt=0;fumeHits.clear();fight.transform(startForm,false);fight.setDefences(defences());fight.setUntargetable(false);darkUntil=0;if(light!=null)light.remove();
        fight.setHome(tile(4563,6262));fight.teleport(tile(4563,6262));fight.setNextAttack(6);autos=0;nextSpecial=5;holdUntil=fight.now()+5;anim("dropIn");gfx("dropInGfx");if(path==2&&p!=null)playerAnim(p,"rampJump");
        if(path!=1)for(Player q:players())fight.relocate(q,tile(4562,6261),Native950BossFight.Relocate.TELEPORT);
        message("As Araxxor flees to the next area, the spiders above keep him alive!");
    }
    void finalPhase(){if(transition)return;transition=true;webUntil=0;holdUntil=fight.now()+12+DEVOUR_TICKS;fight.setUntargetable(true);message("Araxxor heads over to the final platform...");
        for(Player p:players()){cleanupPlayer(p);fight.relocate(p,tile(4591,6256),Native950BossFight.Relocate.TELEPORT);}
        fight.setHome(tile(4589,6263));fight.teleport(tile(4589,6263));
        battle.after(8,"Araxxi descends",b->{if(!complete){fight.faceTile(tile(4590,6254));anim("devour");gfx("devourGfx");}});
        battle.after(8+DEVOUR_TICKS,"Araxxi arrival",b->{phase=4;b.setPhase(4);acidRage=0;for(AcidCarrier carrier:carriers)acidLeft+=carrier.amount;fight.transform(19464,false);Native950StormShards.phase(npc,npc,true);fight.setDefences(defences());fight.setBlocksTiles(true);if(fx("hudAraxxi")>=0)Native950BossHud.track(battle,npc,fx("hudAraxxi"));for(Player p:players())if(fight.distance(p)==0){fight.stun(p,10);fight.bind(p,10);p.sendMessage("You've been prevented from moving.");}/* BOSSAUTH araxxor: Transcript:Araxxi */for(NPC n:new ArrayList<>(minions))if(n.getId()!=19469)battle.remove(n);minions.removeIf(n->n.getId()!=19469);for(NPC n:minions)if(!n.isDead()&&!n.hasFinished()){Native950BossFight f=battle.fight(n);if(f!=null){WorldTile t=freeNear(new WorldTile(4589,6263,1),7,1);if(t!=null)f.teleport(battle.tile(t));}}});
        battle.after(12+DEVOUR_TICKS,"Araxxi ready",b->{transition=false;fight.setUntargetable(false);fight.setNextAttack(4);autos=0;nextSpecial=5;});
    }
    public void died(Native950BossFight f,Player credited){complete=true;if(credited==null)battle.creditKill(npc,null);eligibleLoot.addAll(battle.participants().keySet());for(Player p:eligibleLoot){Native950BAraxxorRewards.onKill(this,p);if(!battle.practice()){Native950BossEnrage.completed(p,Native950BAraxxor.KEY,Math.min(300,baseRage));if(baseRage>=300)Native950LeaguesGlobal.araxxiEnrage(p);}}for(Player p:players())cleanupPlayer(p);syncHud();Native950BossHud.untrack(battle,npc);corpse=battle.placeObject(91673,10,0,new WorldTile(4589,6263,1),0);battle.after(8,"Araxyte cleanup",b->{for(NPC n:new ArrayList<>(minions))b.remove(n);for(Bomb n:bombs)b.remove(n.npc);for(AcidCarrier n:carriers)b.remove(n.npc);});}
    void search(Player p){if(!complete||!eligibleLoot.contains(p)){p.sendMessage("You have no rewards to claim from this corpse.");return;}if(!looted.contains(p)&&!battle.practice()){lootPlayer=p;try{Native950BossLoot.drop(battle,null,p);looted.add(p);Native950BossEnrage.add(p,Native950BAraxxor.KEY,A.constant("killEnrage"));}finally{lootPlayer=null;}} // BOSSAUTH araxxor: "With each kill the enrage goes up by 20% (after Araxxi's corpse is looted)" (Araxxi/Strategies)
        p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Araxxi's remains","Take rewards","Bank rewards","Gamble rewards for a pet","Discard rewards","Leave");}public void run(int i,int c){end();if(c==OPTION_1)Native950BossRewardContainers.claimAvailable(p,Native950BAraxxor.KEY,Native950BossLoot.Destination.BACKPACK);else if(c==OPTION_2)Native950BossRewardContainers.claimAvailable(p,Native950BAraxxor.KEY,Native950BossLoot.Destination.BANK);else if(c==OPTION_3)Native950BAraxxorRewards.gamble(Native950BAraxxorEncounter.this,p);else if(c==OPTION_4)Native950BossRewardContainers.discard(p,Native950BAraxxor.KEY);else if(c==OPTION_5)owner.leave(p);}public void finish(){}});
    }
    void allocateLoot(Native950BossLoot.Kit kit){if(lootPlayer==null)return;java.util.List<com.rs.game.item.Item> rewards=Native950BAraxxorRewards.roll(this,lootPlayer,kit);kit.award(lootPlayer,rewards,Native950BossLoot.Destination.CONTAINER);for(com.rs.game.item.Item reward:rewards)if(reward.getId()==33870)Native950LeaguesGlobal.pheromone(lootPlayer);}
    public void tick(Native950BossBattle b){
        long now=Native950BossClock.now();syncHud();if(fight==null){if(now>=spawnAt)spawnBoss();return;}if(complete)return;
        if(path>0&&blockers[path-1]!=null&&blockers[path-1].live()&&now>=burnEnds){blockers[path-1].remove();burnBar=false;message("The web burns down, allowing access!");}
        for(Player p:new ArrayList<>(cocoons.keySet())){Cocoon c=cocoons.get(p);if(p.isDead()||p.hasFinished()){cleanupCocoon(p);continue;}fight.hit(p,hard("Cocoon",(200+2*rage())*(now-c.start>20?2:1)));if(now-c.start>=9)fight.defensiveReset(p,5);reinforce(p,now-c.start);}
        tickAcid();tickDarkness();tickAdds();tickSludge();tickFumes(now);
        if(phase==3&&path==1&&!duo()&&!gavin&&fight.lifePoints()<=30000&&!mirrorAlive()){boolean needs=false;for(Player p:players())if((Native950BAraxxorRewards.bits(p)&63)!=0&&(Native950BAraxxorRewards.bits(p)&8)==0)needs=true;if(needs){WorldTile t=freeNear(source(npc),6,1);if(t!=null)spawnMinion(19468,t);}}
        if(phase==3&&healingPool>0&&now%7==0&&fight.lifePoints()<70000){int heal=Math.min(Math.min(30000,healingPool),100000-fight.lifePoints());fight.heal(heal);healingPool-=heal;roofHealed+=heal;ceilingHeal();if(healingPool==0)message("The spiders above run out of energy to heal Araxxor.");} // BOSSAUTH araxxor: Transcript:Araxxor
        if(players().isEmpty()&&battle.startTick()>=0){owner.publicCooldown=now+10;battle.close();}
    }
    void tickAcid(){if(phase!=2||path!=2||rampBroken)return;WorldTile t=source(npc);if(t==null)return;
        if(t.getX()>=4525&&t.getX()<=4537&&t.getY()>=6259&&t.getY()<=6269&&acidLeft>0){acidLeft--;acidHeld++;acidRage=(int)(acidHeld/2.5);if(npc.getId()==startForm)fight.transform(startForm==19457?19465:startForm==19462?19466:19467,true);}
        else if(acidHeld>0){acidHeld--;if(t.getX()>=4543){rampAcid++;if(rampAcid==1){message("The acid on Araxxor drips and starts to degrade the platform below.");if(acidPool!=null&&acidPool.live())acidPool.replace(91521);}if(rampAcid==25*(duo()?2:1)&&acidPool!=null&&acidPool.live())acidPool.replace(91522);if(rampAcid>=50*(duo()?2:1)){rampBroken=true;holdUntil=fight.now()+10000;if(acidPool!=null)acidPool.replace(91526);ramp=battle.placeObject(91670,10,0,new WorldTile(4555,6263,1),0);message("As the platform degrades away, Araxxor flees to the next area, calling on the spiders above to keep him alive!");}}else acidLeft++;acidRage=(int)(acidHeld/2.5);}
    }
    void tickDarkness(){long now=fight.now();if(now<darkUntil){if(lightTile==null||now>=nextLight)chooseLight();Native950AchievementAraxxor.light(this);if(now%2==0)for(Player p:players())if(distance(p,lightTile)>1){int hits=darkHits.getOrDefault(p,0)+1;darkHits.put(p,hits);fight.hit(p,hard("Darkness",(int)Math.min(1000,50*hits*multiplier())));}else darkHits.remove(p);}else if(light!=null&&light.live()){light.remove();lightTile=null;}
        if(phase!=2||path!=3)return;if(now>=nextCharge&&chargeEnds==0){chargeDirection=battle.random().between(0,3);dodges.clear();chargeEnds=now+25;chargeShownAt=chargeEnds-6;message("Araxxor prepares to come down from the ceiling and charge!");nextCharge=now+100;
            if(fx("chargeDialogueFallback")>0)for(Player p:players())p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Araxxor signals "+DIRECTIONS[chargeDirection],"Dodge right","Dodge left","Dodge down","Dodge up");}public void run(int i,int c){int answer=c==OPTION_1?0:c==OPTION_2?1:c==OPTION_3?2:c==OPTION_4?3:-1;if(answer>=0&&chargeEnds>fight.now())dodges.put(p,answer);end();}public void finish(){}});
        }if(chargeEnds>0&&now==chargeShownAt){Player first=players().isEmpty()?null:players().get(0);if(first!=null)fight.face(first);anim(CHARGE[chargeDirection]);for(Player p:players())Native950BAraxxorHud.dodge(p,true);}
        if(chargeEnds>0&&now>=chargeEnds){int damage=100;for(Player p:players()){Integer dodge=dodges.get(p);p.getDialogueManager().finishDialogue();Native950BAraxxorHud.dodge(p,false);if(dodge!=null)playerAnim(p,DODGES[dodge]);int wall=dodge==null?0:dodge==chargeDirection?100:50;damage=Math.min(damage,wall);fight.hit(p,hard("Wall charge",dodge==null?5000:dodge==chargeDirection?0:2500));}wallDamage+=damage;chargeEnds=0;chargeShownAt=-1;if(wallDamage>=100){if(wall!=null)wall.remove();message("Araxxor smashes the wall down and flees to the next area!");for(Player p:players()){enterPhase3(p);break;}}else{message(damage>0?"Dodging the attack causes Araxxor to smash into the wall, damaging it considerably!":"Araxxor doesn't damage the wall after hitting you so much.");if(damage>0&&wall!=null)wall.replace(91515);afterCharge(damage>0);}} // BOSSAUTH araxxor: Transcript:Araxxor "Hitting the wall"
    }
    // ---- av-araxxor: the charge (0 right, 1 left, 2 down, 3 up = the 1515 buttons Dodge-Right/-Left/-Down/-Up)
    static final String[] DIRECTIONS={"RIGHT","LEFT","DOWN","UP"},CHARGE={"chargeRight","chargeLeft","chargeDown","chargeUp"},DODGES={"dodgeRight","dodgeLeft","dodgeDown","dodgeUp"};
    /** A dodge from the 1515 arrows (click or arrow key) while a charge is coming. */
    boolean dodge(Player p,int direction){if(fight==null||phase!=2||path!=3||chargeEnds<=fight.now()||direction<0||direction>3||!players().contains(p))return false;dodges.put(p,direction);p.getDialogueManager().finishDialogue();return true;}
    /** Wall smash when someone dodged, then back up to the ceiling (the wall survived). */
    void afterCharge(boolean smash){final int gen=++chargeGeneration;if(smash)battle.after(2,"Araxxor wall smash",b->{if(gen==chargeGeneration&&phase==2&&!complete)anim("wallSmash");});
        battle.after(smash?5:2,"Araxxor returns to the ceiling",b->{if(gen==chargeGeneration&&phase==2&&!complete){anim("retreat");gfx("retreatGfx");}});}
    /** Cocoon upkeep: the reinforcing web flies in every other tick (impact on the tile so the cocoon spot stays), the cocoon spot is renewed when its 270 cycles run out. */
    void reinforce(Player p,long held){if(held>0&&held%2==1&&shoot(p,"reinforceProjectile",1,fx("projectileStartHeight"),30)>0){WorldTile at=new WorldTile(p);battle.after(1,"Araxxor cocoon reinforcement",b->{if(cocoons.containsKey(p))tileGfx(at,"reinforceImpact");});}
        if(held>0&&held%9==0)gfxOn(p,"cocoonPlayerGfx");}
    /** The spiders on the roof heal Araxxor: projectile 5003 falls on him, spot 5004 when it lands. */
    void ceilingHeal(){if(npc==null||fight==null)return;WorldTile to=Native950BAraxxorVisuals.mouth(npc),from=above(to,2,2);if(from!=null&&shootTile(from,to,"healProjectile",1,fx("ceilingStartHeight"),fx("projectileStartHeight"),30)>0)battle.after(1,"Araxxor ceiling heal lands",b->{if(!complete)gfx("healGfx");});}
    // ---- av-araxxor: the 1515 overlay for every player in the arena (Native950BAraxxorHud)
    final Set<Player> hud=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    void closeHud(Player p){if(hud.remove(p))Native950BAraxxorHud.close(p);}
    void syncHud(){List<Player> ps=complete||battle.closed()?Collections.<Player>emptyList():players();
        for(Player p:new ArrayList<>(hud))if(!ps.contains(p))closeHud(p);
        long now=Native950BossClock.now();int total=duo()?40:20,left=Math.max(0,total-spawned);
        if(fight!=null&&!complete){Native950BossHud.enrage(battle,rage());Native950BossHud.phase(battle,phase-1); // retail bar 1181: "Enrage: n%", "Phase: n"
            if(phase<4)Native950BossHud.counters(battle,path==0?0:(int)Math.max(0,Math.min(100,100-(burnEnds-now))),100); // "Burn: n%" = the web burnt (100 ticks = the wiki's one minute)
            else{int pool=duo()?200:100;Native950BossHud.counters(battle,araxxiAcid>0?Math.min(pool,araxxiAcid):0,araxxiAcid>0?pool:0);}} // Araxxi: "Acidity level: n%" while varp 10948 > 0
        for(Player p:ps){Native950BAraxxorHud.open(p);if(!Native950BAraxxorHud.isOpen(p))continue;hud.add(p);
            Native950BAraxxorHud.darkness(p,fight!=null&&now<darkUntil&&!transition);
            if(burnBar)Native950BAraxxorHud.bar(p,60,true);
            else if(phase==2&&path==2&&!rampBroken&&(acidHeld>0||rampAcid>0)){Native950BAraxxorHud.varc(p,Native950BAraxxorHud.ACID_VARC,Math.min(100,acidHeld*100/(duo()?200:100)));Native950BAraxxorHud.bar(p,Native950BAraxxorHud.BAR_ACID,true);}
            else if(phase==2&&path==3){Native950BAraxxorHud.varc(p,Native950BAraxxorHud.WALL_VARC,Math.max(0,100-wallDamage));Native950BAraxxorHud.bar(p,Native950BAraxxorHud.BAR_WALL,true);}
            else Native950BAraxxorHud.bar(p,0,false);
            boolean spiders=phase>=2&&open(1)&&left>0,pool=phase>=2&&open(2)&&acidLeft>0,roof=phase==3&&healingPool>0;
            if(spiders)Native950BAraxxorHud.varc(p,Native950BAraxxorHud.SPIDERS_VARC,left);if(pool)Native950BAraxxorHud.varc(p,Native950BAraxxorHud.POOL_VARC,acidLeft);if(roof)Native950BAraxxorHud.varc(p,Native950BAraxxorHud.ROOF_VARC,healingPool);
            Native950BAraxxorHud.icon(p,Native950BAraxxorHud.SPIDERS_ICON,spiders);Native950BAraxxorHud.icon(p,Native950BAraxxorHud.POOL_ICON,pool);Native950BAraxxorHud.icon(p,Native950BAraxxorHud.ROOF_ICON,roof);}
    }
    /** av-araxxor: {@code ;;nxt boss araxxorfx <role>} plays one fx.properties role (visual only, no damage). */
    String preview(Player p,String role){
        int id=fx(role);String kind=Native950BAraxxorVisuals.kind(role);
        if(id<0||kind==null||"NUMBER".equals(kind))return "Unknown or unbound role \""+role+"\". Try ;;nxt boss araxxorfx list";
        String where="on Araxxor";
        if(Native950BAraxxorVisuals.BOSS_SEQ.contains(role))fight.animate(id);
        else if(Native950BAraxxorVisuals.SELF_GFX.contains(role))fight.graphic(id);
        else if(Native950BAraxxorVisuals.PLAYER_GFX.contains(role)){fight.graphic(p,id);where="on you";}
        else if(Native950BAraxxorVisuals.PLAYER_SEQ.contains(role)){Native950BossPresentation.animate(p,id,battle);where="on you";}
        else if(Native950BAraxxorVisuals.TILE_GFX.contains(role)){Native950BossPresentation.tileGraphic(new WorldTile(p),id);where="on your tile";}
        else if(Native950BAraxxorVisuals.PROJECTILES.contains(role)){shoot(p,role,2,fx("projectileStartHeight"),60);where="at you (lands in 2 ticks)";}
        else{NPC m=null;for(NPC n:minions)if(!n.isDead()&&!n.hasFinished()){m=n;break;}if(m==null)return "No live araxyte minion to play "+role+" on.";
            if("SEQ".equals(kind))Native950BossPresentation.animate(m,id,battle);else Native950BossPresentation.graphic(m,id,battle);where="on a minion";}
        return "Played "+role+" = "+id+" "+where+".";
    }
    /** The acidic spider's 32,000 hard typeless blast: Immortality and Barricade work, Resonance does not (Acidic spider). */
    Native950BossAttack acidicBlast(){return Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Acidic spider").hardness(Native950BossAttack.Hardness.HARD).range(32000,32000).interactions(Native950PlayerDefensives.Interaction.BARRICADE,Native950PlayerDefensives.Interaction.RESONANCE_NONE).build();}
    // BOSSAUTH araxxor: "once the bar has filled yellow the spider will detonate, dealing 32,000 hard typeless damage to the player if they are
    // in range" (Araxxi/Strategies; boss guide struct 30567 "exploding for massive damage after a short amount of time or if it touches you")
    void tickAdds(){for(Bomb bomb:new ArrayList<>(bombs)){if(fight.now()>=bomb.expires||bomb.target.isDead()){if(bomb.target.isDead())battle.remove(bomb.npc);else{for(Player q:players())if(distance(bomb.npc,q)<=A.constant("acidicSpiderBlastRadius"))fight.hit(q,acidicBlast());explode(bomb.npc);}bombs.remove(bomb);continue;}if(fx("fuseBar")>=0)Native950BossPresentation.bar(bomb.npc,fx("fuseBar"),(int)Math.max(0,Math.min(255,(12-(bomb.expires-fight.now()))*255/12)));movePlaced(bomb.npc,bomb.target,bomb.speed);if(distance(bomb.npc,bomb.target)<=1){fight.hit(bomb.target,acidicBlast());explode(bomb.npc);bombs.remove(bomb);}}
        for(AcidCarrier a:new ArrayList<>(carriers)){if(phase>=4){battle.remove(a.npc);carriers.remove(a);continue;}if(a.target!=null)movePlaced(a.npc,a.target);if(footDistance(a.npc)<=A.constant("carrierAbsorbRange")){fight.heal(5000); /* BOSSAUTH araxxor: "leading them under Araxxor" (Araxxi/Strategies) */acidRage+=(int)(a.amount/2.5);explode(a.npc);carriers.remove(a);message("Araxxor absorbs the highly acidic spider!");}}
    }
    void movePlaced(NPC n,WorldTile toward){movePlaced(n,toward,1);}
    void movePlaced(NPC n,WorldTile toward,int speed){WorldTile from=new WorldTile(n);for(int step=0;step<speed;step++){int dx=Integer.compare(toward.getX(),from.getX()),dy=Integer.compare(toward.getY(),from.getY());WorldTile t=new WorldTile(from.getX()+dx,from.getY()+dy,from.getPlane());if(!battle.arena().contains(t)||!Native950BossAreas.floorFree(t,1))break;from=t;}if(!same(n,from))n.setNextWorldTile(from);}
    void tickSludge(){for(Map.Entry<Player,Sludge> entry:new ArrayList<>(sludge.entrySet())){
        Player p=entry.getKey();Sludge s=entry.getValue();if(p.isDead()){sludge.remove(p);continue;}if(fight.now()<s.next)continue;
        if(s.hitting&&!same(s.tile,p)){s.hitting=false;s.damage=0;s.bounces=0;s.next=fight.now()+2;continue;}
        if(!s.hitting&&s.bounces<5){WorldTile source=freeNear(source(p),3,1);WorldTile to=source==null?new WorldTile(p):battle.tile(source);{int id=fx("sludgeProjectile");if(id>=0)Native950BossPresentation.projectile(s.tile,to,id,new Native950BossPresentation.Geometry(20,0,0,60));}s.tile=to;s.bounces++;s.next=fight.now()+2;continue;}
        if(!s.hitting){int id=fx("sludgeProjectile");if(id>=0)Native950BossPresentation.projectile(s.tile,p,id,new Native950BossPresentation.Geometry(20,0,0,60));s.hitting=true;s.tile=new WorldTile(p);gfxOn(p,"sludgeWarn");}
        s.damage=Math.min(32000,s.damage+1000);fight.hit(p,hard("Putrid acid wave",s.damage));gfxOn(p,"sludgeHit");s.next=fight.now()+1;
    }}
    // ---- BOSSAUTH araxxor helpers
    /** Chebyshev distance from a tile to the boss's 5x5 footprint (0 = under it), like the fight's player distance. */
    int footDistance(WorldTile t){if(npc==null||t==null||t.getPlane()!=npc.getPlane())return Integer.MAX_VALUE;int size=Math.max(1,npc.getSize());
        int dx=t.getX()<npc.getX()?npc.getX()-t.getX():Math.max(0,t.getX()-(npc.getX()+size-1)),dy=t.getY()<npc.getY()?npc.getY()-t.getY():Math.max(0,t.getY()-(npc.getY()+size-1));return Math.max(dx,dy);}
    /** A random free arena tile (source coordinates) 1..ring squares outside the boss footprint that is not in {@code used}; null when none. */
    WorldTile nearBoss(int ring,Set<Long> used){
        WorldTile s=npc==null?null:source(npc);if(s==null)return null;int size=Math.max(1,npc.getSize());List<WorldTile> free=new ArrayList<>();
        for(int dx=-ring;dx<size+ring;dx++)for(int dy=-ring;dy<size+ring;dy++){WorldTile t=new WorldTile(s.getX()+dx,s.getY()+dy,s.getPlane());if(used.contains(code(t)))continue;WorldTile actual=battle.tile(t);if(actual==null)continue;int d=footDistance(actual);if(d>=1&&d<=ring&&battle.arena().contains(actual)&&Native950BossAreas.floorFree(actual,1))free.add(t);}
        return free.isEmpty()?null:free.get(battle.random().between(0,free.size()-1));
    }
    /** BOSSAUTH araxxor: "Cowardice" (950 boss guide, Beasts 24975 p4831 -> struct 33557): "If Araxxor cannot attack his target for too long, the
     *  spiders above will hurt them for him, draining their run energy." Not used on the darkness-path ceiling (he attacks from above there).
     *  The wiki publishes no timing or amounts: attacks.tsv APX-araxxor-cowardice. */
    void coward(Player p){
        if(p==null||phase==2&&path==3||++cowardTicks<A.constant("cowardiceTicks"))return;
        cowardTicks=0;fight.hit(p,hard("Cowardice",(int)(A.constant("cowardiceLp")*multiplier())));fight.drainRunEnergy(p,A.constant("cowardiceRunEnergy"));
    }
    /** BOSSAUTH araxxor: noxious fumes after the ramp collapsed until the players jump down (Broken ramp; Araxxi/Strategies "The damage increases
     *  by 250 each time it hits you"; Transcript:Araxxor "The acid in the area becomes noxious and you start to gag - move on quickly!"). */
    void tickFumes(long now){
        if(phase!=2||path!=2||!rampBroken||fight==null)return;
        if(fumesAt==0){fumesAt=now+A.constant("fumesDelayTicks");return;}
        if(now<fumesAt||(now-fumesAt)%A.constant("fumesIntervalTicks")!=0)return;
        for(Player p:players()){int hits=fumeHits.merge(p,1,Integer::sum);if(hits==1)p.sendMessage("The acid in the area becomes noxious and you start to gag - move on quickly!");fight.hit(p,hard("Noxious fumes",A.constant("fumesStepLp")*hits));}
    }
    WorldTile freeNear(WorldTile centre,int radius,int size){for(int attempt=0;attempt<60;attempt++){WorldTile t=new WorldTile(centre.getX()+battle.random().between(-radius,radius),centre.getY()+battle.random().between(-radius,radius),1);WorldTile actual=battle.tile(t);if(actual!=null&&battle.arena().contains(actual)&&Native950BossAreas.floorFree(actual,size)&&!(phase==4&&npc!=null&&distance(actual,npc)<5))return t;}for(int r=0;r<=radius;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;WorldTile t=new WorldTile(centre.getX()+dx,centre.getY()+dy,1);WorldTile actual=battle.tile(t);if(actual!=null&&battle.arena().contains(actual)&&Native950BossAreas.floorFree(actual,size)&&!(phase==4&&npc!=null&&distance(actual,npc)<5))return t;}return null;}
    /** The first free arena tile (source coordinates) on the rings min..max around {@code centre}, scanning outwards. */
    WorldTile outside(WorldTile centre,int min,int max){for(int r=min;r<=max;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;WorldTile t=new WorldTile(centre.getX()+dx,centre.getY()+dy,1);WorldTile actual=battle.tile(t);if(actual!=null&&battle.arena().contains(actual)&&Native950BossAreas.floorFree(actual,1)&&npc!=null&&distance(actual,npc)>4)return t;}return null;}
    /** The first free arena tile (source coordinates) within {@code radius} of {@code centre} that is not already used, scanning outwards. */
    WorldTile unused(WorldTile centre,int radius,Set<Long> used){for(int r=0;r<=radius;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;WorldTile t=new WorldTile(centre.getX()+dx,centre.getY()+dy,1);WorldTile actual=battle.tile(t);if(!used.contains(code(t))&&actual!=null&&battle.arena().contains(actual)&&Native950BossAreas.floorFree(actual,1))return t;}return null;}
    static long code(WorldTile t){return ((long)t.getPlane()<<32)|((long)t.getX()<<16)|t.getY();}
    static int distance(WorldTile a,WorldTile b){return Math.max(Math.abs(a.getX()-b.getX()),Math.abs(a.getY()-b.getY()));}
    public void closed(Native950BossBattle b){for(Player p:new ArrayList<>(cocoons.keySet()))cleanupPlayer(p);for(Player p:new ArrayList<>(hud))Native950BAraxxorHud.close(p);hud.clear();}
    final class Minion implements Native950BossEncounter {
        final int id;final boolean alt;long healAt;Minion(int id,boolean alt){this.id=id;this.alt=alt;}
        public void attached(Native950BossFight f){f.setRespawn(Native950BossFight.Respawn.NEVER);int seq=fx(alt?"minionSpawnAlt":"minionSpawn"),spot=fx(alt?"minionSpawnAltGfx":"minionSpawnGfx");if(seq>=0)f.animate(seq);if(spot>=0)f.graphic(spot);if(id!=19468&&id!=19469&&!players().isEmpty())f.aggress(players().get(0));healAt=f.now()+8;}
        public boolean wantsIdleTicks(Native950BossFight f){return true;}
        public boolean move(Native950BossFight f){return id==19468||id==19469||id!=19458&&f.target()!=null&&f.lineOfSight(f.target(),7);}
        public boolean tick(Native950BossFight f){if(id==19469&&f.now()>=healAt){fight.heal(5000);healAt=f.now()+8;pulse(f);}Player p=f.target();if(p==null||f.now()<f.nextAttackTick()||!f.lineOfSight(p,id==19458?1:7))return false;f.animate(id==19458?f.profile().attackAnim:fx("casterAttack"));launch(f,p);f.hitLater(p,Native950BossAttack.of(id==19458?Native950BossAttack.Type.MELEE:id==19460?Native950BossAttack.Type.RANGED:Native950BossAttack.Type.MAGIC).name("Araxyte minion").range(0,768).build(),id==19458?0:1);f.setNextAttack(id==19469?8:6);return false;}
        /** av-araxxor: imbued launch 4988 + projectile 4989, spitting projectile 4990; both land on the 1-tick hit. */
        void launch(Native950BossFight f,Player p){if(id!=19459&&id!=19460)return;if(id==19459){int spot=fx("imbuedLaunch");if(spot>=0)f.graphic(spot);}int proj=fx(id==19459?"imbuedProjectile":"spittingProjectile");
            if(proj>=0)f.projectile(p,proj,Native950BAraxxorVisuals.landing(Native950BAraxxorVisuals.mouth(f.npc()),new WorldTile(p),1,fx("projectileEndHeight"),fx("projectileEndHeight"),30));}
        /** av-araxxor: the pulsing spider's heal - cast 24071, heal projectile 5003 to Araxxor, heal spot 5004 on landing. */
        void pulse(Native950BossFight f){if(npc==null||npc.hasFinished())return;int seq=fx("casterAttack"),proj=fx("healProjectile");if(seq>=0)f.animate(seq);
            if(proj>=0&&shootTile(Native950BAraxxorVisuals.mouth(f.npc()),Native950BAraxxorVisuals.mouth(npc),"healProjectile",1,fx("projectileEndHeight"),fx("projectileStartHeight"),30)>0)battle.after(1,"Pulsing spider heal lands",b->{if(!complete)gfx("healGfx");});}
        public void incoming(Native950BossFight f,Native950BossFight.Incoming h){if(id==19468&&h.lifePoints()>0&&h.npcSource()==null){if((phase==2||phase==3)&&Math.min(30000,h.lifePoints()*.5)>=fight.lifePoints())gavin=true; /* BOSSAUTH araxxor: Gavin - "In either phase 2 or phase 3" (Araxyte pet) */f.damageNpc(npc,Math.min(30000,h.lifePoints()*.5),Hit.HitLook.REGULAR_DAMAGE);if(h.source()!=null)fight.hit(h.source(),hard("Mirrorback reflection",(int)Math.min(1000000D,h.lifePoints()*(1+rage()/300D))));}}
    }
    static final class Cocoon {int clicks;final long start;boolean inescapable;Cocoon(int clicks,long start){this.clicks=clicks;this.start=start;}}
    static final class Bomb {final NPC npc;final Player target;final long expires;final int speed;Bomb(NPC n,Player p,long end,int speed){npc=n;target=p;expires=end;this.speed=speed;}}
    static final class AcidCarrier {final NPC npc;final int amount;Player target;AcidCarrier(NPC n,int amount){npc=n;this.amount=amount;}}
    static final class Sludge {long next;WorldTile tile;int damage,bounces;boolean hitting;Sludge(long next,WorldTile tile){this.next=next;this.tile=tile;}}
}

