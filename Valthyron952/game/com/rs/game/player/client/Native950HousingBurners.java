package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.tasks.*;import com.rs.utils.Utils;
/** Post-rework burner items. Conservative documented130-second burn; no fabricated random timer. */
public final class Native950HousingBurners {
 public static final long BURN_MILLIS=130000L;
 private Native950HousingBurners(){}
 public static boolean burner(int item){return item==62285||item==62287||item==62289;}
 public static int objectId(Native950HousingState s,Native950HousingState.Furniture f){Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);if(d==null)return -1;if(Native950HousingTeleports.attunable(f.itemId))return d.objectId+Native950HousingTeleports.variant(s,f);return burner(f.itemId)&&s.counter("burner_"+f.id)>Utils.currentTimeMillis()?d.objectId+3:d.objectId;}
 public static boolean matches(Native950HousingCatalog.Furniture d,int loc){return d!=null&&(loc==d.objectId||burner(d.itemId)&&loc==d.objectId+3||Native950HousingTeleports.matches(d,loc));}
 public static int bonus(Native950HousingState s,int plane,long now){int count=0;for(Native950HousingState.Furniture f:s.furniture())if(f.z==plane&&burner(f.itemId)&&s.counter("burner_"+f.id)>now&&++count==2)break;return Math.min(2,count)*50;}
 public static int bonus(Player p,Player owner,int plane){if(prayerCape(p))return 100;return bonus(Native950HousingState.get(owner),plane,Utils.currentTimeMillis());}
 private static boolean prayerCape(Player p){if(p.getSkills().getLevelForXp(Skills.PRAYER)<99)return false;switch(p.getEquipment().getCapeId()){case 9759:case 9760:case 34560:case 34562:case 34254:case 34255:case 34561:case 34563:return true;default:return false;}}
 public static boolean light(Player p,Player owner,WorldObject o,Native950HousingState.Furniture f){if(!burner(f.itemId))return false;if(p!=owner){p.sendMessage("The house owner must supply this burner's marrentill.");return true;}if(!Native950HousingFurniture.ready(p,owner,o,f.id))return true;Native950HousingTravel.verify();
  if(!p.getInventory().containsItem(590,1)&&!Native950Toolbelt.has(p,590)){p.sendMessage("You need a tinderbox in your backpack or tool belt.");return true;}
  if(!p.getInventory().containsItem(251,1)){p.sendMessage("You need one clean marrentill to light this burner.");return true;}
  Native950HousingState s=Native950HousingState.get(owner),next=s;long until=Utils.currentTimeMillis()+BURN_MILLIS;
  // Removed and expired entries must not accumulate against the bounded save counter budget.
  for(String key:s.counters().keySet())if(key.startsWith("burner_")){int id=Integer.parseInt(key.substring(7));if(s.furniture(id)==null||s.counter(key)<=Utils.currentTimeMillis())next=next.withCounter(key,0);}
  try{next=next.withCounter("burner_"+f.id,until);}catch(IllegalArgumentException full){p.sendMessage("There are too many active house services. Let another burner finish first.");return true;}
  if(!Native950Housing.commit(owner,s,next,new Item[]{new Item(251,1)},Native950HousingFurniture.NONE,false))return true;
  final int placement=f.id,loc=Native950HousingCatalog.furniture(f.itemId).objectId;final Native950Instances.Instance instance=Native950Instances.of(owner);final WorldTile tile=new WorldTile(o);final int rot=o.getRotation(),type=o.getType();
  World.spawnObject(new WorldObject(loc+3,type,rot,tile));p.setNextFaceWorldTile(o);p.sendMessage("You light the incense burner. It adds50 percentage points to altar experience, up to two burners.");
  WorldTasksManager.schedule(new WorldTask(){public void run(){if(Native950Instances.of(owner)!=instance||instance==null||instance.released())return;Native950HousingState state=Native950HousingState.get(owner);Native950HousingState.Furniture current=state.furniture(placement);if(current==null||state.counter("burner_"+placement)!=until)return;WorldObject actual=World.getObjectWithType(tile,type);if(actual!=null&&actual.getId()==loc+3&&actual.getRotation()==rot)World.spawnObject(new WorldObject(loc,type,rot,tile));}},217);
  return true;
 }
}
