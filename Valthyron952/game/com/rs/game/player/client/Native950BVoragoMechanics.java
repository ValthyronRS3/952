package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Weekly mechanics. Numeric assumptions are enumerated in vorago/LIMITATIONS.md. */
final class Native950BVoragoMechanics {
    final Native950BVoragoEncounter e;
    final List<Add> adds = new ArrayList<>();
    final List<Native950BossObjects.Handle> objects = new ArrayList<>();
    final List<int[]> fallen = new ArrayList<>();
    final Set<Player> defeatedClone = Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    final Map<Player,Long> purple = new IdentityHashMap<>();
    final Map<Player,Integer> mistTicks = new IdentityHashMap<>(), suffocation = new IdentityHashMap<>();
    final Map<Player,Integer> teams = new IdentityHashMap<>();
    WorldTile mist;
    long mistUntil, immuneUntil, endStart = -1;
    int epoch, endCorner = -1, blueCharges, redCharges;
    int[] endOrder,endBombs;boolean purpleTriggered; // BOSSAUTH vorago: corner bombs (second/third corner blue or red at random, fourth purple)
    static final int RED_BOMB=95042,BLUE_BOMB=95043,PURPLE_BOMB=95044;
    final Map<Integer,Native950BossObjects.Handle> bombs = new HashMap<>();

