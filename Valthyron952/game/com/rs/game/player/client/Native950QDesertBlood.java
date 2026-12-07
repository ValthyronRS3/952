package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Blood diamond: authentic pot ingredients, private Dessous and the final bargain with Malak. */
final class Native950QDesertBlood extends Native950QDesertBranch {
    static final int MALAK=1920,RUANTUN=1916,PRIEST=216,TOMB=6437,SILVER=2355,GARLIC=1550,MORTAR=233,SPICE=2007,POWDER=4668;
    static final Native950BossAreas.Area GRAVE=Native950BossAreas.rect(3550,3385,3582,3420,0);
    final Map<Player,Dessous> fights=new IdentityHashMap<>();
    Native950QDesertBlood(Native950QDesertTreasure q){super(q,7,4);}
    int diamondId(){return 4670;}
    boolean validState(int s){return s==0||s==1||s==2||s==15;}
    public int[] npcIds(){return new int[]{MALAK,RUANTUN,PRIEST,1914,1915};}
    public int[] objectIds(){return new int[]{TOMB,6438};}
    public int[] itemIds(){return new int[]{SILVER,GARLIC,MORTAR,SPICE,POWDER,4658,4659,4660,4661,4662,4663,4664,4665,4666,4667};}
    public List<Native950QuestSpawns.Spawn> spawns(){return Arrays.asList(Native950QuestSpawns.at(PRIEST,2851,3349,0));}
    private boolean person(NPC n){return Native950QuestReach.npcIn(n,MALAK,0,3490,3470,3505,3485)||Native950QuestReach.npcIn(n,RUANTUN,0,3105,9683,3119,9697)||Native950QuestReach.npcIn(n,PRIEST,0,2840,3340,2863,3359);}
    public boolean handlesNpc(Player p,NPC n,int op){return op==1&&person(n)&&ready(p);}
    public boolean acceptsItemOnNpc(Player p,NPC n,int id){return person(n)&&ready(p)&&(n.getId()==RUANTUN&&id==SILVER||n.getId()==MALAK&&(id==4658||id==4659)||n.getId()==PRIEST&&(id==4658||id==4660));}
    public void useItemOnNpc(Player p,NPC n,int slot,int id){Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id||!Native950QuestReach.nearNpc(p,n))return;transact(p,n,slot,item);}
    public void interactNpc(Player p,NPC n,int op){
        if(!handlesNpc(p,n,op)||!Native950QuestReach.nearNpc(p,n))return;final int s=state(p);final Object ch=p.getRealChannel(),ctl=p.getControlerManager().getControler();
        p.getDialogueManager().startDialogue(new Native950QuestScript(()->{
            if(n.getId()==MALAK){
                if(s==0)return steps(say(MALAK,"Dessous guards the diamond you seek. Remove him, and you may take it."),menu("A life for a diamond?",labels("I will kill Dessous.","Not now."),steps(perform(()->state(p,1)),END),steps(END)));
                if(s==2)return steps(say(MALAK,"So Dessous is dead. Here, take your precious diamond. Our deal is complete."),perform(()->reward(p,n)),END);
                if(s==15)return steps(say(MALAK,"Be thankful I have let you live, human."),perform(()->reclaimDiamond(p,()->person(n)&&Native950QuestReach.nearNpc(p,n))),END);
                int slot=find(p,4659,4658);if(slot>=0){Item item=p.getInventory().getItem(slot);return steps(say(MALAK,"Fresh blood? I know exactly where to find that."),perform(()->transact(p,n,slot,item)),END);}
                return steps(say(MALAK,"Take silver to Ruantun in Draynor's sewers. Have the pot blessed on Entrana. I will fill it with blood. Add crushed garlic and spice, then pour it on Dessous' tomb."),END);
            }
            if(s!=1)return steps(say(n.getId(),"I have nothing more to offer you."),END);
            int slot=n.getId()==RUANTUN?find(p,SILVER):find(p,4658,4660);if(slot<0)return steps(say(n.getId(),n.getId()==RUANTUN?"Bring me a silver bar, and I shall make your sacrificial pot.":"Bring me the silver pot, and I will bless it."),END);
            Item item=p.getInventory().getItem(slot);return steps(say(n.getId(),n.getId()==RUANTUN?"I know the vessel you need. Put it to good use.":"I shall bless this pot for you."),perform(()->transact(p,n,slot,item)),END);
        },()->ready(p)&&state(p)==s&&p.getRealChannel()==ch&&p.getControlerManager().getControler()==ctl&&person(n)&&Native950QuestReach.nearNpc(p,n)));
    }
    private void transact(Player p,NPC n,int slot,Item item){if(!ready(p)||state(p)!=1||!person(n)||!Native950QuestReach.nearNpc(p,n)||p.getInventory().getItem(slot)!=item)return;int id=item.getId(),out=-1;
        if(n.getId()==RUANTUN&&id==SILVER)out=4658;else if(n.getId()==PRIEST&&(id==4658||id==4660))out=id+1;else if(n.getId()==MALAK&&(id==4658||id==4659)){if(p.getHitpoints()<=5){p.sendMessage("You are too weak to give any blood just now.");return;}out=id+2;}
        if(out<0)return;final boolean blood=n.getId()==MALAK;
        if(Native950QuestExchange.exchangeSlot(p,slot,id,new Item[]{new Item(out)},()->q.word(p),()->ready(p)&&state(p)==1&&person(n)&&Native950QuestReach.nearNpc(p,n)&&p.getInventory().getItem(slot)==item&&(!blood||p.getHitpoints()>5),()->{if(blood){p.setHitpoints(p.getHitpoints()-5);p.getNextHits().add(new Hit(n,5,Hit.HitLook.REGULAR_DAMAGE));p.addHitBars();}}))p.sendMessage(blood?"Malak cuts you and pours some of your blood into the pot.":n.getId()==PRIEST?"The priest blesses your silver pot.":"Ruantun makes you a silver ritual pot.");
    }
    private void reward(Player p,NPC n){if(!ready(p)||state(p)!=2||!person(n)||!Native950QuestReach.nearNpc(p,n))return;int pots=p.getInventory().getAmountOf(4659);Item[]take=pots==0?new Item[0]:new Item[]{new Item(4659,pots)};if(!exchange(p,take,new Item[]{new Item(diamondId())},15,()->person(n)&&Native950QuestReach.nearNpc(p,n)))p.sendMessage("Make room in your backpack for the blood diamond.");}
    private static int find(Player p,int...ids){for(int id:ids){int s=Native950QuestExchange.findOrdinary(p,id);if(s>=0)return s;}return -1;}
    private static boolean pot(int id){return id>=4660&&id<=4667;}
    public boolean handlesPair(Player p,int a,int b){return ready(p)&&state(p)==1&&(a==MORTAR&&b==GARLIC||b==MORTAR&&a==GARLIC||pot(a)&&(b==POWDER||b==SPICE||b==GARLIC)||pot(b)&&(a==POWDER||a==SPICE||a==GARLIC));}
    public boolean combine(Player p,int sa,int a,int sb,int b){if(!handlesPair(p,a,b)||sa==sb)return false;Item ia=p.getInventory().getItem(sa),ib=p.getInventory().getItem(sb);if(ia==null||ib==null||ia.getId()!=a||ib.getId()!=b)return false;int out=-1;Item[]take;
        if(a==MORTAR||b==MORTAR){out=POWDER;take=new Item[]{new Item(GARLIC)};}else{int vessel=pot(a)?a:b,ingredient=pot(a)?b:a;if(ingredient==GARLIC){p.sendMessage("You need to crush the garlic before adding it to the pot.");return false;}int level=(vessel-4660)/2;
            if(ingredient==POWDER&&(level==0||level==2))out=vessel+(level==0?2:2);else if(ingredient==SPICE&&(level==0||level==1))out=vessel+(level==0?4:4);if(out<0||out>4667)return false;take=new Item[]{new Item(vessel),new Item(ingredient)};}
        final int made=out;return exchange(p,take,new Item[]{new Item(made)},1,()->p.getInventory().getItem(sa)==ia&&p.getInventory().getItem(sb)==ib&&ia.getId()==a&&ib.getId()==b);
    }
    private static boolean tomb(WorldObject o){return o!=null&&(o.getId()==TOMB||o.getId()==6438)&&o.getPlane()==0&&o.getX()==3568&&o.getY()==3401;}
    public boolean acceptsItemOnObject(Player p,WorldObject o,int id){return ready(p)&&state(p)==1&&tomb(o)&&pot(id);}
    public void useItemOnObject(Player p,WorldObject o,int slot,int id){if(!acceptsItemOnObject(p,o,id)||!Native950QuestReach.beside(p,o))return;Dessous prior=fights.get(p);if(prior!=null&&prior.valid()&&!prior.n.isDead()){p.sendMessage("Dessous is already here.");return;}if(prior!=null)prior.retire();Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id)return;
        boolean full=id==4666||id==4667;Dessous actor=full?new Dessous(p,id==4667):null;
        if(actor!=null){fights.put(p,actor);if(!actor.spawn(false)){fights.remove(p);p.sendMessage("Nothing stirs. Try again in a moment.");return;}}
        int empty=(id&1)==1?4659:4658;
        boolean committed=Native950QuestExchange.exchangeSlot(p,slot,id,new Item[]{new Item(empty)},()->q.word(p),()->ready(p)&&state(p)==1&&tomb(o)&&Native950QuestReach.beside(p,o)&&p.getInventory().getItem(slot)==item&&(actor==null||actor.valid()&&!actor.n.isDead()&&actor.f.lifePoints()==actor.f.maxLifePoints()),()->{if(actor!=null)actor.armed=true;});
        if(!committed){if(actor!=null){actor.retire();fights.remove(p);}return;}p.sendMessage("You pour the blood onto the tomb.");if(actor==null)p.sendMessage("Nothing happens.");else{actor.f.aggress(p);actor.n.setNextForceTalk(new ForceTalk("Who dares disturb my rest?"));}
    }
    public void playerTick(Player p){Dessous a=fights.get(p);if(a!=null&&(!a.valid()&&!a.completed||a.completed&&!World.containsNPC(a.n))){a.retire();fights.remove(p);}}
    public void onLogout(Player p){clear(p);}public void onPlayerDeath(Player p){clear(p);}
    private void clear(Player p){Dessous a=fights.remove(p);if(a!=null)a.retire();}
    static java.util.function.BooleanSupplier phase(Native950QDesertBlood b,Player p){return ()->b.state(p)==1;}
    final class Dessous extends Native950QDesertCombat.Actor {
        final boolean blessed;boolean armed;int teleports,swings;long teleportAt;
        Dessous(Player p,boolean blessed){super(Native950QDesertBlood.this,p,2,blessed?1914:1915,new WorldTile(3565,3401,0),26250,60,60,GRAVE,phase(Native950QDesertBlood.this,p));this.blessed=blessed;}
        boolean combatReady(){return armed;}
        public boolean tick(Native950BossFight f){if(!valid()||!armed)return false;if(!p.withinDistance(n,6)&&f.now()>=teleportAt){teleportAt=f.now()+12;if(++teleports>=3){n.setNextForceTalk(new ForceTalk("I grow bored of toying with you."));closed=true;return false;}WorldTile near=new WorldTile(p.getX()+1,p.getY(),p.getPlane());if(GRAVE.contains(near)&&World.isFloorFree(near.getPlane(),near.getX(),near.getY(),1))f.teleport(near);}
            if(f.now()<f.nextAttackTick())return false;boolean bomb=Native950CombatPrayer.protecting(p,Native950CombatStyles.MELEE)||!f.inMelee(p)||++swings%4==0;f.setNextAttack(4);
            if(bomb){n.setNextForceTalk(new ForceTalk("Hssssssssssss"));f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Dessous blood bomb magic").range(0,432).build());if(valid()&&!p.isDead())f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.RANGED).name("Dessous blood bomb ranged").range(0,432).build());}else f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Dessous melee").range(0,864).build());return false;
        }
        public int lethal(Native950BossFight f,Native950BossFight.Incoming h){if(!valid()||!armed||h.source()!=p)return 10;if(blessed)return 0;n.setNextForceTalk(new ForceTalk("You will never defeat me!"));return f.maxLifePoints();}
        void committedDeath(){if(!blessed)throw new IllegalStateException("Unblessed Dessous cannot die");state(p,2);p.sendMessage("Dessous is dead, but he had no diamond. Return to Malak.");}
    }
}
