package com.rs.game.player.client;
import com.rs.cache.loaders.*;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.item.floor.FloorItem;import com.rs.game.npc.NPC;import com.rs.game.player.*;
import java.util.*;import java.util.function.DoubleSupplier;
import static com.rs.game.player.client.Native950QuestScript.*;
import static com.rs.game.player.client.Native950QDesertTreasure.*;

/** Rasolo's three-lock chest and both genuine forms of Damis. */
final class Native950QDesertShadow extends Native950QDesertBranch {
 static final int RASOLO=1972,CROSS=4674,RING=4657,CHEST=6448;
 static final WorldTile RASOLO_HOME=t(2535,3432,0),DAMIS_HOME=t(2738,5088,0);
 static final Native950BossAreas.Area DUNGEON=Native950BossAreas.rect(2624,5056,2751,5119,0),CHAMBER=Native950BossAreas.rect(2725,5075,2751,5119,0);
 static DoubleSupplier rolls=Math::random;
 final Map<Player,Picking> picks=new IdentityHashMap<>();final Map<Player,Damis> actors=new IdentityHashMap<>();
 Native950QDesertShadow(Native950QDesertTreasure q){super(q,18,4);}
 @Override int diamondId(){return SHADOW;}@Override boolean validState(int s){return s>=0&&s<=4||s==15;}
 @Override public int[] npcIds(){return new int[]{RASOLO,1974,1975};}
 @Override public int[] objectIds(){return new int[]{CHEST,6560,6561,32015};}
 @Override public int[] itemIds(){return new int[]{CROSS,RING,SHADOW,1523,11682,42617};}
 static boolean rasolo(NPC n){return n!=null&&n.getId()==RASOLO&&n.getPlane()==0&&n.withinDistance(RASOLO_HOME,8);}
 boolean close(Player p,NPC n){return ready(p)&&rasolo(n)&&Native950QuestReach.nearNpc(p,n);}
 @Override public boolean handlesNpc(Player p,NPC n,int op){return op==1&&rasolo(n)&&ready(p);}
 @Override public void interactNpc(Player p,NPC n,int op){if(!handlesNpc(p,n,op)||!close(p,n))return;p.getDialogueManager().startDialogue(new Native950QuestScript(()->talk(p,n),()->close(p,n)));}
 List<Step> talk(Player p,NPC n){int s=state(p);
  if(s==0)return steps(say(RASOLO,"A dungeon lies close by, hidden from ordinary sight. Recover the gilded cross stolen by desert bandits, and I will give you a ring that reveals it."),menu("Recover the cross?",labels("I will find it.","Not now."),steps(act(()->{exchange(p,new Item[0],new Item[0],1,()->close(p,n));return steps(END);})),steps(END)));
  if(s==1||s==2)return steps(say(RASOLO,"The gilded cross is in a secure chest at the desert Bandit Camp."),act(()->{if(Native950QuestExchange.ordinaryHeld(p,CROSS,1))exchange(p,new Item[]{new Item(CROSS)},new Item[]{new Item(RING)},3,()->close(p,n)&&state(p)<=2);return steps(END);}));
  return steps(say(RASOLO,"Wear the ring of visibility to find the ladder in the fenced field to the east. Damis guards the shadow diamond."),act(()->{if(!Native950QuestExchange.owns(p,RING))Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(RING)},()->q.word(p),()->close(p,n)&&state(p)>=3&&!Native950QuestExchange.owns(p,RING),()->{});return steps(END);}));
 }
 static boolean ring(Player p){Item i=p.getEquipment().getItems().get(Equipment.SLOT_RING);return i!=null&&i.getId()==RING;}
 @Override public void publish(Player p){if(q.valid(p))Native950QuestBase.writeBit(p,9517,ring(p)?1:0);}
 static boolean chest(WorldObject o){return Native950QTrollStrongholdRoute.at(o,CHEST,3169,2967,0);}
 static boolean entrance(WorldObject o){return o!=null&&(o.getId()==6560||o.getId()==6561)&&o.getX()==2547&&o.getY()==3421&&o.getPlane()==0;}
 static boolean exit(WorldObject o){return Native950QTrollStrongholdRoute.at(o,32015,2629,5072,0);}
 @Override public boolean matches(WorldObject o,int clicked,Player p){return entrance(o)&&q.valid(p)&&state(p)>=3&&ring(p)&&clicked==6561;}
 @Override public boolean acceptsObject(Player p,WorldObject o,int op){return op==1&&(chest(o)||entrance(o)||exit(o));}
 @Override public void useObject(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op)||!q.valid(p)||!Native950QuestReach.beside(p,o))return;
  if(exit(o)){Native950QTrollStrongholdRoute.move(p,t(2547,3422,0));return;}
  if(entrance(o)){if(state(p)<3||!ring(p)){p.sendMessage("You cannot see an entrance here without Rasolo's ring.");return;}Native950QTrollStrongholdRoute.move(p,t(2629,5073,0));return;}
  p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(menu("Pick the secure chest's locks?",labels("Yes.","No."),steps(act(()->{begin(p,o,-1,0);return steps(END);})),steps(END))),()->ready(p)&&Native950QuestReach.beside(p,o)));
 }
 @Override public boolean acceptsItemOnObject(Player p,WorldObject o,int id){return chest(o)&&(id==1523||id==11682||id==42617);}
 @Override public void useItemOnObject(Player p,WorldObject o,int slot,int id){if(acceptsItemOnObject(p,o,id))begin(p,o,slot,id);}
 static int tool(Player p){if(Native950Toolbelt.has(p,42617)||Native950QuestExchange.ordinaryHeld(p,42617,1))return 42617;if(Native950QuestExchange.ordinaryHeld(p,11682,1))return 11682;if(Native950QuestExchange.ordinaryHeld(p,1523,1))return 1523;return 0;}
 void begin(Player p,WorldObject o,int slot,int id){if(!ready(p)||!chest(o)||!Native950QuestReach.beside(p,o)||state(p)<1||state(p)>2||Native950QuestExchange.owns(p,CROSS)||p.getSkills().getLevelForXp(Skills.THIEVING)<53)return;
  if(slot>=0){Item i=p.getInventory().getItem(slot);if(i==null||i.getId()!=id||!Native950QuestExchange.ordinary(i))return;}else{id=tool(p);slot=id==42617&&Native950Toolbelt.has(p,id)?-1:Native950QuestExchange.findOrdinary(p,id);}
  if(id==0){p.sendMessage("You need a lockpick to open this chest.");return;}picks.put(p,new Picking(p,o,id,slot));p.sendMessage("You begin picking the first of three locks.");
 }
 final class Picking {
  final Player p;final WorldObject chest;final WorldTile origin;final Object channel,controller;final long word;final int id,slot;final Item item;int locks;long due;
  Picking(Player p,WorldObject o,int id,int slot){this.p=p;chest=o;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();word=q.word(p);this.id=id;this.slot=slot;item=slot<0?null:p.getInventory().getItem(slot);due=Native950QuestNpcs.tick()+2;}
  boolean valid(){return ready(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&q.word(p)==word&&p.matches(origin)&&Native950QuestReach.beside(p,chest)&&!Native950QuestExchange.owns(p,CROSS)&&(slot<0?Native950Toolbelt.has(p,id):p.getInventory().getItem(slot)==item&&Native950QuestExchange.ordinary(item)&&item.getId()==id);}
  void tick(){if(!valid()){picks.remove(p);return;}if(Native950QuestNpcs.tick()<due)return;double boost=id==42617?7.0:3.0;int chance=Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.THIEVING),52,128,boost);
   if(rolls.getAsDouble()*10000>=chance){picks.remove(p);Item[] take=id==42617?new Item[0]:new Item[]{new Item(id)};Native950QuestExchange.exchange(p,take,new Item[0],()->q.word(p),this::valid,()->{p.sendMessage("The lock resists. You trigger a trap and all three locks reset."+(id==42617?"":" Your lockpick breaks."));p.applyHit(new Hit(null,2+(rolls.getAsDouble()<0.5?0:1),Hit.HitLook.REGULAR_DAMAGE));if(rolls.getAsDouble()<0.5)p.getPoison().makePoisoned(12+(int)(rolls.getAsDouble()*14));});return;}
   if(++locks<3){due=Native950QuestNpcs.tick()+2;p.sendMessage("You open lock "+locks+". You start working on the next lock.");return;}
   picks.remove(p);if(exchange(p,new Item[0],new Item[]{new Item(CROSS)},2,this::valid)){p.getSkills().addXp(Skills.THIEVING,150);p.sendMessage("You open all three locks and retrieve the gilded cross.");}else p.sendMessage("Make room for the gilded cross, then try the locks again.");
  }
 }
 static java.util.function.BooleanSupplier phase(Native950QDesertShadow b,Player p,int form){return ()->b.state(p)==(form==0?3:4);}
 final class Damis extends Native950QDesertCombat.Actor {
  final int form;
  Damis(Player p,int form){super(Native950QDesertShadow.this,p,form,1974+form,DAMIS_HOME,form==0?26250:29050,62,62,DUNGEON,phase(Native950QDesertShadow.this,p,form));this.form=form;}
  @Override public boolean tick(Native950BossFight f){if(!valid())return false;if(form==1&&f.target()==p)Native950BossPlayer.drainPrayer(p,20);return true;}
  @Override void committedDeath(){if(form==0){state(p,4);return;}WorldTile tile=new WorldTile(n);if(!Native950QDesertTrace.died(p,tile)){p.sendMessage("Your character cannot record the shadow diamond right now. Return to face Damis again.");return;}state(p,15);Native950QuestGroundItems.ensurePrivate(p,SHADOW,tile);}
 }
 @Override public void playerTick(Player p){Picking pick=picks.get(p);if(pick!=null)pick.tick();if(q.valid(p)&&p.getVarsManager().getBitValue(9517)!=(ring(p)?1:0))publish(p);
  Damis old=actors.get(p);if(old!=null&&!old.valid()){if(!old.completed)old.retire();actors.remove(p);}
  if(!ready(p)||!Native950QDesertCombat.here(p)||!DUNGEON.contains(p))return;
  if(finished(p)){WorldTile tile=Native950QDesertTrace.shadowDeath(p,this);if(tile!=null&&!q.installed(p,SHADOW)&&p.withinDistance(tile,32))Native950QuestGroundItems.ensurePrivate(p,SHADOW,tile);return;}
  int s=state(p);if((s==3||s==4)&&CHAMBER.contains(p)&&!actors.containsKey(p)){Damis d=new Damis(p,s==3?0:1);actors.put(p,d);if(!d.spawn())actors.remove(p);}
 }
 @Override public boolean canTake(Player p,FloorItem i){if(i.getId()!=SHADOW)return true;WorldTile tile=Native950QDesertTrace.shadowDeath(p,this);return tile!=null&&i.hasOwner()&&p.getUsername().equalsIgnoreCase(i.getOwner())&&i.getTile().matches(tile)&&!q.installed(p,SHADOW)&&!Native950QuestExchange.owns(p,SHADOW);}
 @Override public String attackRefusal(Player p,NPC n){if(n.getId()!=1974&&n.getId()!=1975)return null;Damis d=actors.get(p);return d!=null&&d.n==n&&d.valid()?null:"That is not your opponent.";}
 @Override public void onLogout(Player p){clear(p);}@Override public void onPlayerDeath(Player p){clear(p);}
 void clear(Player p){picks.remove(p);Damis d=actors.remove(p);if(d!=null)d.retire();}
 @Override public void verifyCacheBindings(){if(!"Damis".equals(NPCDefinitions.getNPCDefinitions(1974).name)||!"Damis".equals(NPCDefinitions.getNPCDefinitions(1975).name)||!"Rasolo".equals(NPCDefinitions.getNPCDefinitions(RASOLO).name)||!"Ring of visibility".equals(ItemDefinitions.getItemDefinitions(RING).name))throw new IllegalStateException("Changed shadow branch actors");}
}
