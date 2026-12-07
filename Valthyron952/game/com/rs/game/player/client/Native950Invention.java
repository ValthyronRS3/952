package com.rs.game.player.client;
import com.google.gson.Gson;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.game.player.actions.Action;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData;import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData.Component;
import java.io.*;import java.util.*;
/** Original910 ordinary disassembly tables and Manufacture param contracts through native950 transactions. */
public final class Native950Invention {
 public static final int MATERIAL_SLOTS=128;public static final int JUNK_SLOT=82;private static final String STATE="native950.invention.materials";
 /** Wiki Divine charge lists 14 energies; struct32945 only carries10, so the remaining four ship pinned. */
 static final int ENERGY_STRUCT=32945;
 /** Magic enum 6740 rows (param 2793): Analyse / Disassemble - item-targeted Invention abilities, not combat spells. */
 public static final int ANALYSE_STRUCT=32942, DISASSEMBLE_STRUCT=32943;
 public static boolean isAbility(int structure){return structure==ANALYSE_STRUCT||structure==DISASSEMBLE_STRUCT;}
 public static String abilityName(int structure){return structure==ANALYSE_STRUCT?"Analyse":structure==DISASSEMBLE_STRUCT?"Disassemble":null;}
 /** Magic-HUD / action-bar selection onto a backpack item (wiki Analyse / Disassemble abilities). */
 public static boolean castOnItem(Player p,int structure,int slot,int itemId,Native950ProductionMenu menu){
  if(!isAbility(structure)||p==null)return false;
  String why=requirement(p);if(why!=null){p.sendMessage(why);return true;}
  if(p.getSkills().getLevel(Skills.INVENTION)<1){p.sendMessage("You need Invention level 1 to use "+abilityName(structure)+".");return true;}
  if(structure==ANALYSE_STRUCT){
   Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=itemId){p.sendMessage("That item has changed.");return true;}
   analyse(p,itemId);return true;
  }
  disassembleSelected(p,slot,itemId,menu);return true;
 }
 /** Wiki Disassemble: two ticks per batch (3,000 sets an hour). ActionManager spends one extra tick
  * decrementing its own delay, so an action returning n repeats every n+1 ticks: subtract one. */
 static final int DISASSEMBLE_TICKS=2;
 private static final int[] STATIONS={100873,100874,100875,100876,125056,125057,133383,133384};
 private static final Map<Integer,Row> ROWS=new LinkedHashMap<>();private static Object recipeStore;private static List<Recipe> recipes;private static List<Spec> specs;private static Item[] energies;
 static final class Row {int itemId;String name;ItemDisassembleData data;}
 /** One declared row of invention-manufacture-950.tsv; decode() must reproduce every number from the cache. */
 static final class Spec {final int product,level,quantity,secondaryParam,blueprintId,ticks;final double inventionXp,secondaryXp;final String name;
  Spec(String[] c){product=Integer.parseInt(c[0]);level=Integer.parseInt(c[1]);quantity=Integer.parseInt(c[2]);inventionXp=Double.parseDouble(c[3]);secondaryParam=Integer.parseInt(c[4]);secondaryXp=Double.parseDouble(c[5]);blueprintId=Integer.parseInt(c[6]);ticks=Integer.parseInt(c[7]);name=c[8];}
 }
 /** Param-space skill ids are not engine Skills ids; confirmed against the wiki recipe infoboxes. */
 static int engineSkill(int param){switch(param){case 4:return Skills.MAGIC;case 7:return Skills.PRAYER;case 11:return Skills.CRAFTING;case 14:return Skills.SMITHING;case 26:return Skills.DIVINATION;case 27:return Skills.INVENTION;case 28:return Skills.ARCHAEOLOGY;default:return -1;}}
 static synchronized List<Spec> specs(){if(specs!=null)return specs;List<Spec> out=new ArrayList<>();Set<Integer> seen=new HashSet<>();
  try(BufferedReader in=new BufferedReader(Native950InventionPins.reader("invention-manufacture-950.tsv"))){for(String line=in.readLine();line!=null;line=in.readLine()){if(line.isEmpty()||line.charAt(0)=='#')continue;String[] c=line.split("\t");if(c.length!=9)throw new IllegalStateException("Malformed manufacture row: "+line);Spec s=new Spec(c);if(!seen.add(s.product))throw new IllegalStateException("Duplicate manufacture product "+s.product);if(s.level<1||s.level>120||s.quantity<1||s.quantity>1000||!(s.inventionXp>0)||s.ticks<2||s.ticks>5||s.blueprintId<0)throw new IllegalStateException("Invalid manufacture row: "+line);out.add(s);}}catch(IOException e){throw new IllegalStateException(e);}
  specs=Collections.unmodifiableList(out);return specs;}
 static synchronized Item[] extraEnergies(){if(energies!=null)return energies;List<Item> out=new ArrayList<>();
  try(BufferedReader in=new BufferedReader(Native950InventionPins.reader("invention-energies-950.tsv"))){for(String line=in.readLine();line!=null;line=in.readLine()){if(line.isEmpty()||line.charAt(0)=='#')continue;String[] c=line.split("\t");if(c.length!=3)throw new IllegalStateException("Malformed energy row: "+line);out.add(new Item(Integer.parseInt(c[0]),Integer.parseInt(c[1])));}}catch(IOException e){throw new IllegalStateException(e);}
  energies=out.toArray(new Item[0]);return energies;}
 public static int[] materials(Player p){Object v=p.getTemporaryAttributtes().get(STATE);if(!(v instanceof int[])){v=new int[MATERIAL_SLOTS];p.getTemporaryAttributtes().put(STATE,v);}return ((int[])v).clone();}
 public static void restoreMaterials(Player p,int[] values){if(values==null){p.getTemporaryAttributtes().put(STATE,new int[MATERIAL_SLOTS]);return;}if(values.length!=MATERIAL_SLOTS)throw new IllegalArgumentException("Invention material slots");for(int n:values)if(n<0)throw new IllegalArgumentException("Negative components");p.getTemporaryAttributtes().put(STATE,values.clone());}
 private static synchronized void load(){if(!ROWS.isEmpty())return;try(Reader r=Native950InventionAssets.reader("invention-disassembly-950.json")){for(Row row:new Gson().fromJson(r,Row[].class))if(validData(row.data))ROWS.put(row.itemId,row);}catch(IOException e){throw new IllegalStateException(e);}}
 static boolean validData(ItemDisassembleData d){if(d==null||d.getRequiredQuantity()<1||d.getRequiredQuantity()>10000||d.getMaterialCount()<1||d.getMaterialCount()>1000||!Double.isFinite(d.getXp())||d.getXp()<0||!Double.isFinite(d.getJunkChance())||d.getJunkChance()<0||d.getJunkChance()>100||d.getComponents()==null||d.getComponents().length==0)return false;for(Component c:d.getComponents())if(c==null||c.getId()<0||c.getId()>=MATERIAL_SLOTS||c.getAmount()<1||c.getAmount()>1000||!Double.isFinite(c.getChance())||c.getChance()<=0)return false;return true;}
 public static ItemDisassembleData disassembly(int id){load();id=baseItem(id);
  // Current wiki data first (Native950InventionDisassembly); the 910 table remains the fallback.
  if(id>0&&Cache.STORE!=null){ItemDisassembleData wiki=Native950InventionDisassembly.data(id,ItemDefinitions.getItemDefinitions(id).name);if(wiki!=null&&validData(wiki))return wiki;}
  Row row=ROWS.get(id);if(row==null||!Native950InventionAssets.item(id)||!row.name.equals(ItemDefinitions.getItemDefinitions(id).name))return null;
  for(Component c:row.data.getComponents()){String name=materialName(c.getId());if(!c.getName().equalsIgnoreCase(name))return null;}return row.data;
 }
 /** Resolve ordinary notes using current950 template links; never bind/lend/shard aliases. */
 static int baseItem(int id){
  if(Cache.STORE==null||!Cache.isFlatReadOnly())return id;
  ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.lendTemplateId!=-1||d.bindTemplateId!=-1||d.shardTemplateId!=-1)return -1;
  if(d.certTemplateId==-1)return id;
  ItemDefinitions base=Native950CacheItems.definition(d.certId);
  return base!=null&&base.certTemplateId==-1&&base.lendTemplateId==-1&&base.bindTemplateId==-1&&base.shardTemplateId==-1&&base.certId==id?d.certId:-1;
 }
 public static List<Native950ProductionMenu.Choice> pouchChoices(Player p){
  List<Native950ProductionMenu.Choice> out=new ArrayList<>();String why=requirement(p);if(why!=null){p.sendMessage(why);return out;}
  out.add(new Native950ProductionMenu.Choice("View stored components",()->showMaterials(p)));
  Set<Integer> seen=new HashSet<>();for(int slot=0;slot<28;slot++){
   Item item=p.getInventory().getItem(slot);if(!ordinary(item)||!seen.add(item.getId())||disassembly(item.getId())==null)continue;
   final int id=item.getId();out.add(new Native950ProductionMenu.Choice("Disassemble "+Native950Production.name(id),n->startDisassemble(p,null,id,n)));
   out.add(new Native950ProductionMenu.Choice("Analyse "+Native950Production.name(id),()->analyse(p,id)));
  }return out;
 }
 public static void analyse(Player p,int id){
  int lesson=Native950InventionTutorial.junkIndex(id);if(lesson>=0){StringJoiner names=new StringJoiner(", ");int[] gains=Native950InventionTutorial.GAINS[lesson];for(int i=0;i<gains.length;i+=2)names.add(materialName(gains[i])+" x"+gains[i+1]);p.sendMessage("Doc\'s tutorial parts yield "+names.toString()+".");return;}
  ItemDisassembleData d=disassembly(id);if(d==null){p.sendMessage("That item has no verified disassembly data yet.");return;}
  p.sendMessage(Native950Production.name(id)+": consumes "+d.getRequiredQuantity()+" per action; "+d.getMaterialCount()+" material rolls; "+d.getJunkChance()+"% base junk chance; "+String.format(java.util.Locale.ROOT,"%.2f",Native950InventionResearch.effectiveJunk(d.getJunkChance(),Native950InventionResearch.tier(p)))+"% after research.");
  StringJoiner specials=new StringJoiner(", "),names=new StringJoiner(", ");List<Component> weighted=new ArrayList<>();
  for(Component c:d.getComponents())if(c.getChance()>=1)specials.add(materialName(c.getId())+" x"+c.getAmount()+" (always)");else weighted.add(c);
  Collections.sort(weighted,new Comparator<Component>(){public int compare(Component a,Component b){return Double.compare(b.getChance(),a.getChance());}});
  for(Component c:weighted)names.add(materialName(c.getId())+" ("+label(c.getChance())+")");
  if(specials.length()>0)p.sendMessage("Special materials: "+specials.toString()+".");
  p.sendMessage("Possible materials: "+(names.length()>0?names.toString():"none")+".");
 }
 /** Analyse wording: rarely under5%, sometimes5-20%, often above20% (wiki Disassemble#Analyse ability). */
 static String label(double chance){double pct=chance*100;return pct>20?"often":pct>=5?"sometimes":"rarely";}
 /** Wiki Disassemble: ordinary inventory drops begin up to60 batches; augmented items keep their explicit warning. */
 public static boolean disassembleSelected(Player p,int slot,int id,Native950ProductionMenu menu){
  if(p==null||slot<0||slot>=28||!disassemblyReady(p))return false;
  Item selected=p.getInventory().getItem(slot);if(selected==null||selected.getId()!=id)return false;
  if(Native950InventionTutorial.junkIndex(id)>=0){Native950InventionTutorial.disassemble(p,id,slot);return true;}
  if(Native950InventionAugmented.augmented(selected)){Native950InventionDisassembleUi.open(p,slot,id);return true;}
  if(Native950InventionAugmented.gizmoItem(selected)){
   List<Native950ProductionMenu.Choice> choices=disassemblyChoices(p,slot,id);
   if(menu!=null&&!choices.isEmpty())menu.openChoices("Disassemble item",choices);return true;
  }
  if(!ordinary(selected)){p.sendMessage("That item's stored state prevents ordinary disassembly.");return true;}
  String why=requirement(p);if(why!=null){p.sendMessage(why);return true;}
  if(disassembly(id)==null){p.sendMessage("That item has no verified disassembly data yet.");return true;}
  startDisassemble(p,null,id,60);return true;
 }
 public static List<Native950ProductionMenu.Choice> disassemblyChoices(Player p,int slot,int id){
  List<Native950ProductionMenu.Choice> out=new ArrayList<>();Item selected=p.getInventory().getItem(slot);
  if(Native950InventionAugmented.augmented(selected)&&selected.getId()==id){String why=requirement(p);if(why!=null){p.sendMessage(why);return out;}return Native950InventionAugmented.disassemblyChoices(p,slot,id);}
  if(Native950InventionAugmented.gizmoItem(selected)&&selected.getId()==id){String why=requirement(p);if(why!=null){p.sendMessage(why);return out;}return Native950InventionAugmented.gizmoChoices(p,slot,id);}
  if(!ordinary(selected)||selected.getId()!=id){p.sendMessage("The selected item has changed.");return out;}
  String why=requirement(p);if(why!=null){p.sendMessage(why);return out;}
  if(disassembly(id)==null){p.sendMessage("That item has no verified disassembly data yet.");return out;}
  analyse(p,id);
  // Opening a quantity prompt is non-destructive. Keep the selected instance until confirmation.
  out.add(new Native950ProductionMenu.Choice("Disassemble "+Native950Production.name(id),n->{
   if(p.getInventory().getItem(slot)!=selected){p.sendMessage("The selected item has changed. Drag it again.");return;}
   startDisassemble(p,null,id,n);
  }));return out;
 }
 public static String materialName(int slot){if(Cache.STORE==null||!Native950InventionAssets.pin("enum",10742))return "material "+slot;ClientScriptMap map=ClientScriptMap.getMap(10742);if(slot<0||slot>=map.getSize())return "material "+slot;int data=map.getIntValue(slot);return Native950InventionAssets.pin("invention",data)?InventionDefinitions.getMaterialName(slot):"material "+slot;}
 public static boolean isStation(WorldObject o){if(o==null||!(Native950InventionAssets.pin("object",o.getId())||Native950InventionPins.pin("object",o.getId())))return false;for(int id:STATIONS)if(id==o.getId())return o.getDefinitions().loaded&&o.getDefinitions().transforms==null&&"Inventor's workbench".equals(o.getDefinitions().name);return false;}
 public static boolean accepts(WorldObject o,int op){if(!isStation(o)||op<1||op>5)return false;String label=o.getDefinitions().options[op-1];return "Manufacture".equals(label)||"Discover".equals(label);}
 static boolean reach(Player p,WorldObject o){return disassemblyReady(p)&&!p.isUnderCombat()&&isStation(o)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);}
 public static String requirement(Player p){String why=baseRequirement(p);return why==null?Native950InventionTutorial.access(p):why;}
 public static String baseRequirement(Player p){for(int skill:new int[]{Skills.CRAFTING,Skills.DIVINATION,Skills.SMITHING})if(p.getSkills().getLevelForXp(skill)<80)return "You need level 80 "+Skills.SKILL_NAME[skill]+" to use Invention.";return null;}
 public static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o){List<Native950ProductionMenu.Choice> out=new ArrayList<>();if(!reach(p,o))return out;String why=requirement(p);if(why!=null){p.sendMessage(why);return out;}
  out.add(new Native950ProductionMenu.Choice("View stored components",()->showMaterials(p)));
  out.add(Native950InventionResearch.nextChoice(p,o));
  out.add(new Native950ProductionMenu.Choice("Discover a blueprint",()->Native950InventionDiscovery.openList(p,o)));
  Set<Integer> seen=new HashSet<>();for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item==null||!ordinary(item)||!seen.add(item.getId())||disassembly(item.getId())==null)continue;final int id=item.getId();out.add(new Native950ProductionMenu.Choice("Disassemble "+Native950Production.name(id),n->startDisassemble(p,o,id,n)));}
  // Retail only lists what the player has discovered; the level gate is still enforced by the refusal.
  for(Recipe r:recipes())if(Native950InventionDiscovery.discoveredId(p,r.blueprintId)&&Native950InventionGizmoBag.mayManufacture(p,r.product)&&(r.product!=Native950InventionMechanisedSiphon.ID||!Native950InventionMechanisedSiphon.owned(p)))out.add(new Native950ProductionMenu.Choice("Manufacture "+Native950Production.name(r.product)+" (level "+r.level+")",n->startManufacture(p,o,r,n)));return out;
 }
 /** Acceptance helper: has this player discovered the blueprint with that DB column-0 id? */
 public static boolean discoveredForTest(Player p,int blueprintId){return Native950InventionDiscovery.discoveredId(p,blueprintId);}
 public static void showMaterials(Player p){
  // BIG8P2 invention: the retail Materials screen (1709) whenever a live session can show it.
  if(Native950InventionScreens.live(p)&&Native950InventionScreens.centralFree(p)){Native950InventionInfoUi.openMaterials(p);return;}
  int[] stock=materials(p);boolean any=false;for(int i=0;i<stock.length;i++)if(stock[i]>0){p.sendMessage(materialName(i)+": "+stock[i]);any=true;}if(!any)p.sendMessage("Your component pouch is empty. Drag an ordinary item onto the lightbulb in your backpack, or choose Disassemble from this menu.");}
 private static boolean ordinary(Item i){return i!=null&&i.getAttributes()==null&&i.getCharges()==0&&i.getInventionData()==null;}
 static int[] roll(ItemDisassembleData data,Random random){return roll(data,random,0);}
 static int[] roll(ItemDisassembleData data,Random random,int researchTier){return roll(data,random,researchTier,false,false);}
 /** masterCape: uncommon/rare weights x1.2 rolled out of the new total (wiki Disassemble#Invention master cape); noJunk: augmented level 4+. */
 static int[] roll(ItemDisassembleData data,Random random,int researchTier,boolean masterCape,boolean noJunk){return roll(null,data,random,researchTier,masterCape,noJunk);}
 static int[] roll(Player p,ItemDisassembleData data,Random random,int researchTier,boolean masterCape,boolean noJunk){double junk=noJunk||p!=null&&Native950LeagueRelics.perkfectionNoJunk(p)?0:Native950InventionResearch.effectiveJunk(data.getJunkChance(),researchTier);int[] earned=new int[MATERIAL_SLOTS];List<Component> randoms=new ArrayList<>();double weight=0;
  for(Component c:data.getComponents())if(c.getChance()>=1)earned[c.getId()]=Math.addExact(earned[c.getId()],c.getAmount());else{randoms.add(c);weight+=c.getChance()*(masterCape&&Native950InventionDisassembly.boosted(c.getId())?1.2:1);}
  for(int i=0;i<data.getMaterialCount();i++){if(random.nextDouble()*100<junk||randoms.isEmpty()){earned[JUNK_SLOT]++;continue;}double point=random.nextDouble()*weight;Component chosen=randoms.get(randoms.size()-1);for(Component c:randoms){point-=c.getChance()*(masterCape&&Native950InventionDisassembly.boosted(c.getId())?1.2:1);if(point<0){chosen=c;break;}}earned[chosen.getId()]++;}return scaleDisassemblyMaterials(p,earned);}
 static int[] scaleDisassemblyMaterials(Player p,int[] earned){int mult=Native950LeagueRelics.disassembleMaterialMultiplier(p);if(mult<=1||earned==null)return earned;int[] out=earned.clone();for(int i=0;i<out.length;i++)if(out[i]>0)out[i]=(int)Math.min(Integer.MAX_VALUE,(long)out[i]*mult);return out;}
 static boolean canAdd(int[] stock,int[] add){if(stock.length!=MATERIAL_SLOTS||add.length!=MATERIAL_SLOTS)return false;for(int i=0;i<stock.length;i++)if(stock[i]<0||add[i]<0||(long)stock[i]+add[i]>Integer.MAX_VALUE)return false;return true;}
 public static boolean startDisassemble(Player p,WorldObject o,int id,int amount){if(Native950InventionTutorial.junkIndex(id)>=0)return Native950InventionTutorial.disassemble(p,id);if(Native950InventionTutorial.active(p)){p.sendMessage("Disassemble the parts Doc gave you for this lesson.");return false;}ItemDisassembleData d=disassembly(id);if(p==null||d==null||amount<1||amount>10000||!disassemblyReady(p))return false;return p.getActionManager().setAction(new DisassembleAction(o,id,d,Math.min(60,amount)));}
 static boolean disassemblyReady(Player p){return p!=null&&p.isNative950()&&!p.isLocked()&&!p.isDead()&&Native950Runecrafting.stationary(p)&&p.getNextWalkDirection()==-1&&!p.hasTeleported();}
 static int materialCap(int slot){return slot==JUNK_SLOT?2000000000:100000;}
 static int addCapped(int[] stock,int[] add){int lost=0;for(int i=0;i<stock.length;i++){long room=Math.max(0L,(long)materialCap(i)-stock[i]);int gain=(int)Math.min(room,add[i]);stock[i]+=gain;lost+=add[i]-gain;}return lost;}
 private static final class DisassembleAction extends Action {final WorldObject o;final int id;final ItemDisassembleData data;WorldTile origin;Object controller,channel;int remaining;boolean committing;DisassembleAction(WorldObject o,int id,ItemDisassembleData data,int n){this.o=o;this.id=id;this.data=data;remaining=n;}
  String refusal(Player p){if(!disassemblyReady(p))return "Stand still before disassembling items.";String why=requirement(p);if(why!=null)return why;
   // Wiki Disassemble#Limitations. Only the PvP-flagged Wilderness is detectable here; Daemonheim,
   // underwater, the Barrows crypt and Barbarian Assault have no ported area predicate yet.
   /* BIG8P2 invention: wiki restricted areas */ if(Native950InventionDisassembly.restricted(p))return "You can't disassemble items here.";for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item!=null&&item.getId()==id&&!ordinary(item))return "Charged or modified items cannot be disassembled in this first pass.";}if(!Native950Skilling.canExchange(p,new Item[]{new Item(id,data.getRequiredQuantity())},new Item[0]))return "You need "+data.getRequiredQuantity()+" ordinary "+Native950Production.name(id)+" per disassembly.";return null;}
  public boolean start(Player p){String why=refusal(p);if(why!=null){p.sendMessage(why);return false;}origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();setActionDelay(p,1);return true;}
  public boolean process(Player p){if(remaining<=0||p.getActionManager().getAction()!=this||origin==null||!origin.matches(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||p.isUnderCombat())return false;String why=refusal(p);if(why!=null)p.sendMessage(why);return why==null;}
  public int processWithDelay(Player p){if(committing||!process(p))return -1;Random random=new Random();int[] stock=materials(p),add=roll(p,data,random,Native950InventionResearch.tier(p),Native950InventionDisassembly.masterCape(p),false);Native950InventionDisassembly.rollSpecials(baseItem(id),random,add);
   committing=true;try{
    boolean consumed=Native950AchievementInvention.rareRelic(id)
      ?Native950AchievementInvention.consumeRareRelic(p,id,data.getRequiredQuantity(),()->process(p)&&Arrays.equals(stock,materials(p)))
      :Native950Skilling.exchange(p,new Item[]{new Item(id,data.getRequiredQuantity())},new Item[0]);
    if(!consumed)return -1;int lost=addCapped(stock,add);if(lost>0)p.sendMessage(lost+" materials were discarded because those components are at their storage cap.");restoreMaterials(p,stock);double xp=data.getXp()*Native950LeagueRelics.inventionXpMultiplier(p);p.getSkills().addXp(Skills.INVENTION,xp);Native950SkillingPets.experience(p,Skills.INVENTION,xp);p.setNextAnimation(new Animation(27997));remaining--;p.sendMessage("Disassembled "+data.getRequiredQuantity()+" x "+Native950Production.name(id)+".");return DISASSEMBLE_TICKS-1;
   }finally{committing=false;}}
  public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }
 public static final class Recipe {public final int product,quantity,level,ticks,blueprintId,secondarySkill;final int[] componentCosts;final Item[] inputs;final Item[] alternatives;final double inventionXp,secondaryXp;
  Recipe(int product,int quantity,int level,int ticks,int blueprintId,int[] costs,Item[] inputs,Item[] alternatives,double inv,int secondarySkill,double secondaryXp){this.product=product;this.quantity=quantity;this.level=level;this.ticks=ticks;this.blueprintId=blueprintId;componentCosts=costs;this.inputs=inputs;this.alternatives=alternatives;inventionXp=inv;this.secondarySkill=secondarySkill;this.secondaryXp=secondaryXp;}
 }
 public static synchronized List<Recipe> recipes(){if(Cache.STORE==null)return Collections.emptyList();if(recipeStore==Cache.STORE&&recipes!=null)return recipes;recipeStore=Cache.STORE;List<Recipe> out=new ArrayList<>();for(Spec s:specs()){Recipe r=decode(s);if(r!=null)out.add(r);}out.addAll(Native950InternalArmour.recipes());recipes=Collections.unmodifiableList(out);return recipes;}
 /** The TSV declares level/quantity/XP/ticks/blueprint; the cache must reproduce every one or the row is dropped. */
 private static Recipe decode(Spec s){int id=s.product;if(!Native950InventionPins.item(id)||!Native950InventionAssets.pin("enum",10742))return null;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d.getCSOpcode(2640,0)!=27||d.getCSOpcode(2696,0)!=27)return null;
  if(!s.name.equals(d.name)||d.getCSOpcode(2645,0)!=s.level||d.getCSOpcode(2653,1)!=s.quantity||d.getCSOpcode(5446,-1)!=s.ticks)return null;
  if(d.getCSOpcode(2697,-1)!=(int)Math.round(s.inventionXp*10)||d.getCSOpcode(2698,0)!=s.secondaryParam||d.getCSOpcode(2699,0)!=(int)Math.round(s.secondaryXp*10)||d.getCSOpcode(2700,0)!=0)return null;
  int blueprint=-1;for(int i=0;i<5;i++)if(d.getCSOpcode(2640+i,0)==63)blueprint=d.getCSOpcode(2645+i,0);
  if(blueprint!=s.blueprintId||Native950InventionBlueprints.byId(blueprint)==null)return null;
  int secondary=s.secondaryParam==0?-1:engineSkill(s.secondaryParam);if(s.secondaryParam!=0&&(secondary<0||!(s.secondaryXp>0)))return null;
  int[] costs=new int[MATERIAL_SLOTS];List<Item> inputs=new ArrayList<>(),alternatives=new ArrayList<>();for(int i=0;i<10;i++){int item=d.getCSOpcode(2655+i,0),amount=d.getCSOpcode(2665+i,0);if(item==0)continue;if(amount<1||amount>100000)return null;if(item==36365){int material=InventionDefinitions.getMaterialIndex(d.getCSOpcode(5456+i,-1));if(material<0||material>=MATERIAL_SLOTS||!Native950InventionAssets.pin("invention",ClientScriptMap.getMap(10742).getIntValue(material)))return null;costs[material]=Math.addExact(costs[material],amount);}else {if(!Native950InventionPins.item(item))return null;inputs.add(new Item(item,amount));}}
  int struct=d.getCSOpcode(2675,0);if(struct!=0){if(!Native950InventionPins.pin("struct",struct))return null;RS3GeneralRequirementMap map=RS3GeneralRequirementMap.getMap(struct);for(int i=0;i<10;i++){int item=map.getIntValue(2655+i),amount=map.getIntValue(2665+i);if(item>0&&amount>0&&Native950InventionPins.item(item))alternatives.add(new Item(item,amount));}if(alternatives.isEmpty())return null;
   if(struct==ENERGY_STRUCT)for(Item extra:extraEnergies())if(Native950InventionPins.item(extra.getId()))alternatives.add(extra);}
  return new Recipe(id,s.quantity,s.level,s.ticks,blueprint,costs,inputs.toArray(new Item[0]),alternatives.toArray(new Item[0]),s.inventionXp,secondary,s.secondaryXp);
 }
 /** Current Wiki manufacture restrictions; inactive and upgraded variants retain ownership. */
 static String ownershipRefusal(Player p,int product){
  if(!Native950InventionGizmoBag.mayManufacture(p,product))return "You may only own one gizmo bag. Carry the previous bag tier to upgrade it.";
  if(product==Native950InventionMechanisedSiphon.ID&&Native950InventionMechanisedSiphon.owned(p))return "You already own a mechanised siphon.";
  if(product==50161&&ownsAny(p,50161,50245))return "You already own an auto-screener v1.080.";
  if(product==31612&&ownsAny(p,Native950InventionSpringCleaner.CLEANERS))return "You already own a spring cleaner.";
  return null;
 }
 static boolean uniqueManufacture(int product){return Native950InventionGizmoBag.isBag(product)||product==Native950InventionMechanisedSiphon.ID||product==50161||product==31612;}
 private static boolean ownsAny(Player p,int...ids){
  for(int id:ids){if(p.getInventory().containsItem(id,1)||p.getBank().containsItem(id,1))return true;
   if(p.getEquipment()!=null)for(Item item:p.getEquipment().getItems().getItems())if(item!=null&&item.getId()==id&&item.getAmount()>0)return true;
  }return false;
 }
 public static boolean startManufacture(Player p,WorldObject o,Recipe r,int n){return p!=null&&r!=null&&recipes().contains(r)&&n>0&&n<=10000&&reach(p,o)&&p.getActionManager().setAction(new ManufactureAction(o,r,n));}
 private static final class ManufactureAction extends Action {final WorldObject o;final Recipe r;WorldTile origin;Object controller;io.netty.channel.Channel channel;int remaining;boolean committing;ManufactureAction(WorldObject o,Recipe r,int n){this.o=o;this.r=r;remaining=n;}
  Item[] ingredients(Player p){List<Item> in=new ArrayList<>(Arrays.asList(r.inputs));if(r.alternatives.length>0){Item chosen=null;for(Item i:r.alternatives)if(p.getInventory().containsItem(i.getId(),i.getAmount())){chosen=i;break;}if(chosen==null)return null;in.add(chosen);}return in.toArray(new Item[0]);}
  String refusal(Player p){if(!reach(p,o))return "Move beside the inventor's workbench first.";String why=requirement(p);if(why!=null)return why;
   why=Native950InventionTutorial.manufactureRefusal(p,r.product);if(why!=null)return why;
   why=ownershipRefusal(p,r.product);if(why!=null)return why;
   if(Native950InternalArmour.supported(r.product)&&!Native950InventionDiscovery.discoveredId(p,1))return "Discover the augmentor blueprint first.";
   if(!Native950InventionDiscovery.discoveredId(p,r.blueprintId))return "You have not discovered the blueprint for that yet.";
   if(p.getSkills().getLevel(Skills.INVENTION)<r.level)return "You need Invention level "+r.level+".";int[] stock=materials(p);for(int i=0;i<stock.length;i++)if(stock[i]<r.componentCosts[i])return "You need "+r.componentCosts[i]+" "+materialName(i)+" (stored: "+stock[i]+").";Item[] in=ingredients(p);if(in==null)return "You need suitable divine energy in your backpack.";if(!(in.length==0?Native950Skilling.containers(p).canReceiveItems(new Item[]{new Item(r.product,r.quantity)}):Native950Skilling.canExchange(p,in,new Item[]{new Item(r.product,r.quantity)})))return "You need the physical ingredients and backpack space for the product.";return null;}
  public boolean start(Player p){String why=refusal(p);if(why!=null){p.sendMessage(why);return false;}origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();setActionDelay(p,1);return true;}
  public boolean process(Player p){if(remaining<=0||p.getActionManager().getAction()!=this||origin==null||!origin.matches(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel())return false;String why=refusal(p);if(why!=null)p.sendMessage(why);return why==null;}
  public int processWithDelay(Player p){
   if(committing||!process(p))return -1;
   int[] stock=materials(p);Item[] in=ingredients(p);if(in==null)return -1;
   Map<Integer,Integer> needed=new LinkedHashMap<>();for(Item item:in)needed.merge(item.getId(),item.getAmount(),Math::addExact);
   List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
   for(Map.Entry<Integer,Integer> need:needed.entrySet()){
    int remaining=need.getValue();
    for(int slot=0;slot<28&&remaining>0;slot++){Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=need.getKey())continue;
     if(!ordinary(held))return -1;int take=Math.min(remaining,held.getAmount());slots.add(slot);ids.add(held.getId());amounts.add(take);remaining-=take;
    }if(remaining>0)return -1;
   }
   Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(
    slots.stream().mapToInt(Integer::intValue).toArray(),ids.stream().mapToInt(Integer::intValue).toArray(),
    amounts.stream().mapToInt(Integer::intValue).toArray(),new Item[]{Native950InternalArmour.product(r.product,r.quantity)});
   committing=true;
   try{
    for(Item item:in)if(!p.getControlerManager().canDeleteInventoryItem(item.getId(),item.getAmount()))return -1;
    if(!p.getControlerManager().canAddInventoryItem(r.product,r.quantity)||!process(p)||!Arrays.equals(stock,materials(p))||change.commit().moved==0)return -1;
    for(int i=0;i<stock.length;i++)stock[i]-=r.componentCosts[i];restoreMaterials(p,stock);
    // Cache experience is per output unit. Publish only after both item custody and components commit.
    Native950InventionTutorial.award(p,r.inventionXp*r.quantity);Native950InventionTutorial.manufactured(p,r.product);Native950SkillingPets.experience(p,Skills.INVENTION,r.inventionXp*r.quantity);
    if(r.secondarySkill>=0&&r.secondaryXp>0)p.getSkills().addXp(r.secondarySkill,r.secondaryXp*r.quantity);
    p.setNextAnimation(new Animation(27997));remaining--;return r.ticks-1;
   }finally{committing=false;}
  }
  public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }
 /** Public workshop near the Falador lodestone while guild entrance quest travel remains unported. */
 public static void populateRegion(int region){Native950InventionTutorial.populateRegion(region);if(region==11829)Native950Archaeology.place(region,100874,2970,3406);}
 public static void verifyCacheBindings(){Native950InventionResearch.verifyCacheBindings();Native950InventionBlueprints.verifyCacheBindings();load();if(ROWS.size()!=10844)throw new IllegalStateException("Disassembly table count changed");if(!Native950InventionAssets.pin("sequence",27997)||!Native950InventionAssets.pin("enum",10742)||!Native950InventionPins.pin("sequence",27997)||!Native950InventionPins.pin("enum",10742))throw new IllegalStateException("Invention assets changed");if(!"Junk".equalsIgnoreCase(materialName(JUNK_SLOT)))throw new IllegalStateException("Invention material index changed");for(int id:STATIONS)if(!isStation(new WorldObject(id,10,0,3217,3258,0)))throw new IllegalStateException("Invention station "+id);
  if(recipes().size()!=specs().size()+Native950InternalArmour.recipes().size())throw new IllegalStateException("Expected "+specs().size()+" manufacture recipes, got "+recipes().size());
  if(!Native950InventionPins.pin("struct",ENERGY_STRUCT))throw new IllegalStateException("Divine energy struct changed");
  if(extraEnergies().length!=4)throw new IllegalStateException("Divine energy table changed");for(Item e:extraEnergies())if(!Native950InventionPins.item(e.getId())||!ItemDefinitions.getItemDefinitions(e.getId()).name.endsWith("energy"))throw new IllegalStateException("Divine energy "+e.getId());
  for(int id:Native950InventionRefiner.ITEMS)if(!Native950InventionPins.item(id))throw new IllegalStateException("Junk refiner "+id);
  // The refiner's own cache row (level/XP/ticks/junk cost) is cache-only, so it is safe to assert at boot.
  // The gizmo board's910 perk-row check needs data/perkGenerationData.json and stays lazy (see reports/invention.md).
  Native950InventionRefiner.verifyCacheBindings();
  for(int id:Native950InventionGizmos.SHELLS)if(!Native950InventionPins.item(id))throw new IllegalStateException("Gizmo shell "+id);
  for(int id:Native950InventionGizmos.GIZMOS)if(!Native950InventionPins.item(id))throw new IllegalStateException("Gizmo "+id);
  if(disassembly(1513)==null||disassembly(1205)==null)throw new IllegalStateException("Ordinary disassembly changed");
  if(Native950InventionDisassembly.size()!=12423)throw new IllegalStateException("Wiki disassembly table changed");Native950InventionPerkData.verify();}
 public static List<Native950ItemCatalog.Entry> itemEntries(){Map<Integer,Native950ItemCatalog.Entry> entries=new LinkedHashMap<>();for(Recipe r:recipes()){entries.put(r.product,Native950InventionPins.itemEntry(r.product));for(Item i:r.inputs)entries.put(i.getId(),Native950InventionPins.itemEntry(i.getId()));for(Item i:r.alternatives)entries.put(i.getId(),Native950InventionPins.itemEntry(i.getId()));}
  for(int id:Native950InventionRefiner.ITEMS)entries.put(id,Native950InventionPins.itemEntry(id));for(int id:Native950InventionGizmos.GIZMOS)entries.put(id,Native950InventionPins.itemEntry(id));for(Native950ItemCatalog.Entry e:Native950InventionTutorial.itemEntries())entries.put(e.id,e);entries.values().removeIf(e->e==null);return new ArrayList<>(entries.values());}
}





