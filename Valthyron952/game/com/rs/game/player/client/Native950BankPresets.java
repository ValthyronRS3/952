package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Eighteen persistent reference-only loadouts; economic items stay in the actual three containers. */
public final class Native950BankPresets {
    public static final int COUNT=18;
    private static final int TAG=13,MAGIC=0x4e395052,VERSION=1;
    private Native950BankPresets(){}
    private static final class Template{
        boolean saved,inventory=true,equipment=true;
        Native950Containers.PresetItem[] carried=new Native950Containers.PresetItem[28],worn=new Native950Containers.PresetItem[19];
    }
    public static final class View{
        public final boolean saved,inventoryEnabled,equipmentEnabled;
        public final int[] inventoryIds=new int[28],inventoryAmounts=new int[28],equipmentIds=new int[19],equipmentAmounts=new int[19];
        private View(Template t){saved=t.saved;inventoryEnabled=t.inventory;equipmentEnabled=t.equipment;
            Arrays.fill(inventoryIds,-1);Arrays.fill(equipmentIds,-1);fill(t.carried,inventoryIds,inventoryAmounts);fill(t.worn,equipmentIds,equipmentAmounts);}
        private static void fill(Native950Containers.PresetItem[] rows,int[] ids,int[] amounts){for(int i=0;i<rows.length;i++)if(rows[i]!=null){ids[i]=rows[i].id;amounts[i]=rows[i].amount;}}
    }
    public static View view(Player player,int index){
        if(player==null||index<0||index>=COUNT)return new View(new Template());
        try{return new View(read(player)[index]);}catch(IllegalArgumentException invalid){return new View(new Template());}
    }
    /** A single decode supplies all detached preview containers for one editor update. */
    static View[] views(Player player){
        Template[] templates;
        try{templates=player==null?decode(null):read(player);}catch(IllegalArgumentException invalid){templates=decode(null);}
        View[] result=new View[COUNT];for(int i=0;i<COUNT;i++)result[i]=new View(templates[i]);return result;
    }
    public static String save(Player player,int index){
        String refusal=ready(player,index);if(refusal!=null)return refusal;
        try{
            Template[] templates=read(player);Template t=templates[index];
            t.carried=capture(player.getInventory().items.getItems());t.worn=capture(player.getEquipment().getItems().getItems());t.saved=true;
            return store(player,templates);
        }catch(IllegalArgumentException|IllegalStateException invalid){return "Your current items or preset data cannot be saved.";}
    }
    public static String reset(Player p,int index){return edit(p,index,0,false,-1,-1);}
    /**
     * BIG8P2 bankui (Bank update history 2018: "You can now edit each individual slot in your preset with a drag and drop
     * from your backpack"): the backpack item becomes that slot of the preset being edited; nothing moves.
     */
    static String slotFromBackpack(Player p,int backpackSlot,int itemId,boolean worn,int slot){
        String refusal=editSlotFromBackpack(p,backpackSlot,itemId,worn,slot);
        if(refusal==null)Native950BankPresetUi.republish(p);else Native950BankPresetUi.restorePreview(p);
        return refusal;
    }
    private static String editSlotFromBackpack(Player p,int backpackSlot,int itemId,boolean worn,int slot){
        int index=Native950BankPresetUi.editing(p);
        if(index==COUNT){
            String refusal=ready(p,0);if(refusal!=null)return refusal;
            if(worn)return "A beast of burden preset has no equipment slots.";
            return Native950BankFamiliarPreset.slotFromBackpack(p,backpackSlot,itemId,slot);
        }
        if(index<0||index>=COUNT)return "Open a preset in the preset editor first.";
        String refusal=ready(p,index);if(refusal!=null)return refusal;
        Item item=backpackSlot>=0&&backpackSlot<28?p.getInventory().getItem(backpackSlot):null;
        if(item==null||item.getId()!=itemId)return "The item in that slot has changed.";
        if(slot<0||slot>=(worn?19:28))return "That is not a preset slot.";
        if(worn){Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(itemId);
            if(type==null||type.slot!=slot)return "That item is not worn in that slot.";}
        try{
            Template[] rows=read(p);Template t=rows[index];
            if(!t.saved){t.saved=true;}
            Native950ItemState state=Native950ItemState.capture(item);
            Native950Containers.PresetItem selector=new Native950Containers.PresetItem(itemId,item.getAmount(),state.isEmpty()?null:state.instanceId());
            setSlot(t,selector,worn,slot);
            refusal=store(p,rows);
        }catch(IllegalArgumentException invalid){return "Your preset data could not be read.";}
        return refusal;
    }
    /** One augmented item cannot occupy two saved slots: a new placement moves its selector, never the item. */
    private static void setSlot(Template t,Native950Containers.PresetItem selector,boolean worn,int slot){
        if(selector.instance!=null){
            for(Native950Containers.PresetItem[] rows:new Native950Containers.PresetItem[][]{t.carried,t.worn})
                for(int i=0;i<rows.length;i++)if(rows[i]!=null&&selector.instance.equals(rows[i].instance))rows[i]=null;
        }
        (worn?t.worn:t.carried)[slot]=selector;
    }
    public static String toggleInventory(Player p,int index){return edit(p,index,1,false,-1,-1);}
    public static String toggleEquipment(Player p,int index){return edit(p,index,2,false,-1,-1);}
    public static String remove(Player p,int index,boolean worn,int slot,int id){return edit(p,index,3,worn,slot,id);}
    private static String edit(Player p,int index,int action,boolean worn,int slot,int id){
        String refusal=ready(p,index);if(refusal!=null)return refusal;
        try{
            Template[] rows=read(p);Template t=rows[index];
            if(action==0)rows[index]=new Template();
            else if(action==1)t.inventory=!t.inventory;
            else if(action==2)t.equipment=!t.equipment;
            else {Native950Containers.PresetItem[] items=worn?t.worn:t.carried;
                if(!t.saved||slot<0||slot>=items.length||items[slot]==null||items[slot].id!=id)return "That preset slot has changed.";
                items[slot]=null;}
            return store(p,rows);
        }catch(IllegalArgumentException invalid){return "Your preset data could not be read.";}
    }
    public static String load(Player p,int index){return load(p,index,0);}
    public static String load(Player p,int index,int mode){return load(p,index,mode,()->true);}
    public static String load(Player p,int index,int mode,BooleanSupplier bankAvailable){
        String refusal=ready(p,index);if(refusal!=null)return refusal;
        if(mode<0||mode>2||bankAvailable==null||!bankAvailable.getAsBoolean())return "That bank preset is not available here.";
        try{
            byte[] before=Native950FeatureState.stored(p).get(TAG);Template t=decode(before)[index];
            if(!t.saved)return "Save this preset before loading it.";
            boolean inventory=mode==1||mode==0&&t.inventory,equipment=mode==2||mode==0&&t.equipment;
            boolean familiar=mode==0&&Native950BankFamiliarPreset.enabled(p,index); // BIG8P2 bankui: the preset's beast of burden checkbox
            if(!inventory&&!equipment&&familiar)return Native950BankFamiliarPreset.load(p,bankAvailable);
            if(!inventory&&!equipment)return "Select inventory or equipment before loading this preset.";
            Native950Containers containers=Native950Skilling.containers(p);WorldTile position=new WorldTile(p);
            Native950Containers.PresetChange change=containers.preparePresetLoad(t.carried,t.worn,inventory,equipment,id->bankId(containers,id),Native950BankPresets::similar,
                    Native950BankFamiliarPreset.exactMatching(p)); // BIG8P2 bankui: partial loads, similar items, Exact Matching
            if(change.result.moved==0)return change.result.reason;
            refusal=equipmentRequirements(p,change.nextEquipment);if(refusal!=null)return refusal;
            for(int slot=0;slot<28;slot++){
                Item old=change.beforeInventory[slot],next=change.nextInventory[slot];if(Native950ItemState.same(old,next))continue;
                if(old!=null&&!p.getControlerManager().canDeleteInventoryItem(old.getId(),old.getAmount()))return "You cannot bank that inventory item here.";
                if(next!=null&&!p.getControlerManager().canAddInventoryItem(next.getId(),next.getAmount()))return "You cannot withdraw that inventory item here.";
            }
            for(int slot=0;slot<19;slot++){
                Item old=change.beforeEquipment[slot],next=change.nextEquipment[slot];if(Native950ItemState.same(old,next))continue;
                if(old!=null&&(!Native950EquipmentActions.cacheAllowsRemoval(Native950CacheItems.definition(old.getId()))
                        ||!p.getControlerManager().canRemoveEquip(slot,old.getId())))return "You cannot remove that equipment here.";
                if(next!=null&&(!p.getControlerManager().canEquip(slot,next.getId())
                        ||!p.getControlerManager().canAddInventoryItem(next.getId(),next.getAmount())))return "You cannot equip that preset item here.";
            }
            refusal=ready(p,index);if(refusal!=null)return refusal;
            if(Native950Skilling.containers(p)!=containers||!position.matches(p)||!Arrays.equals(before,Native950FeatureState.stored(p).get(TAG))
                    ||!bankAvailable.getAsBoolean())return "Your preset, location or bank changed before loading.";
            refusal=equipmentRequirements(p,change.nextEquipment);if(refusal!=null)return refusal;
            // The availability callback is read-only in the UI, but recheck ordinary session state after it.
            refusal=ready(p,index);if(refusal!=null||!position.matches(p))return refusal==null?"You moved before the preset loaded.":refusal;
            if(Native950Skilling.containers(p)!=containers||!Arrays.equals(before,Native950FeatureState.stored(p).get(TAG)))return "Your preset state changed before loading.";
            Native950Containers.Result result=change.commit();if(result.moved==0)return result.reason;
            p.getAppearence().generateAppearenceData();Native950MeleeGear.refreshLifeBonus(p);
            reportMissing(p,change.missing); // BIG8P2 bankui
            if(familiar){String bob=Native950BankFamiliarPreset.load(p,bankAvailable);if(bob!=null)p.sendMessage(bob);} // BIG8P2 bankui
            return null;
        }catch(IllegalArgumentException|IllegalStateException invalid){return invalid.getMessage()==null?"That preset cannot be loaded.":invalid.getMessage();}
    }
    /**
     * BIG8P2 bankui (wiki "Bank preset"): "a chatbox message is displayed stating there was an issue with a list of all
     * items that could not be found as additional, filtered messages."
     */
    static void reportMissing(Player p,List<Native950Containers.PresetItem> missing){
        if(missing==null||missing.isEmpty())return;
        p.sendMessage("There was an issue loading your preset. The following items could not be found:");
        Map<Integer,Long> totals=new LinkedHashMap<>();
        for(Native950Containers.PresetItem row:missing)totals.merge(row.id,(long)row.amount,Long::sum);
        for(Map.Entry<Integer,Long> row:totals.entrySet()){
            ItemDefinitions d=Native950CacheItems.definition(row.getKey());
            p.sendMessage((d==null?"Item "+row.getKey():d.getName())+(row.getValue()>1?" x "+row.getValue():""));
        }
    }
    private static final java.util.regex.Pattern DOSE=java.util.regex.Pattern.compile("^(.+) [(]([1-9])[)]$");
    private static volatile Map<String,int[]> doseIndex;
    /**
     * Lower doses of the same vial, highest first: the wiki's "similar item" (Bank, Presets) as the 2018 preset update
     * put it - "Withdraw a lower dose of a vial if you're out of the specific dose that is set in your preset".
     */
    static int[] similar(int id){
        ItemDefinitions d=Native950CacheItems.definition(id);
        if(d==null||d.noted||d.getName()==null)return new int[0];
        java.util.regex.Matcher m=DOSE.matcher(d.getName());
        if(!m.matches())return new int[0];
        int dose=Integer.parseInt(m.group(2));
        int[] list=doses().get(m.group(1));
        if(list==null)return new int[0];
        List<Integer> lower=new ArrayList<>();
        for(int other:list){ItemDefinitions o=Native950CacheItems.definition(other);java.util.regex.Matcher om=o==null?null:DOSE.matcher(o.getName());
            if(om!=null&&om.matches()&&Integer.parseInt(om.group(2))<dose)lower.add(other);}
        int[] out=new int[lower.size()];for(int i=0;i<out.length;i++)out[i]=lower.get(i);return out;
    }
    private static Map<String,int[]> doses(){
        Map<String,int[]> index=doseIndex;
        if(index!=null)return index;
        synchronized(Native950BankPresets.class){
            if(doseIndex!=null)return doseIndex;
            Map<String,TreeMap<Integer,Integer>> byName=new HashMap<>();
            for(int id=0;id<70000;id++){
                ItemDefinitions d;
                try{d=Native950CacheItems.definition(id);}catch(RuntimeException missing){continue;}
                if(d==null||d.noted||d.getName()==null||d.lendTemplateId>=0)continue;
                java.util.regex.Matcher m=DOSE.matcher(d.getName());
                if(!m.matches())continue;
                byName.computeIfAbsent(m.group(1),k->new TreeMap<Integer,Integer>(Collections.reverseOrder())).putIfAbsent(Integer.parseInt(m.group(2)),id);
            }
            Map<String,int[]> built=new HashMap<>();
            for(Map.Entry<String,TreeMap<Integer,Integer>> row:byName.entrySet()){
                int[] ids=new int[row.getValue().size()];int i=0;for(int value:row.getValue().values())ids[i++]=value;built.put(row.getKey(),ids);
            }
            doseIndex=built;return built;
        }
    }
    private static String equipmentRequirements(Player p,Item[] rows){
        Native950EquipmentTypes.Type[] types=new Native950EquipmentTypes.Type[rows.length];
        for(int slot=0;slot<rows.length;slot++)if(rows[slot]!=null){
            if(rows[slot].getId()==Native950BroochOfTheGods.NEW)return "Wear your new Brooch of the Gods once before equipping it through a preset.";
            if(rows[slot].getId()==Native950GraceOfTheElves.NEW)return "Wear your new Grace of the Elves once before equipping it through a preset.";
            types[slot]=Native950EquipmentTypes.resolve(rows[slot].getId());Native950EquipmentTypes.Type type=types[slot];
            if(type==null||type.slot!=slot)return "A preset item no longer has the required equipment slot.";
            if(!type.genderSupported(p.getAppearence().isMale()))return "A preset item does not support your current character model.";
            String missing=Native950EquipmentActions.missingRequirementsFromXp(type.requirements,p.getSkills()::getXp);if(missing!=null)return missing;
            String quest=Native950QuestHooks.equipRefusal(p,rows[slot].getId());if(quest!=null)return quest; // QUESTS100: quest-locked gear
            String crafted=Native950NecromancyCrafted.equipRefusal(p,rows[slot].getId());if(crafted!=null)return crafted; // SKILLS11P2 necromancy: crafted-once gear via presets
        }
        return equipmentConflicts(types);
    }
    static String equipmentConflicts(Native950EquipmentTypes.Type[] types){
        // The cache occupied-slot list includes the item's own slot; only another occupied slot conflicts.
        for(int slot=0;slot<types.length;slot++)if(types[slot]!=null)for(int conflict:types[slot].conflictSlots())
            if(conflict!=slot&&conflict>=0&&conflict<types.length&&types[conflict]!=null)return "The preset contains conflicting equipment.";
        return null;
    }
    private static int bankId(Native950Containers containers,int id){
        ItemDefinitions definition=Native950CacheItems.definition(id);
        if(!Native950Banking.bankable(definition)||containers.itemType(id)==null)throw new IllegalArgumentException("A preset item cannot be banked.");
        if(!definition.noted)return id;
        ItemDefinitions base=Native950CacheItems.definition(definition.certId);
        if(base==null||base.noted||base.certId!=id||definition.certTemplateId<0||definition.stackable!=1
                ||!Native950Banking.bankable(base)||containers.itemType(base.getId())==null)
            throw new IllegalArgumentException("A preset bank-note link is not valid in the current cache.");
        return base.getId();
    }
    private static String ready(Player p,int index){
        if(p==null||!p.isNative950()||index<0||index>=COUNT)return "That preset is not available.";
        Native950Containers c=Native950Skilling.containers(p);
        if(c==null||!c.ownsInventory(p)||!p.isActive()||p.hasFinished()||p.isDead()||p.isLocked()
                ||p.getRealChannel()==null||!p.getRealChannel().isActive()||p.hasTeleported()||p.getNextWorldTile()!=null
                ||p.isNative950ForceMovementActive()||Boolean.TRUE.equals(p.getTemporaryAttributtes().get("teleporting")))
            return "You cannot change bank presets right now.";
        return null;
    }
    private static Native950Containers.PresetItem[] capture(Item[] items){
        Native950Containers.PresetItem[] rows=new Native950Containers.PresetItem[items.length];
        for(int i=0;i<items.length;i++)if(items[i]!=null){Native950ItemState state=Native950ItemState.capture(items[i]);
            rows[i]=new Native950Containers.PresetItem(items[i].getId(),items[i].getAmount(),state.isEmpty()?null:state.instanceId());}
        return rows;
    }
    private static Template[] read(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
    private static Template[] decode(byte[] data){
        Template[] result=new Template[COUNT];for(int i=0;i<COUNT;i++)result[i]=new Template();if(data==null)return result;
        if(data.length>Native950FeatureState.MAX_FIELD_BYTES)throw new IllegalArgumentException("Preset data exceeds its bound.");
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(data))){
            if(in.readInt()!=MAGIC||in.readUnsignedByte()!=VERSION||in.readUnsignedByte()!=COUNT)throw new IOException();
            for(Template t:result){int flags=in.readUnsignedByte();if((flags&~7)!=0)throw new IOException();t.saved=(flags&1)!=0;t.inventory=(flags&2)!=0;t.equipment=(flags&4)!=0;
                if(t.saved){Set<UUID> instances=new HashSet<>();readRows(in,t.carried,instances);readRows(in,t.worn,instances);}}
            if(in.available()!=0)throw new IOException();return result;
        }catch(IOException|IllegalArgumentException invalid){throw new IllegalArgumentException("Your preset data could not be read.");}
    }
    private static void readRows(DataInputStream in,Native950Containers.PresetItem[] rows,Set<UUID> instances)throws IOException{
        int count=in.readUnsignedByte();if(count>rows.length)throw new IOException();
        for(int i=0;i<count;i++){int slot=in.readUnsignedByte(),id=in.readInt(),amount=in.readInt(),kind=in.readUnsignedByte();
            if(slot>=rows.length||rows[slot]!=null||kind>1)throw new IOException();
            UUID uuid=kind==0?null:new UUID(in.readLong(),in.readLong());if(uuid!=null&&!instances.add(uuid))throw new IOException();
            rows[slot]=new Native950Containers.PresetItem(id,amount,uuid);
        }
    }
    private static String store(Player p,Template[] rows){
        try{
            ByteArrayOutputStream buffer=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(buffer);
            out.writeInt(MAGIC);out.writeByte(VERSION);out.writeByte(COUNT);
            for(Template t:rows){out.writeByte((t.saved?1:0)|(t.inventory?2:0)|(t.equipment?4:0));if(t.saved){writeRows(out,t.carried);writeRows(out,t.worn);}}
            out.close();byte[] data=buffer.toByteArray();decode(data);Native950FeatureState.put(p,TAG,data);return null;
        }catch(IOException impossible){throw new AssertionError(impossible);}
        catch(IllegalArgumentException full){return "Preset storage is full or unavailable; reset an unused preset before saving.";}
    }
    private static void writeRows(DataOutputStream out,Native950Containers.PresetItem[] rows)throws IOException{
        int count=0;for(Native950Containers.PresetItem row:rows)if(row!=null)count++;out.writeByte(count);
        for(int slot=0;slot<rows.length;slot++)if(rows[slot]!=null){Native950Containers.PresetItem row=rows[slot];
            out.writeByte(slot);out.writeInt(row.id);out.writeInt(row.amount);out.writeByte(row.instance==null?0:1);
            if(row.instance!=null){out.writeLong(row.instance.getMostSignificantBits());out.writeLong(row.instance.getLeastSignificantBits());}}
    }
}
