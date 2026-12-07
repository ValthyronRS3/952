package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.Channel;
import java.util.*;

/** Actual normal-mode actors and impacts. Unspecified geometry/cadence is listed in mechanics.properties. */
final class Native950BArchGlacorEncounter implements Native950BossEncounter,Native950BossBattle.Script {
    final Native950BArchGlacor module;final Native950BossBattle battle;final int mask,mechanics;final boolean hard;final int enrage;final Player player;
    NPC boss,core;Native950BossFight fight;boolean complete,started;
    int mechanic=-1,epoch,hoary,autos,used;long until,nextSpecial,nextPulse;
    // BOSSAUTH fronts: per-player Freezing Blood stacks (wiki "Freezing Blood": +1 per successful glacyte attack, at most one per
    // 0.6 s; at 10 all are removed and the player is stunned and bound for 3 seconds) and line rate limits (APPROXIMATED)
    final Map<Player,int[]> freezing=new IdentityHashMap<>();final Map<Player,Long> shieldTold=new IdentityHashMap<>();boolean beamTold,creepTold,shieldLine;long hoaryEnds=-1;
    final List<Integer> bag=new ArrayList<>();
    final Set<NPC> minions=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
    final Set<NPC> arms=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
    final Set<NPC> cores=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
    final List<Pillar> pillars=new ArrayList<>();
    final Map<Player,Channel> entrants=new IdentityHashMap<>();
    final Set<Player> invalid=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    Native950BArchGlacorEncounter(Native950BArchGlacor m,Native950BossBattle b,int mask){module=m;battle=b;this.mask=mask&31;mechanics=Integer.bitCount(this.mask);hard=b.hardMode();Player owner=null;if(b.session()!=null)for(Player p:b.session().members())if(p.getUsername().trim().toLowerCase().replace(' ','_').equals(b.session().owner()))owner=p;player=owner;enrage=hard&&owner!=null?Native950BArchGlacorHardRewards.enrage(owner):0;}
    static int hardLp(int enrage){return 370000+3700*(enrage/5);}
    static int hardArmLp(int enrage){return 32500+325*(int)Math.floor(Math.max(0,enrage-2500)/3.33D);}
    static int hardMinionLp(int enrage){return 13500+135*(int)Math.floor(Math.max(0,enrage-2500)/2.5D);}
    static int normalLp(int mechanics){if(mechanics<0||mechanics>5)throw new IllegalArgumentException("mechanics");return 5000*mechanics*mechanics+35000*mechanics+65000;}
    static int armLp(int mechanics){return 5000+2500*mechanics;}
    // Two published endpoints (1250 at one mechanic,2500 at five); intermediate scaling is an explicit approximation.
    static int minionLp(int mechanics){return 1250+(int)Math.floor(1250D*Math.max(0,mechanics-1)/4D);}
    long now(){return Native950BossClock.now();}
    WorldTile real(int x,int y){return battle.tile(new WorldTile(x,y,1));}
    WorldTile source(WorldTile t){return Native950BossAreas.sourceOf(battle.instance(),t);}
    List<Player> players(){List<Player> result=new ArrayList<>();for(Player p:battle.roster().members())if(present(p))result.add(p);return result;}
    boolean present(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950BossInstances.of(p)==battle.session()&&battle.arena().contains(p);}
    void spawn(){boss=battle.spawn(28241,new WorldTile(1758,1057,1),Native950BossProfiles.derive(module.KEY,28241,new Native950BossProfiles.Scale().lifePoints(hard?hardLp(enrage):normalLp(mechanics))),this);}
    public boolean allowsBlockedHome(){return true;}
    public void attached(Native950BossFight f){fight=f;boss=f.npc();f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(module.KEY,28241));f.setNextAttack(7);Native950BossHud.track(battle,boss,45585);
        // BOSSAUTH fronts: CS2 17553 case struct 45585 switches varp 10950: 0 -> "Normal", 1 -> "Enrage: " + varbit 50177 + "%"
        // (the old constant 1 printed "Enrage: 0%" over every normal-mode fight)
        Native950BossHud.mode(battle,hard?1:0);}
    public boolean move(Native950BossFight f){if(f.target()!=null)f.face(f.target());return true;}
    public int playerAttackRange(Native950BossFight f,Player p){return 16;}
    public boolean wantsIdleTicks(Native950BossFight f){return true;}
    void observe(){if(!started&&battle.startTick()>=0){started=true;nextSpecial=now()+28;for(Player p:battle.roster().atStart())entrants.put(p,p.getRealChannel());if(hard)Native950BArchGlacorHardRewards.started(this);}
        if(started)for(Map.Entry<Player,Channel> row:entrants.entrySet())if(!present(row.getKey())||row.getValue()!=row.getKey().getRealChannel())invalid.add(row.getKey());}
    public boolean tick(Native950BossFight f){observe();if(complete||!started||players().isEmpty())return false;
        if(mechanic<0&&now()>=nextSpecial){begin(next());return false;}
        if(mechanic==0&&!minions.isEmpty()||mechanic==4)return false;
        if(mechanic==2||mechanic==3)return false;
        if(now()>=f.nextAttackTick()){Player p=f.target();if(p==null||!present(p))p=f.nearest(players());if(p!=null)auto(p,mechanic==1);}
        return false;
    }
    int next(){if(mask==0)return -1;if(bag.isEmpty())for(int i=0;i<5;i++)if((mask&(1<<i))!=0)bag.add(i);return bag.remove(battle.random().between(0,bag.size()-1));}
    void say(String text){for(Player p:players())p.sendMessage(text);}
    /** BOSSAUTH fronts: one transcript line for {@code event} (chat with the speaker colour) and one of its voice takes. */
    void speak(String event){Native950BArchGlacorVoices.Line l=Native950BArchGlacorVoices.pick(event,battle.random());if(l==null)return;say(Native950BArchGlacorVoices.chat(l));
        Native950BossPresentation.voice(battle,l.voices[battle.random().between(0,l.voices.length-1)]);}
    static final String[] MECHANIC_EVENT={"minions","flurry","pillars","cannon","core"};
    void later(int ticks,String text,Runnable r){int generation=epoch;battle.after(ticks,text,b->{if(!complete&&!battle.closed()&&generation==epoch)r.run();});}
    Native950BossAttack.Builder attack(String name,Native950BossAttack.Type type,int low,int high){boolean scales=hard&&!"Hoary Chill".equals(name)&&!"Frost cannon".equals(name);double multiplier=scales?1D+enrage/100D:1D;Native950BossAttack.Builder a=Native950BossAttack.of(type).name(name).range((int)(low*multiplier),(int)(high*multiplier)).oversized();return hard?a:a.bypass(Native950BossAttack.Bypass.LIFE_SIGNS);}
    void auto(Player p,boolean flurry){Native950BossAttack.Type type=flurry&&battle.random().chance(.5)?Native950BossAttack.Type.RANGED:Native950BossAttack.Type.MAGIC;
        if(flurry&&hard)type=new Native950BossAttack.Type[]{Native950BossAttack.Type.MELEE,Native950BossAttack.Type.RANGED,Native950BossAttack.Type.MAGIC}[battle.random().between(0,2)];
        // BOSSAUTH fronts: the tell is the arm (Strategies: auto "swings either of its arms up"; Flurry magic "raises one arm backward",
        // ranged "raises one arm forward and conjures up green energy", melee "slams the bridge with one arm"). Pairs on skeleton 5145
        // (render 4560): 34272/34273 (34273 = the Beasts guide's Flurry), 34274/34275, 34276/34277 - one sequence per arm, INFERRED by
        // shared frame sounds; the invented per-attack chat is gone. Every auto now animates (the normal auto had none).
        int arm=battle.random().between(0,1);
        fight.animate(type==Native950BossAttack.Type.MAGIC?34272+arm:type==Native950BossAttack.Type.RANGED?34274+arm:34276+arm);
        Native950BossAttack a=attack(flurry?"Flurry":"Arch-Glacor magic",type,0,1368).prayer(flurry?.65:.5).accuracy(type==Native950BossAttack.Type.MELEE?Native950BossAttack.Accuracy.ALWAYS:Native950BossAttack.Accuracy.ROLL).telegraphTicks(2).build();
        fight.hitLater(p,a,2);fight.setNextAttack(flurry?4:7);autos++;
    }
    void begin(int selected){if(complete||battle.closed()||mechanic>=0)return;epoch++;mechanic=selected;used++;hoary=0;
        if(selected<0){speak("creep");creep(battle.random().chance(.5)?0:1);nextSpecial=now()+40;return;}
        speak(MECHANIC_EVENT[selected]);beamTold=creepTold=shieldLine=false;
        if(selected==1)say("The Arch-Glacor focuses its attacks."); // transcript: the game line after the Flurry call
        if(selected==0){fight.animate(34281);summonMinions();}
        else if(selected==1){fight.animate(34273);until=now()+25;fight.setNextAttack(1);}
        else if(selected==2){fight.animate(34279);creep(1);until=now()+36;later(5,"first ice pillar",()->pillar(1752,1068));later(12,"second ice pillar",()->pillar(1772,1068));if(hard)later(19,"third ice pillar",()->pillar(1762,1066,true));}
        else if(selected==3){fight.animate(34278);creep(2);until=now()+15;later(8,"frost cannon",this::cannon);if(hard){later(9,"second frost cannon",this::cannon);later(10,"third frost cannon",this::cannon);}}
        else{creep(2);later(5,"expose frozen core",this::summonArms);nextPulse=now()+9;}
    }
    void cannon(){if(!complete)speak("cannonFollow");for(Player p:players()){if(hard&&!p.isStunImmune()&&!Native950Abilities.stunImmune(p)){fight.stun(p,10);fight.bind(p,10);}fight.hit(p,attack("Frost cannon",Native950BossAttack.Type.MAGIC,7000+2250*(mechanics-1),7000+3500*(mechanics-1)).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());}}
    void creep(int side){creepTold=false;
        // Cache proves the bridge; exact retail cutoffs are not published. These floor bands keep a free escape corridor.
        final int left=side==0||side==2?1756:1746,right=side==1||side==2?1767:1777;
        later(4,"creeping ice",()->{for(Player p:players()){WorldTile t=source(p);if(t==null)continue;int x=t.getX();if(x<left||x>right){fight.hit(p,attack("Creeping ice",Native950BossAttack.Type.MELEE,600,1200).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());if(!creepTold){creepTold=true;speak("creepHit");}if(present(p))fight.relocate(p,real(Math.max(left,Math.min(right,x)),Math.max(1065,Math.min(1071,t.getY()))),Native950BossFight.Relocate.FORCE_WALK);}}});
    }
    void summonMinions(){int[][] spots={{1757,1066},{1761,1066},{1765,1066},{1769,1066}};for(int i=0;i<4;i++){int id=i<2?28246:28248;
        NPC n=battle.spawn(id,new WorldTile(spots[i][0],spots[i][1],1),Native950BossProfiles.derive(module.KEY,id,new Native950BossProfiles.Scale().lifePoints(hard?hardMinionLp(enrage):minionLp(mechanics))),new Add(false));minions.add(n);}if(hard&&enrage>=250&&used>1)minions.add(battle.spawn(28247,new WorldTile(1763,1066,1),Native950BossProfiles.derive(module.KEY,28247,new Native950BossProfiles.Scale().lifePoints(2*hardMinionLp(enrage))),new Add(false)));}
    void summonArms(){core=battle.place(28244,new WorldTile(1761,1064,1));for(int i=0;i<2;i++){int id=28242+i;NPC n=battle.spawn(id,new WorldTile(i==0?1756:1766,1065,1),Native950BossProfiles.derive(module.KEY,id,new Native950BossProfiles.Scale().lifePoints(hard?hardArmLp(enrage):armLp(mechanics))),new Add(true));arms.add(n);}
        for(Player p:players()){WorldTile t=source(p);if(t!=null&&(t.getX()<1759||t.getX()>1765))fight.relocate(p,real(1762,1068),Native950BossFight.Relocate.TELEPORT);}}
    final class Add implements Native950BossEncounter {
        final boolean arm;final int generation=epoch;Native950BossFight owner;boolean consumed;Add(boolean arm){this.arm=arm;}
        public void attached(Native950BossFight f){owner=f;f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossProfiles.defences(module.KEY,f.npc().getId()));if(arm)f.setBlocksTiles(true);}
        public boolean move(Native950BossFight f){return arm;}
        public boolean tick(Native950BossFight f){if(arm)return false;Player p=f.target();if(p!=null&&now()>=f.nextAttackTick()){Native950BossAttack.Type t=(f.npc().getId()==28246||f.npc().getId()==28247)?Native950BossAttack.Type.MELEE:Native950BossAttack.Type.MAGIC;f.hitLater(p,attack("Glacyte attack",t,0,f.npc().getId()==28247?950:672).onLand(l->{if(l.result()!=null&&!l.result().missed())freezingBlood(l.target());}).build(),1);f.setNextAttack(4);}return false;}
        public void died(Native950BossFight f,Player p){if(consumed||complete||battle.closed()||epoch!=generation||f==null||f!=owner||f.encounter()!=this||f.battle()!=battle||battle.fight(f.npc())!=f||Native950BossBattle.of(f.npc())!=battle||!f.npc().isDead())return;
            if(Native950AchievementImpact.deferDeath(f,()->died(f,p)))return;consumed=true;
            if(arm){if(!arms.contains(f.npc()))return;speak("armKilled");hoaryEnds=now()+4;finishMechanic();}
            else if(minions.remove(f.npc())){if(f.npc().getId()!=28247){WorldTile t=source(f.npc());NPC n=battle.place(28249,t);cores.add(n);}if(minions.isEmpty()){speak("minionsDead");clearFreezing();finishMechanic();}}}
    }
    void shatter(Player p,NPC n){if(complete||!present(p)||!cores.contains(n)||Native950BossBattle.of(n)!=battle)return;
        // Dedicated core Wiki oldid36815835 specifies1249 normal/2499 hard and bypasses the minion/core barriers.
        Native950BossCombat.glacyteCore(fight,p,()->!complete&&!battle.closed()&&present(p)&&cores.contains(n)&&!n.hasFinished()&&Native950BossBattle.of(n)==battle,()->{cores.remove(n);battle.remove(n);});}
    void pillar(int x,int y){pillar(x,y,false);}
    void pillar(int x,int y,boolean drain){Pillar p=new Pillar(battle.place(28245,new WorldTile(x,y,1)),drain);pillars.add(p);}
    final class Pillar {final NPC npc;final boolean drain;Pillar(NPC n,boolean d){npc=n;drain=d;}}
    final Set<Player> enrageShown=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    public void tick(Native950BossBattle b){observe();if(hard)for(Player p:players())if(enrageShown.add(p))Native950BossPresentation.var(p,HUD_ENRAGE,enrage,true);if(complete||!started)return;
        if(mechanic==4&&!arms.isEmpty()){
            for(Player p:players()){WorldTile t=source(p);if(t!=null&&(t.getX()<1759||t.getX()>1765))fight.relocate(p,real(t.getX()<1759?1759:1765,Math.max(1065,Math.min(1071,t.getY()))),Native950BossFight.Relocate.TELEPORT);}
            if(now()>=nextPulse){nextPulse=now()+1;hoary++;int damage=Math.min(30000,100*hoary*hoary);for(Player p:players()){Native950BossPresentation.buff(p,HOARY_CHILL,0);fight.hit(p,attack("Hoary Chill",Native950BossAttack.Type.MAGIC,damage,damage).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());}}
        }
        if(mechanic==2)for(Pillar pillar:new ArrayList<>(pillars)){List<Player> ps=players();if(ps.isEmpty())break;Player target=fight.nearest(ps);WorldTile t=source(target),from=source(pillar.npc);if(t==null||from==null)continue;
            int x=from.getX()+Integer.signum(t.getX()-from.getX()),y=from.getY();if(x==t.getX())y+=Integer.signum(t.getY()-y);
            pillar.npc.setNextWorldTile(real(x,y));for(Player p:ps)if(p.withinDistance(real(x,y),1)&&tellBeam())fight.hit(p,attack("Pillars of Ice",Native950BossAttack.Type.TYPELESS,1000,1500).hardness(Native950BossAttack.Hardness.HARD).onLand(l->{if(!l.result().missed()){fight.drainPrayer(l.target(),(int)Math.ceil(l.target().getSkills().getLevelForXp(Skills.PRAYER)*.8));if(pillar.drain)fight.drainAdrenaline(l.target(),10);}}).build());
        }
        if((mechanic==1||mechanic==2||mechanic==3)&&now()>=until)finishMechanic();
        // "Last until 2.4 seconds after you destroy one of the Icy Arms"
        if(hoaryEnds>=0&&now()>=hoaryEnds){hoaryEnds=-1;for(Player p:players())Native950BossPresentation.clearBuff(p,HOARY_CHILL);}
    }
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(complete){hit.setLifePoints(0);return;}
        // BOSSAUTH fronts: a core "will also deal the damage if the Arch-Glacor is invincible" (Unstable glacyte core 36815835), but
        // the minion barrier still takes 98 % of it: "Unstable glacyte cores clicked before all minions are killed ... will reduce
        // damage dealt to the Arch-Glacor to around 50 each" (Strategies 37180168, Hard mode - Glacyte Minions notes)
        boolean core=hit.kind()==Native950BossFight.Kind.RETRIBUTION&&"Unstable glacyte core".equals(hit.ability());
        if(mechanic==4&&!core){hit.setLifePoints(0);return;}
        if(!minions.isEmpty()){hit.setLifePoints(hit.lifePoints()*.02);if(!core)shielded(hit.source());return;}
        if(hit.lifePoints()>=10000)speak("critical"); // the transcript's own {{fact}}: "hits equal or greater to 10,000" (APPROXIMATED)
    }
    /** "The Arch-Glacor is immune to all damage while there are glacytes nearby." (#AE0000), then maybe one channeller line. */
    void shielded(Player p){if(p==null)return;Long told=shieldTold.get(p);if(told!=null&&now()-told<5)return;shieldTold.put(p,now());
        p.sendMessage("<col=ae0000>The Arch-Glacor is immune to all damage while there are glacytes nearby.</col>");if(!shieldLine){shieldLine=true;speak("shieldHit");}}
    boolean tellBeam(){if(!beamTold){beamTold=true;speak("beamHit");}return true;}
    static final int HOARY_CHILL=41057,FREEZING_BLOOD=45584,FREEZING_STACKS=50198,HUD_ENRAGE=50177;
    /** Wiki "Freezing Blood" 45584: +1 stack per successful glacyte attack (at most one per tick); at 10, cleared plus a 3 s stun and bind. */
    void freezingBlood(Player p){if(p==null||complete||!present(p))return;int[] s=freezing.computeIfAbsent(p,k->new int[]{0,-1});if(s[1]==(int)now())return;s[1]=(int)now();s[0]++;
        if(s[0]>=10){s[0]=0;Native950BossPresentation.clearBuff(p,FREEZING_BLOOD);Native950BossPresentation.var(p,FREEZING_STACKS,0,true);fight.stun(p,5);fight.bind(p,5);return;}
        Native950BossPresentation.var(p,FREEZING_STACKS,s[0],true);Native950BossPresentation.buff(p,FREEZING_BLOOD,0);}
    /** "Players will have the Freezing Blood debuff until all the minions are killed" (Strategies, Glacyte Minions). */
    void clearFreezing(){for(Player p:new ArrayList<>(freezing.keySet())){Native950BossPresentation.clearBuff(p,FREEZING_BLOOD);Native950BossPresentation.var(p,FREEZING_STACKS,0,true);}freezing.clear();}
    void finishMechanic(){epoch++;for(NPC n:new ArrayList<>(arms))if(!n.isDead())battle.remove(n);arms.clear();if(core!=null){battle.remove(core);core=null;}for(Pillar p:pillars)battle.remove(p.npc);pillars.clear();mechanic=-1;nextSpecial=now()+28;fight.setNextAttack(7);}
    public void died(Native950BossFight f,Player credited){if(complete||battle.closed()||f==null||f!=fight||f.encounter()!=this||f.battle()!=battle||battle.state(Object.class)!=this||battle.fight(boss)!=f||f.npc()!=boss||!boss.isDead()||Native950BossBattle.of(boss)!=battle)return;
        observe();if(!started)return;
        if(Native950AchievementImpact.deferDeath(f,()->died(f,credited)))return;
        observe();speak("defeated");clearFreezing();for(Player p:players())Native950BossPresentation.clearBuff(p,HOARY_CHILL);complete=true;epoch++;Native950BossHud.close(battle);for(NPC n:new ArrayList<>(battle.npcs()))if(n!=boss)battle.remove(n);
        if(!battle.practice()&&!Native950AchievementImpact.failed(f)){final List<Player> recipients=new ArrayList<>();Map<Player,Integer> rank=Native950BossLoot.ranking(battle,boss);
            for(Player p:entrants.keySet())if(!invalid.contains(p)&&present(p)&&rank.containsKey(p))recipients.add(p);
            final boolean solo=entrants.size()==1&&battle.session()!=null&&battle.session().settings().maxPlayers==1;
            final long ticks=battle.recordTicks();Runnable award=()->{battle.creditKill(boss,credited);if(!hard&&mask==31)for(Player p:recipients)if(present(p)&&entrants.get(p)==p.getRealChannel()){
                try{boolean unlocking=false;Native950FeatureState next=Native950FeatureState.stored(p);TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(next.get(301));journal.put(3685<<16,1);
                    if(solo){byte[] old=Native950BossState.get(p,module.KEY,0);byte[] mode=Arrays.copyOf(old==null?new byte[0]:old,Math.max(8,old==null?0:old.length));unlocking=mode[7]!=1;mode[7]=1;next=Native950BossState.apply(next,module.KEY,0,mode);if(ticks>=0&&ticks<300)journal.put(3681<<16,1);}
                    next=next.with(301,Native950AchievementEvents.encode(journal));if(!Native950FarmingPlanterPurchase.saveFits(p,next,Native950BossState.TAG,301))throw new IllegalArgumentException("Character progress envelope is full");next.commit(p);Native950AchievementEvents.publish(p);Native950AchievementArchGlacor.publish(p);Native950LeaguesVarrock.glacor(p,hard);
                    // BOSSAUTH fronts: Transcript:Glacor Front "If hard mode was unlocked" (#00FF00; the transcript's spelling)
                    if(unlocking){p.sendMessage("<col=00ff00>Killing the Arch-flacor without the help of any of the channellers has unlocked hard mode.</col>");Native950BArchGlacorLobby.publish(p);}
                }catch(IllegalArgumentException full){p.sendMessage("Your Arch-Glacor achievement progress could not be saved because your optional storage is full.");}}};
            if(!Native950AchievementImpact.afterReceipts(battle,award))award.run();}
        module.rearm(this);
    }
    public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT||!present(p)||p.getNextWorldTile()!=null&&!battle.arena().contains(p.getNextWorldTile()))invalid.add(p);}
    public void playerDied(Native950BossFight f,Player p){if(f==null||f!=fight||f.battle()!=battle||f.encounter()!=this||battle.fight(boss)!=f)return;observe();invalid.add(p);if(started)Native950BArchGlacorHardRewards.died(p,this);}
    public void reset(Native950BossFight f){if(f==null||f!=fight||f.battle()!=battle||f.encounter()!=this||battle.fight(boss)!=f)return;if(!complete&&started&&players().isEmpty()){if(hard&&player!=null)Native950BArchGlacorHardRewards.died(player,this);complete=true;epoch++;module.rearm(this);}}
    public void closed(Native950BossBattle b){complete=true;epoch++;entrants.clear();invalid.clear();}
    String describe(){return (hard?"hard "+enrage+"% ":"normal ")+mechanics+" mechanics; active="+mechanic+" minions="+minions.size()+" arms="+arms.size()+" done="+complete;}
}
