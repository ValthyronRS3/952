package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;

/** Unclaimed reward custody in tag 41. Claims transact into the backpack; unsupported destinations refuse. */
final class Native950BossRewardContainers {
    static final int TAG=41,VERSION=1,FIELD_BOUND=8192,MAX_STACKS=64;
    enum Kind { CHEST, COFFER, TROVE, CLAIM_NPC, REWARD_INTERFACE }
    private Native950BossRewardContainers() { }
    static boolean deposit(Player p,String key,List<Item> loot) {
        if(p==null||loot==null)return false;int module=module(key);if(module<0)return false;
        try {
            TreeMap<Integer,TreeMap<Integer,Integer>> data=read(p);TreeMap<Integer,Integer> rows=data.get(module);
            rows=rows==null?new TreeMap<Integer,Integer>():new TreeMap<Integer,Integer>(rows);
            for(Item item:loot){if(item==null||item.getId()<1||item.getId()>65534||item.getAmount()<1)return false;
                Integer before=rows.get(item.getId());long total=(before==null?0L:before)+item.getAmount();if(total>Integer.MAX_VALUE)return false;rows.put(item.getId(),(int)total);}
            if(rows.size()>MAX_STACKS)return false;if(!rows.isEmpty())data.put(module,rows);
            Native950FeatureState.stored(p).with(TAG,encode(data)).commit(p);return true;
        }catch(IOException|IllegalArgumentException invalid){return false;}
    }
    /** Solak forfeits the preceding unclaimed attempt only after the successor fits the bounded ledger. */
    static boolean replace(Player p,String key,List<Item> loot){
        if(p==null||loot==null)return false;int module=module(key);if(module<0)return false;
        try{TreeMap<Integer,TreeMap<Integer,Integer>> data=read(p);TreeMap<Integer,Integer> rows=new TreeMap<Integer,Integer>();
            for(Item item:loot){if(item==null||item.getId()<1||item.getId()>65534||item.getAmount()<1)return false;long total=(long)rows.getOrDefault(item.getId(),0)+item.getAmount();if(total>Integer.MAX_VALUE)return false;rows.put(item.getId(),(int)total);}
            if(rows.size()>MAX_STACKS)return false;if(rows.isEmpty())data.remove(module);else data.put(module,rows);
            Native950FeatureState.stored(p).with(TAG,encode(data)).commit(p);return true;
        }catch(IOException|IllegalArgumentException invalid){return false;}
    }
    /** A boss's staged reward transaction may include its challenge state in the same feature commit. */
    static Native950FeatureState replaced(Native950FeatureState base,String key,List<Item> loot){int module=module(key);if(base==null||module<0||loot==null)throw new IllegalArgumentException("Invalid reward transaction");try{byte[] raw=base.get(TAG);TreeMap<Integer,TreeMap<Integer,Integer>> data=raw==null?new TreeMap<Integer,TreeMap<Integer,Integer>>():decode(raw);TreeMap<Integer,Integer> rows=new TreeMap<Integer,Integer>();for(Item i:loot){if(i==null||i.getId()<1||i.getId()>65534||i.getAmount()<1)throw new IllegalArgumentException("Invalid reward");long total=(long)rows.getOrDefault(i.getId(),0)+i.getAmount();if(total>Integer.MAX_VALUE)throw new IllegalArgumentException("Reward stack overflow");rows.put(i.getId(),(int)total);}if(rows.size()>MAX_STACKS)throw new IllegalArgumentException("Reward stack bound");if(rows.isEmpty())data.remove(module);else data.put(module,rows);return base.with(TAG,encode(data));}catch(IOException invalid){throw new IllegalArgumentException("Unreadable reward custody",invalid);}}
    static List<Item> contents(Player p,String key) {
        if(p==null)return Collections.emptyList();int module=module(key);if(module<0)return Collections.emptyList();
        try {Map<Integer,Integer> rows=read(p).get(module);List<Item> items=new ArrayList<Item>();if(rows!=null)for(Map.Entry<Integer,Integer> row:rows.entrySet())items.add(new Item(row.getKey(),row.getValue()));return Collections.unmodifiableList(items);}
        catch(IOException invalid){return Collections.emptyList();}
    }
    static boolean claim(Player p,String key,Native950BossLoot.Destination destination) {
        if(p==null||destination!=Native950BossLoot.Destination.BACKPACK)return false;int module=module(key);if(module<0)return false;
        try {
            TreeMap<Integer,TreeMap<Integer,Integer>> data=read(p);Map<Integer,Integer> rows=data.remove(module);if(rows==null||rows.isEmpty())return false;
            Item[] items=new Item[rows.size()];int at=0;for(Map.Entry<Integer,Integer> row:rows.entrySet())items[at++]=new Item(row.getKey(),row.getValue());
            Native950FeatureState next=Native950FeatureState.stored(p).with(TAG,encode(data));
            if(!Native950Skilling.giveItems(p,items)){p.sendMessage("You need more backpack space to claim these boss rewards.");return false;}
            next.commit(p);return true;
        }catch(IOException|IllegalArgumentException invalid){return false;}
    }
    /** Deliver every amount that fits, keeping all undelivered custody; bank notes become their cache-linked real item. */
    static boolean claimAvailable(Player p,String key,Native950BossLoot.Destination destination){
        if(p==null||(destination!=Native950BossLoot.Destination.BACKPACK&&destination!=Native950BossLoot.Destination.BANK)||Native950Skilling.containers(p)==null)return false;
        int module=module(key);if(module<0)return false;boolean moved=false;
        for(Item stored:new ArrayList<Item>(contents(p,key))){
            int id=stored.getId(),amount=stored.getAmount();
            if(destination==Native950BossLoot.Destination.BANK){com.rs.cache.loaders.ItemDefinitions def=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);if(def.isNoted()){if(def.certId<0)continue;id=def.certId;}}
            else{int low=0,high=amount;while(low<high){int middle=(int)(low+((long)high-low+1)/2);if(Native950Skilling.hasSpace(p,id,middle))low=middle;else high=middle-1;}amount=low;}
            if(amount<1)continue;
            try{TreeMap<Integer,TreeMap<Integer,Integer>> data=read(p);TreeMap<Integer,Integer> rows=data.get(module);if(rows==null||!rows.containsKey(stored.getId())||rows.get(stored.getId())!=stored.getAmount())return moved;
                int left=stored.getAmount()-amount;if(left==0)rows.remove(stored.getId());else rows.put(stored.getId(),left);if(rows.isEmpty())data.remove(module);
                Native950FeatureState next=Native950FeatureState.stored(p).with(TAG,encode(data));
                boolean delivered=destination==Native950BossLoot.Destination.BANK?Native950Skilling.containers(p).receiveBankItem(new Item(id,amount)).moved==amount:Native950Skilling.giveItems(p,new Item[]{new Item(id,amount)});
                if(delivered){next.commit(p);moved=true;}
            }catch(IOException|IllegalArgumentException invalid){return moved;}
        }
        if(!contents(p,key).isEmpty())p.sendMessage(destination==Native950BossLoot.Destination.BANK?"Your bank is full; remaining rewards stay in the coffer.":"Remaining rewards stay in the coffer until you make more backpack space.");
        return moved;
    }

    /** An explicit boss rule can route one stored stack to an owned floor drop (e.g. Solak clue overflow). */
    static boolean claimGroundItem(Player p,String key,int id){int module=module(key);if(p==null||module<0)return false;
        try{TreeMap<Integer,TreeMap<Integer,Integer>> data=read(p);TreeMap<Integer,Integer> rows=data.get(module);if(rows==null)return false;Integer amount=rows.remove(id);if(amount==null)return false;if(rows.isEmpty())data.remove(module);Native950FeatureState next=Native950FeatureState.stored(p).with(TAG,encode(data));
            if(Native950BossLoot.dropAuthored(key,p,new com.rs.game.WorldTile(p),new Item(id,amount))==null)return false;next.commit(p);return true;
        }catch(IOException|IllegalArgumentException invalid){return false;}}

    /** An owning encounter may explicitly forfeit its unclaimed chest contents on leaving its arena. */
    static boolean discard(Player p,String key){int module=module(key);if(p==null||module<0)return false;try{TreeMap<Integer,TreeMap<Integer,Integer>> data=read(p);if(data.remove(module)==null)return false;Native950FeatureState.stored(p).with(TAG,encode(data)).commit(p);return true;}catch(IOException|IllegalArgumentException invalid){return false;}}
    /** Persisted custody survives logout; no automatic bank delivery until a boss explicitly owns that rule. */
    static void onLogout(Player p) { }
    private static int module(String key){int id=Native950BossRegistry.moduleId(key);return id<1||id==65535?-1:id;}
    private static TreeMap<Integer,TreeMap<Integer,Integer>> read(Player p)throws IOException{
        byte[] raw=Native950FeatureState.stored(p).get(TAG);return raw==null?new TreeMap<Integer,TreeMap<Integer,Integer>>():decode(raw);
    }
    static void validateSaved(byte[] raw)throws IOException{
        if(raw!=null&&raw.length>0&&(raw[0]&255)!=VERSION){if(raw.length>FIELD_BOUND)throw new IOException("Boss reward custody exceeds bound");return;}decode(raw);
    }
    private static TreeMap<Integer,TreeMap<Integer,Integer>> decode(byte[] raw)throws IOException{
        if(raw==null||raw.length>FIELD_BOUND)throw new IOException("Invalid boss reward custody length");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));if(in.readUnsignedByte()!=VERSION)throw new IOException("Unknown boss reward custody version");
        int count=in.readUnsignedShort(),previous=0;if(count>65534)throw new IOException("Invalid reward rows");
        TreeMap<Integer,TreeMap<Integer,Integer>> data=new TreeMap<Integer,TreeMap<Integer,Integer>>();
        for(int i=0;i<count;i++){int module=in.readUnsignedShort(),stacks=in.readUnsignedByte();if(module<=previous||module==65535||stacks<1||stacks>MAX_STACKS)throw new IOException("Invalid reward row");
            TreeMap<Integer,Integer> items=new TreeMap<Integer,Integer>();int last=0;
            for(int s=0;s<stacks;s++){int id=in.readInt(),amount=in.readInt();if(id<=last||id>65534||amount<1)throw new IOException("Invalid reward stack");items.put(id,amount);last=id;}
            data.put(module,items);previous=module;}
        if(in.available()!=0)throw new IOException("Trailing reward custody bytes");return data;
    }
    private static byte[] encode(TreeMap<Integer,TreeMap<Integer,Integer>> data){
        if(data.isEmpty())return null;
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(VERSION);out.writeShort(data.size());
            for(Map.Entry<Integer,TreeMap<Integer,Integer>> row:data.entrySet()){out.writeShort(row.getKey());out.writeByte(row.getValue().size());for(Map.Entry<Integer,Integer> item:row.getValue().entrySet()){out.writeInt(item.getKey());out.writeInt(item.getValue());}}
            if(bytes.size()>FIELD_BOUND)throw new IllegalArgumentException("Boss reward storage is full");return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
}