package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.game.player.dialogue.Dialogue;
import java.util.Arrays;
import java.util.function.BooleanSupplier;

/** Typed native Invention operations. All mutation uses selected slots and bounded item-state values. */
public final class Native950InventionItems {
 public static final int AUGMENTOR=36725;
 private Native950InventionItems(){}
 static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&Native950Invention.disassemblyReady(p)
   &&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
 /** Shared exact-source boundary for gizmo construction, augmentation and attachment. */
 static boolean exchange(Player p,int[] slots,int[] ids,int[] amounts,Item[] outputs,BooleanSupplier context){
  Native950Containers containers=Native950Skilling.containers(p);
  if(!ready(p)||containers==null||!containers.ownsInventory(p)||!context.getAsBoolean())return false;
  WorldTile origin=new WorldTile(p);Object controller=p.getControlerManager().getControler();
  Native950Containers.EquipmentChange change=containers.prepareItemExchange(slots,ids,amounts,outputs);
  if(change.result.moved==0)return false;
  for(int i=0;i<ids.length;i++)if(!p.getControlerManager().canDeleteInventoryItem(ids[i],amounts[i]))return false;
  for(Item output:outputs)if(!p.getControlerManager().canAddInventoryItem(output.getId(),output.getAmount()))return false;
  if(!ready(p)||!origin.matches(p)||controller!=p.getControlerManager().getControler()
    ||Native950Skilling.containers(p)!=containers||!context.getAsBoolean())return false;
  return change.commit().moved>0;
 }
 static Item gizmo(int id,Gizmo rolled){
  Item output=new Item(id,1);output.setInventionData(new InventionData(rolled));
  return Native950ItemState.copy(output);
 }
 /** Each direction is authored in this cache; legacy hardcoded augmentation fallbacks are never used. */
 public static int augmentedId(int baseId){
  ItemDefinitions base=Native950CacheItems.definition(baseId);
  if(base==null||base.noted||base.certTemplateId!=-1||base.lendTemplateId!=-1||base.bindTemplateId!=-1||base.shardTemplateId!=-1)return -1;
  int id=base.getCSOpcode(5551,0);ItemDefinitions target=id<=0?null:Native950CacheItems.definition(id);
  if(target==null||target.getCSOpcode(5525,0)!=baseId||target.getCSOpcode(5524,0)<1||target.getCSOpcode(5524,0)>5
    ||target.stackable!=2||(target.itemCategory!=base.itemCategory&&!Native950SmithingHammer.augmentationPair(baseId,id))||target.getEquipSlot()!=base.getEquipSlot()
    ||Native950EquipmentTypes.resolve(id)==null)return -1;
  return id;
 }
 /** BIG8P2 invention: the original an Invention record must name - param 5525 (augmentor), or a device's "(new)" item. */
 static int expectedOriginal(int id){int device=Native950InventionSkillDevices.newIdOf(id);if(device>0)return device;ItemDefinitions d=Native950CacheItems.definition(id);return d==null?0:d.getCSOpcode(5525,0);}
 public static int kind(int id){
  if(Native950InternalArmour.supported(id)){Native950InternalArmour.verify();return 2;}
  if(Native950InventionSkillDevices.deviceTool(id))return 3; // BIG8P2 invention: manufactured skilling devices are tools
  ItemDefinitions d=Native950CacheItems.definition(id);if(d==null)return 0;
  int original=d.getCSOpcode(5525,0),kind=d.getCSOpcode(5524,0);
  if(kind<1||kind>5||original<=0||augmentedId(original)!=id)return 0;
  // Wiki37160797: the 2026 dark-bow rebalance grants two weapon gizmos. The950
  // damage stats are current, but5524 still carries its former shieldbow type.
  return id==36609&&kind==4&&original==11235?1:kind;
 }
 static int installedKind(int equipmentId,Gizmo gizmo){
  if(gizmo==null)return 0;int saved=gizmo.getNativeGizmoKind(),kind=kind(equipmentId);
  return saved>0?saved:kind>=1&&kind<=3?kind:0;
 }
 /** Mixed equipment needs a persisted shell type; unknown old hybrid records fail closed. */
 static boolean validGizmos(Item item){
  if(item==null||item.getInventionData()==null)return false;
  Gizmo[] slots=item.getInventionData().getGizmos();int kind=kind(item.getId()),capacity=capacity(item.getId());
  if(kind==0||slots==null||slots.length!=2)return false;
  boolean weapon=false,armour=false;
  for(int i=0;i<slots.length;i++)if(slots[i]!=null){
   int shell=installedKind(item.getId(),slots[i]);if(i>=capacity||shell<1||shell>3)return false;
   if(kind<=3){if(shell!=kind)return false;}
   else {if(shell==3)return false;if(kind==4&&(shell==1&&weapon||shell==2&&armour))return false;}
   weapon|=shell==1;armour|=shell==2;
  }
  return true;
 }
 public static int gizmoKind(int id){
  for(int known:Native950InventionGizmos.GIZMOS)if(id==known){
   ItemDefinitions d=Native950CacheItems.definition(id);int kind=d==null?0:d.getCSOpcode(5553,0);
   return d!=null&&d.itemCategory==3759&&d.stackable==2&&kind>=1&&kind<=3?kind:0;
  }
  return 0;
 }
 public static boolean handlesUse(int sourceId,int targetId){return Native950InternalArmour.handlesUse(sourceId,targetId)||Native950InventionAugmented.device(sourceId)||Native950InventionAugmented.device(targetId)||Native950EquipmentSiphon.isSiphon(sourceId)||Native950EquipmentSiphon.isSiphon(targetId)||sourceId==Native950EquipmentSiphon.SIPHON||targetId==Native950EquipmentSiphon.SIPHON||sourceId==AUGMENTOR||targetId==AUGMENTOR||gizmoKind(sourceId)>0||gizmoKind(targetId)>0
  ||Native950InventionSpringCleaner.handlesUse(sourceId,targetId) // BIG8P2 invention: springs on the spring cleaner
  ||Native950InventionGizmoBag.handlesUse(sourceId,targetId)||Native950InventionMechanisedSiphon.handlesUse(sourceId,targetId) // BIG8P2 invention: gizmo bag, mechanised siphon
  ||Native950InventionSupportDevices.handlesUse(sourceId,targetId);} // BIG8P2 invention: enchanted / magic notepaper
 /** BIG8P2 invention: the option the router just matched, read once by inspect() (the router passes no option). */
 private static String matchedOption;
 public static boolean handlesItem(int id,String option){
  matchedOption=option;
  return gizmoKind(id)>0&&"Check perks".equalsIgnoreCase(option)||kind(id)>0&&"Check".equalsIgnoreCase(option)||Native950InventionBlueprintItems.handlesItem(id,option)
   ||Native950InventionSkillDevices.handlesConvert(id,option) // BIG8P2 invention: Convert an unused device back to (new)
   ||Native950InventionSpringCleaner.handlesItem(id,option) // BIG8P2 invention: spring cleaner Operate / Check charges / springs
   ||Native950InventionGizmoBag.handlesItem(id,option)||Native950InventionMechanisedSiphon.handlesItem(id,option)||Native950InventionCapacitor.handlesItem(id,option) // BIG8P2 invention: devices
   ||Native950InventionSupportDevices.handlesItem(id,option) // BIG8P2 invention: sanctifier, portable fairy ring, re-rooter
   ||Native950InventionBankStander.handlesItem(id,option) // BIG8P2 invention: B.A.N.K. Stander
   ||Native950InventionAccumulators.handlesItem(id,option); // BIG8P2 invention: accumulators
 }
 static String requirement(Player p,int original,int augmented){
  String why=Native950Invention.requirement(p);if(why!=null)return why;
  why=Native950InventionTutorial.augmentRefusal(p,original);if(why!=null)return why;
  Native950InventionBlueprints.verifyCacheBindings();
  ItemDefinitions base=Native950CacheItems.definition(original),target=Native950CacheItems.definition(augmented);
  int blueprint=base.getCSOpcode(5552,0);
  if(blueprint==0)blueprint=target.getEquipSlot()==4?70:target.getEquipSlot()==7?41:1;
  Native950InventionBlueprints.Blueprint research=Native950InventionBlueprints.byId(blueprint);
  if(research==null)return "This item's augmentation research is unavailable.";
  if(!Native950InventionDiscovery.discoveredId(p,1)||!Native950InventionDiscovery.discoveredId(p,blueprint))
   return "Discover "+research.name+" at an inventor's workbench first.";
  if(p.getSkills().getLevel(com.rs.game.player.Skills.INVENTION)<research.level)return "You need Invention level "+research.level+" to augment this item.";
  return null;
 }
 public static void use(Player p,int aSlot,int aId,int bSlot,int bId){
  if(Native950InternalArmour.handlesUse(aId,bId)){Native950InternalArmour.use(p,aSlot,aId,bSlot,bId);return;}
  if(Native950InventionSpringCleaner.handlesUse(aId,bId)){Native950InventionSpringCleaner.addSprings(p,Native950InventionSpringCleaner.isSpring(aId)?aId:bId,Integer.MAX_VALUE);return;} // BIG8P2 invention
  if(Native950InventionGizmoBag.handlesUse(aId,bId)){Native950InventionGizmoBag.deposit(p,Native950InventionGizmoBag.isBag(aId)?aId:bId,Native950InventionGizmoBag.isBag(aId)?bSlot:aSlot);return;} // BIG8P2 invention
  if(Native950InventionSupportDevices.handlesUse(aId,bId)){Native950InventionSupportDevices.use(p,aSlot,aId,bSlot,bId);return;} // BIG8P2 invention
  if(Native950InventionMechanisedSiphon.handlesUse(aId,bId)){Native950InventionMechanisedSiphon.add(p,aId==Native950InventionMechanisedSiphon.ID?bId:aId,Native950InventionMechanisedSiphon.MAX);return;} // BIG8P2 invention
  if(!ready(p)||aSlot<0||bSlot<0||aSlot>=28||bSlot>=28||aSlot==bSlot)return;
  if(Native950EquipmentSiphon.isSiphon(aId)||Native950EquipmentSiphon.isSiphon(bId)){Native950EquipmentSiphon.use(p,aSlot,aId,bSlot,bId);return;}
  if(Native950InventionAugmented.device(aId)||Native950InventionAugmented.device(bId)){Native950InventionAugmented.use(p,aSlot,aId,bSlot,bId);return;}
  Item a=p.getInventory().getItem(aSlot),b=p.getInventory().getItem(bSlot);
  if(a==null||b==null||a.getId()!=aId||b.getId()!=bId)return;
  if(aId==AUGMENTOR||bId==AUGMENTOR){
   int baseSlot=aId==AUGMENTOR?bSlot:aSlot,augmentorSlot=aId==AUGMENTOR?aSlot:bSlot;
   Item base=p.getInventory().getItem(baseSlot),augmentor=p.getInventory().getItem(augmentorSlot);
   int target=augmentedId(base.getId());String why=target<0?"That item has no direct augmentation recipe.":requirement(p,base.getId(),target);
   if(why==null&&(!ordinary(base)||!ordinary(augmentor)))
    why="Use a fully repaired ordinary item and an ordinary augmentor.";
   if(why!=null){p.sendMessage(why);return;}
   Native950ItemState before=Native950ItemState.capture(base);int baseAmount=base.getAmount(),augmentorAmount=augmentor.getAmount();
   BooleanSupplier selected=()->p.getInventory().getItem(baseSlot)==base&&p.getInventory().getItem(augmentorSlot)==augmentor
     &&base.getAmount()==baseAmount&&augmentor.getAmount()==augmentorAmount&&Native950ItemState.supported(base)&&before.equals(Native950ItemState.capture(base));
   Native950InventionConfirmUi.open(p,baseSlot,augmentorSlot,"Augment",
     "This will convert "+Native950Production.name(base.getId())+" into an augmented version which requires divine charges to use.<br><br>This process cannot be undone without using an augmentation dissolver.<br><br>Do you wish to continue?","OK",selected,
     current->augment(p,baseSlot,base.getId(),augmentorSlot,current));  }else {
   int source=gizmoKind(aId)>0?aSlot:bSlot,target=source==aSlot?bSlot:aSlot;
   install(p,source,p.getInventory().getItem(source).getId(),target,p.getInventory().getItem(target).getId());
  }
 }
 static boolean augment(Player p,int baseSlot,int original,int augmentorSlot,BooleanSupplier claim){
  if(baseSlot<0||baseSlot>=28||augmentorSlot<0||augmentorSlot>=28||baseSlot==augmentorSlot)return false;
  int target=augmentedId(original);if(target<0||!ready(p)||!claim.getAsBoolean())return false;
  String why=requirement(p,original,target);if(why!=null){p.sendMessage(why);return false;}
  Item source=p.getInventory().getItem(baseSlot),augmentor=p.getInventory().getItem(augmentorSlot);
  if(source==null||augmentor==null||source.getId()!=original||augmentor.getId()!=AUGMENTOR
    ||source.getAmount()!=1||!ordinary(source)||!ordinary(augmentor))return false;
  Item output=new Item(target,1);InventionData data=new InventionData(0);data.setOriginalItemId(original);output.setInventionData(data);
  if(!exchange(p,new int[]{baseSlot,augmentorSlot},new int[]{original,AUGMENTOR},new int[]{1,1},new Item[]{output},
    ()->claim.getAsBoolean()&&requirement(p,original,target)==null))return false;
  Native950InventionTutorial.award(p,50);Native950InventionTutorial.augmented(p,original);Native950SkillingPets.experience(p,com.rs.game.player.Skills.INVENTION,50);
  p.getInventory().refresh();p.sendMessage("You augment "+Native950Production.name(original)+".");return true;
 }
 private static boolean ordinary(Item item){return item!=null&&Native950ItemState.supported(item)&&Native950ItemState.capture(item).isEmpty();}
 public static int capacity(int id){
  int kind=kind(id);if(kind==0)return 0;Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(id);
  if(type==null)return 0;
  return kind==5?1:kind==4||kind==3||type.twoHanded||type.slot==4||type.slot==7?2:1;
 }
 static boolean install(Player p,int gizmoSlot,int gizmoId,int targetSlot,int targetId){
  if(!ready(p)||gizmoSlot<0||gizmoSlot>=28||targetSlot<0||targetSlot>=28||gizmoSlot==targetSlot)return false;
  String why=Native950Invention.requirement(p);if(why!=null){p.sendMessage(why);return false;}
  int kind=kind(targetId),shell=gizmoKind(gizmoId);if(kind==0||shell==0||(kind<=3?shell!=kind:shell==3)){p.sendMessage("That gizmo does not fit this item.");return false;}
  Item gizmo=p.getInventory().getItem(gizmoSlot),target=p.getInventory().getItem(targetSlot);
  if(gizmo==null||target==null||gizmo.getId()!=gizmoId||target.getId()!=targetId
    ||!Native950ItemState.supported(gizmo)||!Native950ItemState.supported(target))return false;
  InventionData sourceData=gizmo.getInventionData(),targetData=target.getInventionData();
  if(sourceData==null||sourceData.getOriginalItemId()!=0||sourceData.getGizmosCount()!=1
    ||sourceData.getGizmos()[0]==null||targetData==null
    ||targetData.getOriginalItemId()!=expectedOriginal(targetId)||!validGizmos(target))return false; // BIG8P2 invention: devices too
  if(sourceData.getGizmos()[0].getNativeGizmoKind()!=0&&sourceData.getGizmos()[0].getNativeGizmoKind()!=shell)return false;
  if(kind==4)for(Gizmo installed:targetData.getGizmos())if(installed!=null&&installedKind(targetId,installed)==shell){p.sendMessage("This shieldbow holds one weapon gizmo and one armour gizmo.");return false;}
  int destination=-1;for(int slot=0;slot<capacity(targetId);slot++)if(targetData.getGizmos()[slot]==null){destination=slot;break;}
  if(destination<0){p.sendMessage("That item has no free gizmo slots.");return false;}
  Item output=Native950ItemState.copy(target);
  output.getInventionData().getGizmos()[destination]=Native950ItemState.copy(gizmo).getInventionData().getGizmos()[0];
  output.getInventionData().getGizmos()[destination].setNativeGizmoKind(shell);
  if(!exchange(p,new int[]{targetSlot,gizmoSlot},new int[]{targetId,gizmoId},new int[]{1,1},new Item[]{output},()->Native950Invention.requirement(p)==null))return false;
  p.getInventory().refresh();p.sendMessage("You install the gizmo.");return true;
 }
 public static void inspect(Player p,int slot,int id){
  if(p==null||slot<0||slot>=28)return;
  if(Native950InventionSpringCleaner.handlesItem(id,matchedOption)){Native950InventionSpringCleaner.item(p,slot,id,matchedOption);return;} // BIG8P2 invention
  if(Native950InventionGizmoBag.handlesItem(id,matchedOption)){Native950InventionGizmoBag.open(p,slot,id);return;} // BIG8P2 invention
  if(Native950InventionMechanisedSiphon.handlesItem(id,matchedOption)){Native950InventionMechanisedSiphon.item(p,slot,id,matchedOption);return;} // BIG8P2 invention
  if(Native950InventionAccumulators.handlesItem(id,matchedOption)){Native950InventionAccumulators.item(p,slot,id,matchedOption);return;} // BIG8P2 invention
  if(Native950InventionBankStander.handlesItem(id,matchedOption)){Native950InventionBankStander.check(p,slot,id);return;} // BIG8P2 invention
  if(Native950InventionSupportDevices.handlesItem(id,matchedOption)){Native950InventionSupportDevices.item(p,slot,id,matchedOption);return;} // BIG8P2 invention
  if(Native950InventionCapacitor.handlesItem(id,matchedOption)){Native950InventionCapacitor.item(p,slot,id,matchedOption);return;} // BIG8P2 invention
  if(Native950InventionBlueprintItems.blueprintFor(id)>0){Native950InventionBlueprintItems.study(p,slot,id);return;}
  // BIG8P2 invention: Convert (inspect is also reached for "Convert" on a device).
  if(Native950InventionSkillDevices.deviceTool(id)&&p.getInventory().getItem(slot)!=null&&p.getInventory().getItem(slot).getId()==id&&"Convert".equalsIgnoreCase(matchedOption)){Native950InventionSkillDevices.convert(p,slot,id);return;}
  // BIG8P2 invention: a built gizmo's "Check perks" opens the retail Perks screen (1713).
  if(gizmoKind(id)>0&&Native950InventionScreens.centralFree(p)&&Native950InventionInfoUi.openPerks(p,slot,id))return;
  Item item=p.getInventory().getItem(slot);
  if(item==null||item.getId()!=id||!Native950ItemState.supported(item))return;
  InventionData data=item.getInventionData();
  if(data==null){p.sendMessage("This item has no stored Invention data.");return;}
  if(kind(id)>0){Native950InventionCheckUi.open(p,93,slot,id);return;}
  Native950InventionGizmos.verifyCacheBindings();StringBuilder text=new StringBuilder();
  if(kind(id)>0)text.append("Item XP: ").append((long)data.getXp()).append(". Level ").append(Native950ChargePack.itemLevel(p,item)).append(". ");
  text.append("Stored perks: ");int count=0;
  for(Gizmo gizmo:data.getGizmos())if(gizmo!=null)for(Perk perk:gizmo.getPerks())if(perk!=null){
   if(count++>0)text.append(", ");text.append(Native950InventionPerkData.perkName(perk.getId())).append(' ').append(perk.getRank());
  }
  if(count==0)text.append("none");p.sendMessage(text.append('.').toString());
 }
}
