package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;

/** Wiki Augmentation dissolver: repairable equipment returns broken; dust/internal policies fail closed. */
final class Native950AugmentationDissolver {
 private Native950AugmentationDissolver(){}
 static int outputId(Item item){
  if(!Native950InventionAugmented.augmented(item)||Native950InventionSkillDevices.deviceTool(item.getId()))return -1;
  verify();int original=item.getInventionData().getOriginalItemId();ItemDefinitions base=Native950CacheItems.definition(original),aug=Native950CacheItems.definition(item.getId());
  if(base==null||aug==null||aug.getCSOpcode(5772,0)!=0||base.getCSOpcode(3110,0)!=0)return -1;
  int key=base.getCSOpcode(3382,0)!=0?3382:base.getCSOpcode(1327,0)!=0?1327:base.getCSOpcode(3792,0)!=0?3792:0;
  if(key==0)return original;
  if(key==3382&&base.getCSOpcode(3384,0)!=1&&base.getCSOpcode(5449,0)!=1)return -1;
  int worn=base.getCSOpcode(key,0);ItemDefinitions first=ordinary(worn);if(first==null||worn==original||first.getCSOpcode(3110,0)!=0)return -1;
  int broken=first.getCSOpcode(key,0);ItemDefinitions end=ordinary(broken);
  if(end==null||broken==original||broken==worn||!end.name.endsWith("(broken)")||end.getCSOpcode(3110,0)!=0)return -1;
  int returns=end.getCSOpcode(key,0);if(returns!=original&&!(key==3792&&returns==0))return -1;
  return broken;
 }
 static ItemDefinitions ordinary(int id){if(id<=0)return null;ItemDefinitions d=Native950CacheItems.definition(id);return d==null||d.noted||d.certTemplateId!=-1||d.lendTemplateId!=-1||d.bindTemplateId!=-1?null:d;}
 static void verify(){Native950QuestPinFile.verify("/native950/augmentation-dissolver-output-950.properties");}
}
