package com.rs.game.player.client;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.util.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Ice diamond: the promise, five real path trolls, Kamil, the slippery ascent and both parents. */
final class Native950QDesertIce extends Native950QDesertBranch {
    static final int CHILD=1932,DUNSTAN=1082,BOOTS=18788,SPIKES=3107,IRON=2351;
    static final int[] SWEETS={1891,1893,1895,1897,1899,1901,1973,1955,2301,2303};
    static final WorldTile CHILD_TILE=t(2835,3740,0),KAMIL_TILE=t(2864,3755,0);
    static final WorldTile[] PARENTS={t(2823,3812,1),t(2825,3811,1)};
    static final Native950BossAreas.Area KAMIL_AREA=Native950BossAreas.rect(2847,3746,2880,3780,0),SUMMIT=Native950BossAreas.rect(2815,3800,2858,3820,1);
    final Map<Player,Run> runs=new IdentityHashMap<>();
    static WorldTile t(int x,int y,int z){return new WorldTile(x,y,z);}
    final class Run{final Object channel;long cold,slip;Kamil kamil;final Block[]blocks=new Block[2];final NPC[]parents=new NPC[2];Native950QDesertSmoke.Arrival returnTrip;Run(Player p){channel=p.getRealChannel();cold=Native950QuestNpcs.tick()+17;slip=Native950QuestNpcs.tick()+5;}}
    Native950QDesertIce(Native950QDesertTreasure q){super(q,11,4);}
    int diamondId(){return 4671;}boolean validState(int s){return s>=0&&s<=12||s==15;}
    public int[]npcIds(){return new int[]{1932,1933,1934,1935,1936,1937,1938,1939,1940,1941,1942,1913,1943,1944,1945,1946,1947,1948,1949,1950,DUNSTAN};}
    public int[]objectIds(){return new int[]{5043,5044,6440,6447,6455,6456,6461,6462};}
    public int[]itemIds(){int[]out=Arrays.copyOf(SWEETS,SWEETS.length+3);out[SWEETS.length]=BOOTS;out[SWEETS.length+1]=IRON;out[SWEETS.length+2]=SPIKES;return out;}
    public List<Native950QuestSpawns.Spawn>spawns(){return Arrays.asList(Native950QuestSpawns.at(1934,2835,3740,0).shownTo((p,n)->state(p)==0),Native950QuestSpawns.at(1933,2835,3740,0).shownTo((p,n)->state(p)>0));}
    private static boolean sweet(int id){for(int x:SWEETS)if(id==x)return true;return false;}
    private static boolean child(NPC n){return n!=null&&(n.getId()==1932||n.getId()==1933||n.getId()==1934)&&n.getPlane()==0&&n.withinDistance(CHILD_TILE,4);}
    private static boolean dunstan(NPC n){return Native950QuestReach.npcIn(n,DUNSTAN,0,2920,3544,2934,3559);}
    private Run run(Player p){Run r=runs.get(p);if(r!=null&&r.channel!=p.getRealChannel()){clear(p);r=null;}if(r==null){r=new Run(p);runs.put(p,r);}return r;}
    private int parent(Player p,NPC n){Run r=runs.get(p);if(r==null||r.channel!=p.getRealChannel()||Native950QuestNpcs.owner(n)!=p)return -1;for(int i=0;i<2;i++)if(r.parents[i]==n&&Native950QuestKills.find(p,this,7+i)==n)return i;return -1;}
    private int block(Player p,NPC n){Run r=runs.get(p);if(r==null)return -1;for(int i=0;i<2;i++)if(r.blocks[i]!=null&&r.blocks[i].n==n&&r.blocks[i].valid())return i;return -1;}
    public boolean handlesNpc(Player p,NPC n,int op){return ready(p)&&(op==1&&(child(n)||dunstan(n)||parent(p,n)>=0||block(p,n)>=0)||op==2&&block(p,n)>=0);}
    public void interactNpc(Player p,NPC n,int op){if(!handlesNpc(p,n,op)||!Native950QuestReach.nearNpc(p,n))return;int b=block(p,n);if(b>=0){if(op==2){String refusal=Native950World.getInstance().nativeCombat().attack(p,n);if(refusal!=null)p.sendMessage(refusal);}else p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(box("A thick layer of ice covers this troll. You must shatter it."),END),()->ready(p)&&block(p,n)>=0&&Native950QuestReach.nearNpc(p,n)));return;}
        final int s=state(p);final Object ch=p.getRealChannel(),ctl=p.getControlerManager().getControler();
        p.getDialogueManager().startDialogue(new Native950QuestScript(()->{
            if(dunstan(n))return steps(say(DUNSTAN,"Bring me climbing boots and an iron bar, and I can fit spikes for the icy path."),menu("Fit climbing boot spikes?",labels("Yes.","Not now."),steps(perform(()->boots(p,n)),END),steps(END)));
            if(parent(p,n)>=0){if(s==11)return steps(say(n.getId(),"We're both free! Our son has the diamond. Let's get out of this terrible place."),perform(()->returnHome(p,n)),END);return steps(say(n.getId(),"Thank you! Please free my partner as well."),END);}
            if(s==0)return steps(say(1934,"Waaaaaaa!"),box("Perhaps some sweet food would cheer him up."),END);
            if(s==1)return steps(say(1933,"The bad man froze my mommy and daddy! Rescue them and you can have the diamond. Do we have a deal?"),menu("Rescue the troll's parents?",labels("Yes.","No."),steps(perform(()->state(p,2)),END),steps(END)));
            if(s==12)return steps(say(1933,"Mommy! Daddy! You're free! Here is the diamond. Thank you!"),perform(()->diamond(p,n)),END);
            if(s==15)return steps(say(1933,"Thanks for saving my parents!"),perform(()->reclaimDiamond(p,()->child(n)&&Native950QuestReach.nearNpc(p,n))),END);
            return steps(say(1933,"Please bring my mommy and daddy back!"),END);
        },()->ready(p)&&state(p)==s&&p.getRealChannel()==ch&&p.getControlerManager().getControler()==ctl&&Native950QuestReach.nearNpc(p,n)&&(child(n)||dunstan(n)||parent(p,n)>=0)));
    }
    public boolean acceptsItemOnNpc(Player p,NPC n,int id){return ready(p)&&(child(n)&&sweet(id)||dunstan(n)&&(id==BOOTS||id==IRON));}
    public void useItemOnNpc(Player p,NPC n,int slot,int id){if(!acceptsItemOnNpc(p,n,id)||!Native950QuestReach.nearNpc(p,n))return;Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id)return;
        if(dunstan(n)){boots(p,n);return;}if(state(p)!=0){p.sendMessage("The little troll is no longer crying.");return;}Native950QuestExchange.exchangeSlot(p,slot,id,new Item[0],()->q.word(p),()->ready(p)&&state(p)==0&&child(n)&&Native950QuestReach.nearNpc(p,n)&&p.getInventory().getItem(slot)==item,()->state(p,1));
    }
    private void boots(Player p,NPC n){if(!ready(p)||!dunstan(n)||!Native950QuestReach.nearNpc(p,n))return;if(Native950QuestRegistry.status(p,Native950QDeathPlateau.KEY)!=2){p.sendMessage("Complete Death Plateau before asking Dunstan to alter your climbing boots.");return;}if(!exchange(p,new Item[]{new Item(BOOTS),new Item(IRON)},new Item[]{new Item(SPIKES)},state(p),()->dunstan(n)&&Native950QuestReach.nearNpc(p,n)))p.sendMessage("Bring climbing boots and an iron bar, and make room for the spiked boots.");}
    private void diamond(Player p,NPC n){if(state(p)==12&&!exchange(p,new Item[0],new Item[]{new Item(diamondId())},15,()->child(n)&&Native950QuestReach.nearNpc(p,n)))p.sendMessage("Make room in your backpack for the ice diamond.");}
    private static boolean ice(WorldTile p){return p!=null&&p.getX()>=2815&&p.getX()<=2880&&p.getY()>=3715&&p.getY()<=3820&&p.getPlane()<=2&&(p.getX()>=2839||p.getY()>=3746);}
    private static boolean wornBoots(Player p){return p.getEquipment().getItem(Equipment.SLOT_FEET)!=null&&p.getEquipment().getItem(Equipment.SLOT_FEET).getId()==SPIKES;}
    private boolean object(WorldObject o){if(o==null)return false;int id=o.getId();if(id==5043||id==5044)return o.getX()==2838&&(o.getY()==3736||o.getY()==3739)&&o.getPlane()==0;if(id==6440)return o.matches(t(2868,3718,0));if(id==6447)return o.matches(t(2872,3719,0));if(id==6455)return (o.getX()==2837||o.getX()==2838)&&o.getY()==3804&&(o.getPlane()==0||o.getPlane()==1);if(id==6456)return o.getX()==2852&&(o.getY()==3809||o.getY()==3810)&&o.getPlane()==2;return (id==6461||id==6462)&&o.getX()==2853&&(o.getY()==3808||o.getY()==3810)&&o.getPlane()==1;}
    public boolean acceptsObject(Player p,WorldObject o,int op){return op==1&&object(o);}
    public boolean matches(WorldObject o,int id,Player p){if(o==null||o.getId()!=6440||!object(o))return false;int count=Math.max(0,Math.min(5,state(p)-2));return id==(count==0?6446:count==1?6445:count==2?6444:count==3?6443:count==4?6442:6441);}
    public void useObject(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op)||!Native950QuestReach.beside(p,o))return;int s=state(p),id=o.getId();if(!q.valid(p)||q.stage(p)<Native950QDesertTreasure.MIRRORS||s<2){p.sendMessage("The bars are frozen tightly shut. Speak to the crying troll child first.");return;}
        if(id==5043||id==5044){p.setNextWorldTile(t(p.getX()<2839?2840:2836,3738,0));return;}
        if(id==6440){if(s<7){p.sendMessage("The entrance is covered in too much ice to get through.");return;}p.setNextWorldTile(t(2873,3720,0));return;}if(id==6447){p.setNextWorldTile(t(2867,3719,0));return;}
        if(s<8){p.sendMessage("An evil presence blocks your way. You must defeat Kamil.");return;}
        if(id==6455){if(!wornBoots(p)){p.sendMessage("You need to wear spiked boots to climb this icy slope.");return;}p.setNextWorldTile(t(2838,3805,2));return;}
        if(id==6456){p.setNextWorldTile(t(2855,3809,1));return;}
        p.setNextWorldTile(t(p.getX()>2853?2852:2855,3809,1));
    }
    public void publish(Player p){int s=state(p);Native950QuestBase.writeBit(p,9502,Math.max(0,Math.min(5,s-2)));Native950QuestBase.writeBit(p,9504,s>=8&&s<=11&&(s&1)!=0||s>=12?1:0);Native950QuestBase.writeBit(p,9505,s>=10?1:0);Native950QuestBase.writeBit(p,9506,s==0?0:s==1?1:s<=7?2:s<=11?3:s==12?4:5);}
    // Existing Wiki world-5-7 placements: authenticate the actual respawn home before granting combat or quest credit.
    static final int[][] TROLL_HOMES={{1938,2849,3735,0},{1937,2850,3732,0},{1936,2852,3735,0},{1940,2853,3728,0},{1938,2853,3731,0},{1941,2854,3725,0},{1936,2855,3729,0},{1942,2855,3735,0},{1939,2856,3728,0},{1940,2856,3732,0},{1937,2857,3726,0},{1942,2858,3730,0},{1938,2859,3728,0},{1936,2861,3725,0},{1939,2862,3722,0},{1941,2862,3728,0},{1941,2862,3731,0},{1940,2863,3720,0},{1939,2864,3723,0},{1942,2865,3726,0},{1937,2865,3729,0}};
    static boolean pathTroll(NPC n){if(n==null||!n.isNative950()||Native950QuestNpcs.owned(n)||!World.containsNPC(n)||n.hasFinished())return false;WorldTile home=n.getRespawnTile();for(int[] row:TROLL_HOMES)if(n.getId()==row[0]&&home.matches(t(row[1],row[2],row[3])))return true;return false;}
    public int populateRegion(int region){Native950MeleeCombat combat=Native950World.getInstance().nativeCombat();for(NPC n:World.getNPCs())if(n!=null&&n.getRegionId()==region&&pathTroll(n)&&!combat.supports(n))combat.register(n,Native950QDesertCombat.profile(n.getId(),10500,60,60,50));return 0;}
    public void onNpcDeath(Player p,NPC n){if(!ready(p)||state(p)<2||state(p)>6||!Native950QDesertCombat.here(p)||!pathTroll(n)||!n.isDead()||n.getPlane()!=0||!n.withinDistance(t(2856,3728,0),20)||n.getMostDamageReceivedSourcePlayer()!=p||!n.getReceivedDamage().containsKey(p)||!Native950QuestKills.creditOnce(this,p,n))return;state(p,state(p)+1);p.sendMessage("A chunk of ice falls away from the cave entrance...");}
    private void returnHome(Player p,NPC n){if(!ready(p)||state(p)!=11||parent(p,n)<0||!Native950QuestReach.nearNpc(p,n))return;Run r=run(p);state(p,12);p.setNextWorldTile(t(2835,3739,0));r.returnTrip=new Native950QDesertSmoke.Arrival(p,t(2835,3739,0));}
    public void playerTick(Player p){if(!Native950QDesertCombat.here(p)){if(p.isDead()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())clear(p);return;}Run r=runs.get(p);if(r!=null&&r.channel!=p.getRealChannel()){clear(p);r=null;}if(!q.valid(p))return;int s=state(p);
        if(r!=null&&r.returnTrip!=null&&!r.returnTrip.waiting(p)){Native950QDesertSmoke.Arrival a=r.returnTrip;r.returnTrip=null;if(a.reached(p)&&s==12&&ready(p)){if(exchange(p,new Item[0],new Item[]{new Item(diamondId())},15,()->a.reached(p)))p.sendMessage("The troll child gives you the ice diamond. His family is safe.");else p.sendMessage("Make room, then ask the troll child for the ice diamond.");s=state(p);}}
        if(!ice(p)){if(r!=null){clearActors(p,r);}return;}if(s<2)return;if(r==null)r=run(p);
        if(s==7&&KAMIL_AREA.contains(p)&&r.kamil==null){r.kamil=new Kamil(p,r);if(!r.kamil.spawn())r.kamil=null;else{p.sendMessage("You can feel an evil presence nearby...");r.kamil.n.setNextForceTalk(new ForceTalk("Sallamakar Ro!"));}}
        if(r.kamil!=null&&(!r.kamil.valid()&&!r.kamil.completed||r.kamil.completed&&!World.containsNPC(r.kamil.n))){r.kamil.retire();r.kamil=null;}
        if(s>=8&&s<=11&&SUMMIT.contains(p))for(int i=0;i<2;i++){boolean freed=((s-8)&(1<<i))!=0;if(freed){if(r.parents[i]==null||!World.containsNPC(r.parents[i]))r.parents[i]=Native950QuestNpcs.summon(p,Native950QuestKills.tag(this,7+i),i==0?1948:1950,PARENTS[i],null,0,128);}else if(r.blocks[i]==null||!r.blocks[i].valid()){if(r.blocks[i]!=null)r.blocks[i].retire();r.blocks[i]=new Block(p,r,i);if(!r.blocks[i].spawn(false))r.blocks[i]=null;}}
        long now=Native950QuestNpcs.tick();if(!Native950ArchaeologyRelics.endurance(p)){p.setRunEnergy(0);if(p.getRun())p.setRun(false);}
        if(now>=r.cold){r.cold=now+17;if(p.getDialogueManager().getDialogue()==null){int damage=Math.min(20,Math.max(0,p.getHitpoints()-1));if(damage>0)p.applyHit(new Hit(p,damage,Hit.HitLook.REGULAR_DAMAGE));}if(Native950QDesertCombat.here(p)&&ice(p)){Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)-100);for(int i=0;i<Skills.SKILL_COUNT;i++)if(i!=Skills.HITPOINTS&&i!=Skills.PRAYER)p.getSkills().set(i,Math.max(0,p.getSkills().getLevel(i)-1));}}
        if(p.getPlane()==2&&now>=r.slip){r.slip=now+5;int level=p.getSkills().getLevel(Skills.AGILITY);boolean safe=level>=99||Native950SkillcapePerks.agility(p);if(!wornBoots(p)){p.sendMessage("You cannot keep your footing without spiked boots.");p.setNextWorldTile(t(2838,3803,0));}else if(!safe&&Native950BossRandom.live().between(0,9999)>=(int)(10000*Native950AgilityFailure.chartSuccess(level,128,255))){p.applyHit(new Hit(p,20,Hit.HitLook.REGULAR_DAMAGE));p.sendMessage("You slip on the icy path.");}else if(p.hasWalkSteps())p.getSkills().addXp(Skills.AGILITY,0.5);}
    }
    private void clearActors(Player p,Run r){if(r.kamil!=null){r.kamil.retire();r.kamil=null;}for(int i=0;i<2;i++){if(r.blocks[i]!=null){r.blocks[i].retire();r.blocks[i]=null;}Native950QuestKills.retire(p,this,7+i);r.parents[i]=null;}}
    private void clear(Player p){Run r=runs.remove(p);if(r!=null)clearActors(p,r);}public void onLogout(Player p){clear(p);}public void onPlayerDeath(Player p){clear(p);}
    static java.util.function.BooleanSupplier kamilPhase(Native950QDesertIce b,Player p,Run r){return ()->b.runs.get(p)==r&&b.state(p)==7;}
    static java.util.function.BooleanSupplier blockPhase(Native950QDesertIce b,Player p,Run r,int i){return ()->b.runs.get(p)==r&&b.state(p)>=8&&b.state(p)<=11&&((b.state(p)-8)&(1<<i))==0;}
    final class Kamil extends Native950QDesertCombat.Actor{final Run run;long freeze;
        Kamil(Player p,Run r){super(Native950QDesertIce.this,p,4,1913,KAMIL_TILE,26250,64,64,KAMIL_AREA,kamilPhase(Native950QDesertIce.this,p,r));run=r;}
        public void incoming(Native950BossFight f,Native950BossFight.Incoming h){super.incoming(f,h);if(h.style()==Native950CombatStyles.MAGIC&&(h.kind()==Native950BossFight.Kind.BASIC||h.kind()==Native950BossFight.Kind.ABILITY||h.kind()==Native950BossFight.Kind.DOT)&&(h.spell()==null||h.spell().element!=Native950Magic.FIRE))h.setLifePoints(0);}
        public boolean tick(Native950BossFight f){if(!valid()||f.now()<f.nextAttackTick())return false;f.setNextAttack(4);if(f.now()>=freeze&&(!f.inMelee(p)||f.random().chance(.5))){freeze=f.now()+12;Native950BossFight.Result hit=f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Kamil ice").range(50,50).build());if(hit.applied()&&!hit.missed()&&valid()){f.bind(p,4);f.stun(p,4);}if(!p.withinDistance(n,5)){WorldTile to=t(p.getX()+1,p.getY(),p.getPlane());if(KAMIL_AREA.contains(to)&&World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1))f.teleport(to);}}else if(f.inMelee(p))f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Kamil melee").lifePoints((landing,random)->random.unit()*907.2).build());return false;}
        void committedDeath(){state(p,8);Native950QuestGroundItems.spawnPrivate(p,3026,1,new WorldTile(n));Native950QuestGroundItems.spawnPrivate(p,1897,2,new WorldTile(n));p.sendMessage("Kamil is defeated. The troll's parents must be further up the ice path.");}
    }
    static Native950NpcCombatProfile blockProfile(int id){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(id);return new Native950NpcCombatProfile(id,n.size,30,100,0,40,0,4,6,100000,-1,-1,-1,0,0,n.name,false,false,false,0,628,0,2,4,new int[]{90,70,60,50},Native950CombatStyles.MAGIC,1,false,true,Native950CombatStyles.MAGIC,641,0);}
    final class Block extends Native950QDesertCombat.Actor{final int index;
        Block(Player p,Run r,int i){super(Native950QDesertIce.this,p,5+i,i==0?1944:1946,PARENTS[i],blockProfile(i==0?1944:1946),SUMMIT,blockPhase(Native950QDesertIce.this,p,r,i));index=i;}
        public boolean aggressive(Native950BossFight f){return false;}public boolean tick(Native950BossFight f){return false;}public boolean move(Native950BossFight f){return true;}
        void committedDeath(){state(p,8+((state(p)-8)|(1<<index)));p.sendMessage(index==0?"You free the troll father.":"You free the troll mother.");}
    }
}