    Native950BVoragoMechanics(Native950BVoragoEncounter encounter) { e = encounter; }
    Native950BossFight f() { return e.fight; }
    long now() { return Native950BossClock.now(); }
    Player randomPlayer() { List<Player> p=e.players(); return p.isEmpty()?null:p.get(e.battle.random().between(0,p.size()-1)); }
    void later(int ticks, String name, Runnable action) {
        final int expected=epoch, phase=e.phase;
        e.battle.after(ticks,name,b->{if(epoch==expected&&e.phase==phase&&!e.complete&&!e.transition)action.run();});
    }
    WorldTile section() {
        int[] h=e.home(); List<WorldTile> tiles=new ArrayList<>();
        for(int x=-8;x<=8;x+=8)for(int y=-8;y<=8;y+=8){WorldTile p=new WorldTile(h[0]+x,h[1]+y,0);if(Native950BossAreas.floorFree(e.battle.tile(p),5))tiles.add(p);}
        return tiles.isEmpty()?new WorldTile(h[0],h[1],0):tiles.get(e.battle.random().between(0,tiles.size()-1));
    }
    WorldTile free(WorldTile source,int size) {
        for(int radius=0;radius<=8;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
            WorldTile p=new WorldTile(source.getX()+dx,source.getY()+dy,source.getPlane());
            WorldTile mapped=e.battle.tile(p);
            if(e.battle.arena().contains(mapped)&&Native950BossAreas.floorFree(mapped,size))return p;
        }
        throw new IllegalStateException("No floor for Vorago mechanic near "+source);
    }
    boolean immune() { return now()<immuneUntil || (e.phase>=3&&!e.waterfallPhase()&&!e.finale()&&e.weekly()==1&&living(17185)>0); }
    double reduction() { return endCorner<0||endBombs==null?1D:1D/divisor(endBombs[endCorner]); }
    /** BOSSAUTH vorago: damage taken in The End by the bomb its current corner holds - initial 1, blue 1/2, red 1/3, purple 1/4 (Strategies "The End"). */
    static int divisor(int bomb) { return bomb==BLUE_BOMB?Native950BVoragoEncounter.k("endDivisorBlue"):bomb==RED_BOMB?Native950BVoragoEncounter.k("endDivisorRed"):bomb==PURPLE_BOMB?Native950BVoragoEncounter.k("endDivisorPurple"):1; }
    int living(int id) { int n=0;for(Add a:adds)if(a.npc.getId()==id&&!a.dead)n++;return n; }
    /** BOSSAUTH vorago: the live Scopulus spawned at {@code index} (0 south-west, 1 south-east, 2 north = anticlockwise order). */
    Add scopulus(int index) { for(Add a:adds)if(a.id==17185&&!a.dead&&a.index==index)return a;return null; }
    Native950BossObjects.Handle object(int id,int type,WorldTile source) { for(Native950BossObjects.Handle previous:objects)if(previous.object().getType()==type&&Native950BVoragoEncounter.same(previous.object(),e.battle.tile(source)))previous.remove();Native950BossObjects.Handle h=e.battle.placeObject(id,type,0,source,0);objects.add(h);return h; }
    void special(int action) {
        switch(action){
            case Native950BVoragoEncounter.CEILING: ceiling();break;
            case Native950BVoragoEncounter.SCOPULUS:e.red(e.farthest());break;
            case Native950BVoragoEncounter.VITALIS:vitalis();break;
            case Native950BVoragoEncounter.GREEN:green();break;
            case Native950BVoragoEncounter.TEAM:teamSplit();break;
            case Native950BVoragoEncounter.END:theEnd();break;
            case Native950BVoragoEncounter.PURPLE:purple(false);break;
            default:throw new IllegalArgumentException("Vorago special "+action);
        }
    }
    void fallenRocks() {
        List<int[]> old=new ArrayList<>(fallen);fallen.clear();if(e.hard())return;
        for(int[] offset:old){WorldTile source=new WorldTile(e.home()[0]+offset[0],e.home()[1]+offset[1],0),centre=e.battle.tile(new WorldTile(source.getX()+2,source.getY()+2,0));e.fx.tile(centre,"ceilingShadow");later(3,"Carried ceiling rock falls",()->fallingRock(source));later(10,"Carried ceiling rock",()->{List<Player> victims=near(centre,3);int lp=4000/Math.max(1,victims.size());for(Player p:victims)f().hit(p,e.soft("Carried ceiling rock",lp,lp,false));object(84962,10,source);});}
    }
    void ceiling() {
        WorldTile source=section(),centre=e.battle.tile(new WorldTile(source.getX()+2,source.getY()+2,0));
        e.fx.anim("ceiling");e.fx.gfx("ceilingGfx");e.fx.tile(centre,"ceilingShadow");
        final WorldTile[] jump={null};
        later(3,"Ceiling rock falls",()->fallingRock(source));
        later(7,"Vorago ceiling jump",()->{jump[0]=section();e.fx.anim("jump");e.fx.gfx("jumpGfx");e.fx.tile(e.battle.tile(new WorldTile(jump[0].getX()+2,jump[0].getY()+2,0)),"jumpShadow");});
        later(9,"Vorago ceiling landing",()->{if(jump[0]==null)jump[0]=section();f().teleport(e.battle.tile(jump[0]));e.landed();});
        later(10,"Ceiling collapse",()->{
            List<Player> victims=near(centre,3);int damage=e.hard()?6000:8000/Math.max(1,victims.size());
            for(Player p:victims)f().hit(p,e.soft("Ceiling collapse",damage,damage,false));
            object(84962,10,source);fallen.add(new int[]{source.getX()-e.home()[0],source.getY()-e.home()[1]});
            WorldTile landing=jump[0]!=null?jump[0]:section();WorldTile sw=e.battle.tile(landing);
            for(Player p:victims)e.fx.playerAnim(p,"knockback");
            for(Player p:e.players())if(e.under(p,sw)){e.fx.playerAnim(p,"knockback");f().relocate(p,e.battle.tile(free(new WorldTile(landing.getX()+5,landing.getY()+2,0),1)),Native950BossFight.Relocate.TELEPORT);}
        });
    }
    /** BOSSAV av-vorago: the falling ceiling rock (loc 84963, its own 210-cycle fall sequence 20373); the debris replaces it on landing. */
    void fallingRock(WorldTile source) { int id=Native950BVoragoVisuals.fx("fallingRock"); if(id>=0)object(id,10,source); }
    List<Player> near(WorldTile p,int radius) { List<Player> result=new ArrayList<>();for(Player q:e.players())if(q.getPlane()==p.getPlane()&&Native950BVoragoEncounter.distance(p,q)<=radius)result.add(q);return result; }
    void scopuli() {
        int[] h=e.home();int[][] positions={{h[0]-3,h[1]-5},{h[0]+5,h[1]-5},{h[0]+1,h[1]+7}};
        for(int i=0;i<(e.hard()?3:2);i++)spawnAdd(17185,new WorldTile(positions[i][0],positions[i][1],0),null,i);
    }
    Add spawnAdd(int id,WorldTile source,Player target,int index) {
        Add a=new Add(id,target,index);a.npc=e.battle.spawn(id,free(source,id==17185?2:1),a);adds.add(a);return a;
    }
    void vitalis() {
        // BOSSAUTH vorago: "If Vorago is too close to the western edge, he uses a red bomb instead ... followed by 4 attacks and the
        // reflect mechanic is skipped" (to bleeds / to the next special in hard mode); otherwise the orb pushes the team back one square.
        if(e.finale()&&e.push<=-Native950BVoragoEncounter.k("finaleRedEdgePush")){e.red(e.farthest());int i=e.sequenceAt,n=e.sequence.length;while(e.sequence[i]==Native950BVoragoEncounter.AUTO)i=(i+1)%n;if(e.sequence[i]==Native950BVoragoEncounter.REFLECT){i=(i+1)%n;while(e.sequence[i]==Native950BVoragoEncounter.AUTO)i=(i+1)%n;}e.detourAutos=Native950BVoragoEncounter.k("finaleRedEdgeAutos");e.detourResume=i;return;}
        if(e.finale()&&Native950BVoragoEncounter.k("finaleVitalisPush")>0)e.pushBack();
        WorldTile source=section(),centre=e.battle.tile(new WorldTile(source.getX()+2,source.getY()+2,0));
        e.fx.anim("vitalis");e.fx.gfx("vitalisLaunch");e.fx.shoot("vitalisProjectile",centre,5,"vitalis");
        later(5,"Vitalis orb",()->{
            e.fx.tile(centre,"vitalisImpact");
            int base=e.finale()?e.battle.random().between(e.hard()?3:2,e.hard()?5:4):(e.hard()?8:5);
            List<Player> catchers=near(centre,2);int caught=Math.min(base,catchers.size());
            for(int i=0;i<caught;i++){Player p=catchers.get(i);e.fx.gfxOn(p,"vitalisImpact");f().hit(p,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Vitalis orb").hardness(Native950BossAttack.Hardness.SOFT).range(e.hard()?3000:2000,e.hard()?3000:2000).interactions(Native950PlayerDefensives.Interaction.RESONANCE_NONE).onLand(l->{if(l.result().lifePoints()>0)e.pushBack();}).build());}
            int amount=Math.min(base-caught,(e.hard()?25:15)-living(17157));
            for(int i=0;i<amount;i++){Add a=spawnAdd(17157,new WorldTile(source.getX()+i%3,source.getY()+i/3,0),null,i);}
        });
    }
    void green() {
        if(!e.finale()){WorldTile t=section();mist=e.battle.tile(new WorldTile(t.getX()+2,t.getY()+2,0));mistUntil=now()+50;mistTicks.clear();object(87322,10,t);}
        Player first=randomPlayer();if(first==null)return;
        e.fx.anim("magic");e.fx.gfx("greenLaunch");
        if(mist!=null){e.fx.shoot("greenProjectile",mist,1,"green");e.fx.shootFrom(mist,"greenProjectile",first,3,"bounce");}
        else e.fx.shoot("greenProjectile",first,3,"green");
        if(!e.hard())first.sendMessage("<col=ff0000>Vorago has sent a green bomb after you."); // BOSSAUTH vorago: the chatbox line ("...Run!" is the on-screen overlay)
        Set<Player> seen=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        bounceGreen(first,0,seen);
    }
    void bounceGreen(Player target,int bounce,Set<Player> seen) {
        later(3,"Green bomb bounce",()->{
            if(!e.players().contains(target))return;
            List<Player> alternatives=near(target,2);alternatives.remove(target);
            boolean alone=alternatives.isEmpty(),again=seen.contains(target);seen.add(target);
            int count=e.waterfallPhase()||e.finale()?4:5;
            if(alone||bounce<count-1){int lp=alone?(again?e.battle.random().between(10000,11000):10000):again?e.battle.random().between(7000,9000):1000;
                e.fx.gfxOn(target,"greenImpact");for(Player p:near(target,1)){f().hit(p,e.soft("Green bomb",lp,lp,alone||p!=target));f().drainAdrenaline(p,100);f().defensiveReset(p,0);}}
            if(alone){e.skipAutos();return;}
            if(bounce<count-1){Player next=alternatives.get(e.battle.random().between(0,alternatives.size()-1));e.fx.shootFrom(new WorldTile(target),"greenProjectile",next,3,"bounce");bounceGreen(next,bounce+1,seen);}
        });
    }
    /**
     * BOSSAUTH vorago: the final platform is a 5-wide strip Vorago blocks (x 3091-3114 in phases 5/10): "There are only 2 spots each box
     * can appear in on phase 5: the west and centre of the strip. The latter location can only contain the boxes after Vorago has been
     * pushed far enough east" (Strategies) - the nine-square section could put the boxes behind him. APX-vorago-3: the centre once he is
     * finaleCentreBoxPush squares east.
     */
    WorldTile finaleBoxSection() { boolean centre=e.push>=Native950BVoragoEncounter.k("finaleCentreBoxPush")&&e.battle.random().between(0,1)==1;return new WorldTile(centre?3100:3093,5983,0); }
    void teamSplit() {
        int charge=e.hard()?10:13;immuneUntil=now()+charge;e.busyUntil=immuneUntil;e.fx.anim("charge");teams.clear();
        WorldTile s=e.finale()&&e.phase!=11?finaleBoxSection():section();int size=e.hard()?1:2;WorldTile red=e.battle.tile(free(s,1)),blue=e.battle.tile(free(new WorldTile(s.getX()+4,s.getY(),0),1));
        List<Player> ps=e.players();for(int i=ps.size()-1;i>0;i--){int j=e.battle.random().between(0,i);Collections.swap(ps,i,j);}
        for(int i=0;i<ps.size();i++){Player p=ps.get(i);int colour=i%2;teams.put(p,colour);f().defensiveReset(p,17);p.sendMessage("TeamSplit: enter the "+(colour==0?"red":"blue")+" box.");}
        List<Native950BossObjects.Handle> boxes=new ArrayList<>();
        for(int c=0;c<2;c++){WorldTile p=e.source(c==0?red:blue);for(int x=0;x<size;x++)for(int y=0;y<size;y++)boxes.add(object(c==0?88882:87328,22,new WorldTile(p.getX()+x,p.getY()+y,0)));}
        later(charge,"TeamSplit explosion",()->{e.fx.anim("blast");e.fx.gfx("blastGfx");for(Player p:e.players()){Integer c=teams.get(p);WorldTile box=c!=null&&c==0?red:blue;boolean safe=c!=null&&p.getX()>=box.getX()&&p.getX()<box.getX()+size&&p.getY()>=box.getY()&&p.getY()<box.getY()+size;if(!safe)f().hit(p,e.soft("TeamSplit",e.hard()?9000:8000,e.hard()?9000:8000,false));}for(Native950BossObjects.Handle box:boxes)box.remove();teams.clear();});
    }
    void waterfall() {
        if(e.waterfalls>=3){clones();return;}
        int charge=e.hard()?13:17;int[] h=e.home();for(Native950BossObjects.Handle rock:objects)if(rock.live()&&rock.object().getId()==84962&&Native950BVoragoEncounter.distance(rock.object(),e.tile(h[0],h[1]))<=3)rock.remove();boolean moved=!Native950BVoragoEncounter.same(e.source(e.npc),new WorldTile(h[0],h[1],0));if(moved){f().teleport(e.tile(h[0],h[1]));later(2,"Vorago waterfall charge",()->e.fx.anim("charge"));}else e.fx.anim("charge");e.busyUntil=now()+charge;
        int corner=e.battle.random().between(0,3);int sx=(corner==0||corner==3)?-1:1,sy=corner<2?1:-1;
        WorldTile safe=e.tile(h[0]+2+sx*10,h[1]+2+sy*10);Native950BossObjects.Handle water=object(84967,10,e.source(safe));
        for(Player p:e.players())f().defensiveReset(p,25);
        later(charge,"Waterfall blast",()->{e.fx.anim("blast");e.fx.gfx("blastGfx");for(Player p:e.players())if(Native950BVoragoEncounter.distance(p,safe)>4)f().hit(p,e.soft("Waterfall",e.hard()?10000:9000,e.hard()?11000:10000,false));water.remove();if(++e.waterfalls==3){e.handle=true;e.piece(28604,null);}});
    }
    void clones() {
        List<Player> ps=e.players();ps.remove(f().target());ps.removeIf(p->f().distance(p)>15);
        // BOSSAUTH vorago: clone skip - "automatically skip the next seven auto-attacks and head straight into the weekly special attack"
        if(ps.isEmpty()){while(e.sequence[e.sequenceAt]==Native950BVoragoEncounter.AUTO)e.sequenceAt=(e.sequenceAt+1)%e.sequence.length;return;}
        e.cloneAutos=6;e.fx.anim("melee");if(e.hard())e.holdSpecialUntil=now()+Native950BVoragoEncounter.k("hardCloneHoldTicks"); /* BOSSAUTH vorago: hard mode phase 9 "3 attacks or 20 seconds" */int count=Math.min(ps.size(),(1+e.players().size()/7)*(e.hard()?2:1));
        for(int i=0;i<count;i++){Player p=ps.remove(e.battle.random().between(0,ps.size()-1));int style;try{style=Native950CombatStyles.loadout(p).style();}catch(IllegalArgumentException unarmedOrUnsupported){style=0;}/* BOSSAUTH vorago: an unarmed/unsupported main hand is cloned as melee (a throw here isolated the whole tick) */int id=style==1?17159:style==2?17160:17158;spawnAdd(id,e.source(p),p,i);}
    }
    void purple(boolean everyone) {
        List<Player> ps=e.players();int count=everyone?ps.size():Math.min(ps.size(),e.hard()&&e.phase>=9?10:5);
        for(int i=0;i<count;i++){Player p=ps.remove(e.battle.random().between(0,ps.size()-1));e.fx.shoot("purpleProjectile",p,2,"purple");purple.put(p,now()+e.battle.random().between(10,40));}
    }
    void theEnd() {
        endStart=now();endCorner=0;endOrder=new int[]{e.battle.random().between(0,3),0,0,0};for(int i=1;i<4;i++)endOrder[i]=(endOrder[0]+i)%4;
        boolean blueFirst=e.battle.random().between(0,1)==0;endBombs=new int[]{-1,blueFirst?BLUE_BOMB:RED_BOMB,blueFirst?RED_BOMB:BLUE_BOMB,PURPLE_BOMB};purpleTriggered=false; // BOSSAUTH vorago: "The second corner contains either red or blue bombs and the third corner contains the other type. The last corner always contains purple bombs."
        immuneUntil=now()+7;e.busyUntil=now()+63;f().setBlocksTiles(true);e.fx.anim("theEnd");f().say("This is...");
        int n=e.players().size();blueCharges=Math.max(e.hard()?7:5,e.hard()?n+1:(int)Math.ceil(n*.7));redCharges=Math.max(e.hard()?4:3,(int)Math.ceil(e.hard()?n*.6:blueCharges*.6));
        later(7,"The End arms",()->{e.fx.anim("theEndSlam");f().say("The end!");});
        for(int i=0;i<4;i++){later(13+i*14,"The End left arm",()->e.fx.anim("theEndLeftArm"));later(16+i*14,"The End left arm holds",()->e.fx.anim("theEndLeftHold"));}
        for(int i=1;i<4;i++){final int c=i;later(7+i*14,"The End corner",()->{int old=endOrder[endCorner];endCorner=c;e.fx.anim("theEndRightArm");later(1,"The End right arm holds",()->e.fx.anim("theEndRightHold"));for(Player p:e.players())if(quadrant(p)==old){e.fx.playerAnim(p,"knockback");f().hit(p,e.hardHit("The End arm",e.hard()?5000:2500));f().relocate(p,cornerTile(endOrder[c]),Native950BossFight.Relocate.TELEPORT);}for(Native950BossObjects.Handle b:bombs.values())b.remove();bombs.clear();int id=endBombs[c];Native950BossObjects.Handle b=object(id,10,e.source(cornerTile(endOrder[c])));bombs.put(id,b);});}
        later(63,"The End release",()->{e.fx.anim("theEndRelease");endCorner=-1;endStart=-1;suffocation.clear();for(Native950BossObjects.Handle b:bombs.values())b.remove();bombs.clear();f().setBlocksTiles(e.finale());releaseBombs();});
    }
    int quadrant(Player p) { WorldTile t=e.source(p);int[] h=e.home();return t.getY()>=h[1]+2?(t.getX()<h[0]+2?0:1):(t.getX()>=h[0]+2?2:3); }
    WorldTile cornerTile(int c) { int[] h=e.home();return e.battle.tile(free(new WorldTile(h[0]+(c==0||c==3?-6:10),h[1]+(c<2?10:-6),0),1)); }
    void releaseBombs() { if(!purpleTriggered){purpleTriggered=true;purple(true);} /* BOSSAUTH vorago: "Vorago will activate the vitalis bomb, if it has not been activated already" (guide struct 32140) */int n=Math.max(1,e.players().size());if(blueCharges>0){for(Player p:e.players())e.blue(p,true);blueCharges-=n;}if(redCharges>0){for(Player p:e.players())tagRed(p);redCharges-=n;}if(blueCharges>0||redCharges>0)later(3,"The End leftover bombs",this::releaseBombs); }
    void tagRed(Player p) { tagRed(p,null); }
    void tagRed(Player p,WorldTile from) {
        if(from==null)e.fx.shoot("explosiveProjectile",p,2,"explosive");else e.fx.shootFrom(from,"explosiveProjectile",p,2,"bounce");
        later(2,"The End explosive bomb",()->{if(!e.players().contains(p))return;e.explosion(p,e.hard(),"The End explosive bomb",false);}); // BOSSAUTH vorago: an ordinary red bomb ("Red bombs use their hard mode values")
    }
    boolean ownsObject(WorldObject o,int op) {for(Native950BossObjects.Handle h:objects)if(h.live()&&Native950BVoragoEncounter.same(h.object(),o)&&h.object().getId()==o.getId())return o.getId()==84962?op==5:(o.getId()>=95042&&o.getId()<=95044&&op==1);return false;}
    void useObject(Player p,WorldObject o,int op) {
        if(!e.players().contains(p)||!ownsObject(o,op))return;
        if(o.getId()==84962){for(Native950BossObjects.Handle h:objects)if(h.live()&&Native950BVoragoEncounter.same(h.object(),o)){h.remove();f().hit(p,e.soft("Destroy ceiling debris",e.hard()?7000:4000,e.hard()?7000:4000,false));break;}return;}
        if(endCorner<1)return;
        if(o.getId()==95043&&blueCharges>0){blueCharges--;Native950DefensiveAbilities.cancelDevotion(p);e.blue(p,true,false,new WorldTile(o));}else if(o.getId()==95042&&redCharges>0){redCharges--;tagRed(p,new WorldTile(o));}else if(o.getId()==95044&&!purpleTriggered){purpleTriggered=true;purple(true);}
    }
    void tick() {
        long tick=now();
        if(mist!=null&&tick<mistUntil&&tick%5==0){List<Player> within=near(mist,4);for(Player p:e.players())if(!within.contains(p))mistTicks.remove(p);for(Player p:within){int n=mistTicks.getOrDefault(p,0)+1;mistTicks.put(p,n);f().hit(p,e.soft("Green mist",Math.min(1000,300+100*(n-1)),Math.min(1000,600+100*(n-1)),false));f().drainAdrenaline(p,100);f().drainRunEnergy(p,20);}}
        if(endStart>=0&&tick>=endStart+7&&(e.hard()||tick%2==0)){for(Player p:e.players())if(quadrant(p)!=endOrder[endCorner]){int amount=suffocation.getOrDefault(p,0)+100;suffocation.put(p,amount);f().hit(p,e.hardHit("The End suffocation",amount));}else suffocation.remove(p);}
        for(Map.Entry<Player,Long> bomb:new ArrayList<>(purple.entrySet())){Player target=bomb.getKey();if(!e.players().contains(target)){purple.remove(target);continue;}long remaining=bomb.getValue()-tick;if(remaining<=0){purple.remove(target);for(Player p:near(target,e.hard()?3:2)){int lp=e.hard()?4000:2000;f().hit(p,e.pushing(Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Explosive vitalis").hardness(Native950BossAttack.Hardness.SOFT).range(lp,lp).oversized(),lp,lp,-1,p==target?(e.hard()?.5D:0D):1D).build());if(p!=target)f().drainAdrenaline(p,50);}e.fx.gfxOn(target,"explosion");}else if(remaining%5==0)target.sendMessage("Detonation in: "+remaining);}
    }
    void clearPhase() {
        epoch++;for(Add a:adds)if(!a.dead){a.dead=true;a.fight.retire();}adds.clear();for(Native950BossObjects.Handle h:objects)h.remove();objects.clear();bombs.clear();purple.clear();teams.clear();suffocation.clear();defeatedClone.clear();mist=null;immuneUntil=0;endStart=-1;endCorner=-1;
    }
    final class Add implements Native950BossEncounter {
        final int id,index;final Player owner;NPC npc;Native950BossFight fight;boolean dead,enraged,opened;long changedAt;
        Add(int id,Player owner,int index){this.id=id;this.owner=owner;this.index=index;}
        public void attached(Native950BossFight f){fight=f;npc=f.npc();changedAt=now();f.setRespawn(Native950BossFight.Respawn.NEVER);f.setBlocksTiles(id==17157);if(id==17157)e.fx.addAnim(f,"vitalisSpawn");else if(id>=17158&&id<=17160)e.fx.addAnim(f,"cloneSpawn");else if(id==17185){e.fx.addAnim(f,"scopulusRise");e.fx.gfxOn(npc,"scopulusRiseGfx");}f.setNextAttack(id==17157?2:4);}
        public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){eligible.retainAll(e.players());if(owner!=null)return eligible.contains(owner)?owner:null;if(id==17185&&now()-changedAt>=30){changedAt=now();return f.randomOf(eligible);}return eligible.contains(current)?current:f.nearest(eligible);}
        public String attackRequested(Native950BossFight f,Player p){return owner!=null&&p!=owner&&!defeatedClone.contains(p)?"Defeat your own stone clone before assisting another player.":null;}
        public boolean tick(Native950BossFight f){Player target=f.target();if(target==null||now()<f.nextAttackTick())return false;int style=id==17159?1:id==17160?2:0;if(style==0&&f.distance(target)>1)return false;int max=id==17185?1653:id==17157?1250:id==17160?1746:1828;int range=1;
            if(id==17185){Add partner=partner();int nearest=partner==null?20:Native950BVoragoEncounter.distance(npc,partner.npc);double scale=enraged?2:1+Math.max(0,10-nearest)/10D;max=(int)(max*scale);range=enraged?2:1;} // BOSSAUTH vorago: power from its partner
            f.setNextAttack(id==17185?(enraged?Native950BVoragoEncounter.k("scopulusEnragedSpeed"):4):id==17157?2:6);f.animate(f.profile().attackAnim);
            Native950BossAttack.Type type=style==1?Native950BossAttack.Type.RANGED:style==2?Native950BossAttack.Type.MAGIC:Native950BossAttack.Type.MELEE;
            Native950BossAttack.Builder attack=Native950BossAttack.of(type).name(id==17185?"Scopulus melee":id==17157?"Vitalis melee":"Stone clone").range(0,max).onLand(l->{if(l.result().lifePoints()>0)e.pushBack();});
            if(owner!=null&&!opened){opened=true;if(style==0)attack.stuns(e.hard()?5:3);else f.dot(target,Native950BossDot.builder("vorago-clone-bleed").interval(3).maxHits(5).type(type,null).lifePoints((l,r)->r.between(200,400)).freedomClears(true).build());}
            if(id==17185)for(Player p:near(target,range))f.hit(p,attack.build());else f.hit(target,attack.build());return false;
        }
        /** BOSSAUTH vorago: a Scopulus draws power from the next one anticlockwise (south-west, south-east, north). */
        Add partner() { int n=e.hard()?3:2;for(int s=1;s<n;s++){Add a=scopulus((index+s)%n);if(a!=null&&a!=this)return a;}return null; }
        public void died(Native950BossFight f,Player p){dead=true;if(owner!=null)defeatedClone.add(owner);if(id==17185){List<Add> survivors=new ArrayList<>();for(Add a:adds)if(a.id==17185&&!a.dead)survivors.add(a);if(survivors.isEmpty())e.transition();else{
            // BOSSAUTH vorago: "If a Scopulus dies, it enrages the next Scopulus in that order, causing him to heal and roar. However, the
            // Scopulus that was drawing power from the dead Scopulus is the one that will have its attack proprieties increased" (Scopulus page).
            int n=e.hard()?3:2;Add next=null,linked=null;for(int s=1;s<n&&next==null;s++)next=scopulus((index+s)%n);for(int s=1;s<n&&linked==null;s++)linked=scopulus((index-s+n)%n);
            if(next!=null){next.fight.heal(Native950BVoragoEncounter.k("scopulusEnrageHeal"));e.fx.addAnim(next.fight,"scopulusEnrage");}
            if(linked!=null){linked.enraged=true;linked.fight.setNextAttack(Native950BVoragoEncounter.k("scopulusEnragedSpeed"));}}}}
    }
}
