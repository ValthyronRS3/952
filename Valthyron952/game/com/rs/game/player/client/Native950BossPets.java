package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.io.IOException;
import java.util.*;

/** Verified boss token -> permanent customization ownership, with wiki threshold rolls. Slot 14 is reserved. */
final class Native950BossPets {
    private static final Map<String,Pet> PETS=new LinkedHashMap<String,Pet>();
    static final class Pet {
        final String key,name,itemPin,npcPin,altNpcPin; final int item,petStruct,petNpc,logItem,denominator,hardDenominator,family,summoning,altStruct,altNpc;
        final int threshold,requiredSkill,requiredLevel;final String skillName;final boolean independent; final int bit; final Set<Integer> npcIds=new HashSet<Integer>(); Object verified;
        Pet(String key,Properties p){this.key=key;bit=number(p,"bit",0);String npcText=p.getProperty("npcIds","");for(String n:npcText.split(","))if(!n.trim().isEmpty())npcIds.add(Integer.parseInt(n.trim()));name=required(p,"name");item=number(p,"item",-1);petStruct=number(p,"petStruct",-1);petNpc=number(p,"petNpc",-1);logItem=number(p,"logItem",-1);
            denominator=number(p,"denominator",-1);hardDenominator=number(p,"hardDenominator",denominator);family=number(p,"family",1);threshold=number(p,"threshold",denominator*family/5);summoning=number(p,"summoning",1);independent=Boolean.parseBoolean(p.getProperty("independent","false"));skillName=p.getProperty("skill","SUMMONING").toUpperCase(java.util.Locale.ROOT);requiredSkill="MAGIC".equals(skillName)?Skills.MAGIC:"PRAYER".equals(skillName)?Skills.PRAYER:"SUMMONING".equals(skillName)?Skills.SUMMONING:-1;requiredLevel=number(p,"level",summoning);itemPin=required(p,"item.pin");npcPin=required(p,"npc.pin");altStruct=number(p,"altStruct",-1);altNpc=number(p,"altNpc",-1);altNpcPin=p.getProperty("altNpc.pin");
            if(item<1||petStruct<1||petNpc<1||logItem<1||denominator<0||hardDenominator<0||bit<0||bit>7||family<1||denominator>0&&threshold<1||summoning<1||summoning>99||requiredSkill<0||requiredLevel<1||requiredLevel>99)throw new IllegalStateException("Invalid boss pet "+key);
        }
    }
    static {Map<String,String> aliases=new LinkedHashMap<String,String>();for(Object[] row:Native950BossModuleTable.ROWS){String key=(String)row[1];if(key.startsWith("sys:"))continue;
                if(Native950BossPets.class.getResource(Native950BossDataTable.path(key,"pets.tsv"))!=null){int index=0;Set<Integer> bits=new HashSet<Integer>();for(Map<String,String> rowData:Native950BossDataTable.load(key,"pets.tsv")){Properties properties=new Properties();properties.putAll(rowData);Pet pet=new Pet(key,properties);if(!bits.add(pet.bit))throw new IllegalStateException("Duplicate pet ownership bit "+key);PETS.put(index++==0?key:key+"#"+pet.bit,pet);}continue;}
        try(InputStream in=Native950BossPets.class.getResourceAsStream(Native950BossDataTable.path(key,"pets.properties"))){if(in==null)continue;Properties p=new Properties();p.load(in);if(p.containsKey("alias")){aliases.put(key,p.getProperty("alias"));continue;}Pet pet=new Pet(key,p);PETS.put(key,pet);}
        catch(IOException failure){throw new IllegalStateException("Cannot read boss pet "+key,failure);}
    }for(Map.Entry<String,String> alias:aliases.entrySet()){Pet pet=PETS.get(alias.getValue());if(pet==null)throw new IllegalStateException("Unknown boss pet alias "+alias);PETS.put(alias.getKey(),pet);}}
    private Native950BossPets() { }
    private static int number(Properties p,String key,int fallback){return Integer.parseInt(p.getProperty(key,Integer.toString(fallback)));}
    private static String required(Properties p,String key){String value=p.getProperty(key);if(value==null||value.trim().isEmpty())throw new IllegalStateException("Missing boss pet property "+key);return value.trim();}
    static double chance(int kills,int hardKills,int denominator,int petsInFamily){
        if(kills<0||hardKills<0||denominator<1||petsInFamily<1)throw new IllegalArgumentException("Invalid pet chance inputs");
        double threshold=denominator*(double)petsInFamily/5.0D;
        return (1.0D+Math.min((long)Math.floor(((long)kills+hardKills)/threshold),9L))/denominator;
    }
    static double chanceWithThreshold(int kills,int hardKills,int denominator,int threshold){if(kills<0||hardKills<0||denominator<1||threshold<1)throw new IllegalArgumentException("Invalid pet probability");return (1D+Math.min(((long)kills+hardKills)/threshold,9L))/denominator;}
    static boolean token(String key,int item){for(Pet pet:PETS.values())if(belongs(key,pet)&&pet.item==item)return true;return false;}
    private static boolean belongs(String key,Pet pet){Pet first=PETS.get(key);return first!=null&&first.key.equals(pet.key);}
    static int[] items(){Set<Integer> unique=new LinkedHashSet<Integer>();for(Pet pet:PETS.values())unique.add(pet.item);int[] ids=new int[unique.size()];int at=0;for(Integer id:unique)ids[at++]=id;return ids;}
    private static Pet forItem(int id){for(Pet pet:PETS.values())if(pet.item==id)return pet;return null;}
    static boolean handles(int item,String option){return item!=47540&&forItem(item)!=null&&"Inspect".equalsIgnoreCase(option);}
    static synchronized void verify(){for(Pet pet:PETS.values())verify(pet);}
    private static void verify(Pet pet){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Boss pets require the paired read-only cache");
        if(pet.verified==Cache.STORE)return;
        if(pet.item==47540&&(!Integer.valueOf(615).equals(com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(4543).getValue(4744))
            ||!"86686086351a44b1613bbbd47fc2ed7980960b8f052a20fb2c280e5e005002c9".equals(Native950NativeCombatRows.hash(Cache.STORE.getIndexes()[12].getFile(10881,0)))))throw new IllegalStateException("Changed Tetch entitlement display");
        byte[] item=Cache.STORE.getIndexes()[19].getFile(pet.item>>>8,pet.item&255),npc=Cache.STORE.getIndexes()[18].getFile(pet.petNpc>>>7,pet.petNpc&127);
        if(item==null||npc==null||!Native950NativeCombatRows.hash(item).equals(pet.itemPin)||!Native950NativeCombatRows.hash(npc).equals(pet.npcPin))throw new IllegalStateException("Changed boss pet pins "+pet.key);
        NPCDefinitions def=NPCDefinitions.getNPCDefinitions(pet.petNpc);
        if(!pet.name.equals(def.name)||def.clientScriptData==null||!Integer.valueOf(pet.petStruct).equals(def.clientScriptData.get(5051)))throw new IllegalStateException("Changed boss pet identity "+pet.key);
        if(pet.altStruct>0){byte[] other=Cache.STORE.getIndexes()[18].getFile(pet.altNpc>>>7,pet.altNpc&127);NPCDefinitions alt=NPCDefinitions.getNPCDefinitions(pet.altNpc);if(other==null||!Native950NativeCombatRows.hash(other).equals(pet.altNpcPin)||alt.clientScriptData==null||!Integer.valueOf(pet.altStruct).equals(alt.clientScriptData.get(5051)))throw new IllegalStateException("Changed alternate boss pet "+pet.key);}
        pet.verified=Cache.STORE;
    }
    static Item select(Player p,Native950BossKey key,boolean hard,double multiplier,Native950BossRandom random){return select(p,key,-1,hard,multiplier,random);}
    static Item select(Player p,Native950BossKey key,int npcId,boolean hard,double multiplier,Native950BossRandom random){
        if(p==null||key==null||!p.isNative950()||random==null)return null;
        if(!Double.isFinite(multiplier)||multiplier<0)throw new IllegalArgumentException("Invalid pet rate multiplier");
        Pet pet=null;for(Pet candidate:PETS.values())if(belongs(key.key,candidate)&&(candidate.npcIds.isEmpty()||candidate.npcIds.contains(npcId))){pet=candidate;break;}return selectPet(p,key,pet,hard,multiplier,random);
    }
    private static Item selectPet(Player p,Native950BossKey key,Pet pet,boolean hard,double multiplier,Native950BossRandom random){
        if(pet==null||pet.denominator==0||owned(p,pet.petStruct)||hasToken(p,pet.item))return null;verify(pet);
        int normal=Native950BossKillCount.kills(p,pet.key),hardKills=Native950BossKillCount.hardModeKills(p,pet.key);
        return random.chance(Math.min(1D,chanceWithThreshold(normal,hardKills,hard?pet.hardDenominator:pet.denominator,pet.threshold)*multiplier))?new Item(pet.item,1):null;
    }
    /** Independently rolled siblings opt in explicitly; killed-NPC families retain a single matching roll. */
    static List<Item> selectAll(Player p,Native950BossKey key,int npcId,boolean hard,double multiplier,Native950BossRandom random){
        List<Item> result=new ArrayList<Item>();if(p==null||key==null||!p.isNative950()||random==null)return result;if(!Double.isFinite(multiplier)||multiplier<0)throw new IllegalArgumentException("Invalid pet multiplier");
        for(Pet pet:PETS.values())if(belongs(key.key,pet)&&(pet.npcIds.isEmpty()||pet.npcIds.contains(npcId))){Item item=selectPet(p,key,pet,hard,multiplier,random);if(item!=null)result.add(item);if(!pet.independent)break;}return result;
    }
    static void roll(Player recipient,Native950BossKey key,boolean hard,double multiplier,Native950BossRandom random){Item token=select(recipient,key,hard,multiplier,random);if(token!=null&&Native950BossLoot.dropExtra(recipient,new WorldTile(recipient),token.getId(),1)==null)throw new IllegalStateException("Could not place boss pet token");}
    static boolean hasToken(Player p,int id){for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==id)return true;for(Item[] tab:p.getBank().bankTabs)for(Item item:tab)if(item!=null&&item.getId()==id)return true;for(Pet pet:PETS.values())for(Item item:Native950BossRewardContainers.contents(p,pet.key))if(item.getId()==id)return true;Pet pet=forItem(id);if(pet!=null&&(pet.key.equals("temple-of-aminishi")||pet.key.equals("dragonkin-laboratory")||pet.key.equals("the-shadow-reef")))for(Item item:Native950BossRewardContainers.contents(p,"sys:elite-dungeons"))if(item.getId()==id)return true;return false;}
    static boolean unlock(Player p,int slot,int itemId){
        Pet pet=forItem(itemId);if(itemId==47540||p==null||pet==null||!p.isNative950()||p.isDead()||p.hasFinished())return false;verify(pet);
        if(owned(p,pet.petStruct)){p.sendMessage("You have already unlocked "+pet.name+".");return false;}
        if(p.getSkills().getLevelForXp(pet.requiredSkill)<pet.requiredLevel){p.sendMessage("You need a "+pet.skillName.toLowerCase(java.util.Locale.ROOT)+" level of "+pet.requiredLevel+" to unlock this pet.");return false;}
        Native950BossState.Prepared state;
        try{byte[] old=Native950BossState.get(p,pet.key,14);if(old!=null&&old.length!=1)return false;state=Native950BossState.prepare(p,pet.key,14,new byte[]{(byte)((old==null?0:old[0])|(1<<pet.bit))});}catch(IllegalArgumentException full){return false;}
        if(!Native950Skilling.exchangeSlot(p,slot,itemId,1,new Item[0]))return false;
        state.next.commit(p);
        Native950BossKey key=Native950BossKey.of(pet.key);if(key!=null)Native950BossRecords.recordDrop(p,key.killIds[0],pet.logItem,1);
        p.sendMessage("You have unlocked the pet: "+pet.name+".");return true;
    }
    /** Tetch is an optionless shop display item; purchase unlocks its permanent interface companion. */
    static Native950BossState.Prepared prepareTetch(Player p){
        Pet pet=forItem(47540);if(pet==null||pet.petStruct!=4543||pet.bit!=2||owned(p,4543))throw new IllegalArgumentException("Tetch is not available");verify(pet);
        byte[] old=Native950BossState.get(p,pet.key,14);if(old!=null&&old.length!=1)throw new IllegalArgumentException("Unreadable pet ownership");
        return Native950BossState.prepare(p,pet.key,14,new byte[]{(byte)((old==null?0:old[0])|(1<<pet.bit))});
    }
    static boolean owned(Player p,int petStruct){if(p==null)return false;for(Pet pet:PETS.values())if(pet.petStruct==petStruct||pet.altStruct==petStruct){byte[] state=Native950BossState.get(p,pet.key,14);return state!=null&&state.length==1&&(state[0]&(1<<pet.bit))!=0;}return false;}
}