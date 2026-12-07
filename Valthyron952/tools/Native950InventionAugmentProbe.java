package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;
/** Read-only: lists every augmented item (param 5524 kind, 5525 base) of the given kind (arg1: 1 weapon, 2 armour, 3 tool; 0 = all counts). */
public class Native950InventionAugmentProbe{public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));int want=Integer.parseInt(a[1]);int[] n=new int[4];
 for(int id=0;id<Cache.STORE.getIndexes()[19].getLastArchiveId()*256+256;id++){ItemDefinitions d;try{d=ItemDefinitions.getItemDefinitions(id);}catch(Exception e){continue;}if(d==null||!d.loaded)continue;int k=d.getCSOpcode(5524,0),b=d.getCSOpcode(5525,0);if(k<1||k>3||b<=0)continue;n[k]++;
  if(want==k)System.out.println(id+"\t"+d.name+"\tbase="+b+"\t"+ItemDefinitions.getItemDefinitions(b).name+"\tvalid="+(Native950InventionItems.augmentedId(b)==id)+"\ttier="+d.getCSOpcode(5679,d.getCSOpcode(750,0))+"\tlvl771="+d.getCSOpcode(771,0));}
 System.out.println("weapon="+n[1]+" armour="+n[2]+" tool="+n[3]);}}
