package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.*;
import java.util.*;

/** Length-delimited optional feature state appended after the historical version-5 music tail.
 * Unknown fields survive a load/save. A bad bounded field cannot shift the following field.
 * No files or sidecar stores: this state participates in the character's atomic checkpoint.
 */
public final class Native950FeatureState {
    private static final Object KEY=new Object();
    private static final int MAGIC=0x4e393546, VERSION=1;
    public static final int MILL=1, BANK_PREFERENCES=3, MAX_FIELDS=128, MAX_FIELD_BYTES=16384, MAX_BYTES=196608;
    public static final Native950FeatureState EMPTY=new Native950FeatureState(Collections.emptyMap());
    private final Map<Integer,byte[]> fields;
    private Native950FeatureState(Map<Integer,byte[]> source) {
        TreeMap<Integer,byte[]> copy=new TreeMap<>(); int size=8;
        for(Map.Entry<Integer,byte[]> row:source.entrySet()) {
            int tag=row.getKey(); byte[] bytes=row.getValue();
            if(tag<1||tag>65535||bytes==null||bytes.length>fieldLimit(tag))
                throw new IllegalArgumentException("Invalid feature field");
            size+=6+bytes.length; copy.put(tag,bytes.clone());
        }
        if(copy.size()>MAX_FIELDS||size>MAX_BYTES) throw new IllegalArgumentException("Feature state too large");
        fields=Collections.unmodifiableMap(copy);
    }
    private static int fieldLimit(int tag){return tag==Native950AchievementEvents.TAG?Native950AchievementEvents.MAX_BYTES:tag==Native950HousingState.TAG?32768:tag==Native950BossState.TAG?Native950BossState.FIELD_BOUND:tag==Native950BossRewardContainers.TAG?8192:MAX_FIELD_BYTES;}
    public byte[] get(int tag) {byte[] data=fields.get(tag);return data==null?null:data.clone();}
    public Native950FeatureState with(int tag,byte[] data) {
        Map<Integer,byte[]> copy=new TreeMap<>(fields);
        if(data==null)copy.remove(tag);else copy.put(tag,data);
        return new Native950FeatureState(copy);
    }
    public static Native950FeatureState stored(Player player) {
        Object state=player.getTemporaryAttributtes().get(KEY);
        return state instanceof Native950FeatureState?(Native950FeatureState)state:EMPTY;
    }
    public static void put(Player player,int tag,byte[] value) {
        player.getTemporaryAttributtes().put(KEY,stored(player).with(tag,value));
    }
    /** Death seam: {@code Entity.reset(true)} empties the temporary attributes this state lives in,
     * so a player who died and then logged out dropped every feature tag they had not rewritten
     * since - including other streams' tags this build does not know how to regenerate. */
    private static final class ResetSnapshot {
        final Native950FeatureState features;
        final long[] bonfire;
        ResetSnapshot(Native950FeatureState features,long[] bonfire) {
            this.features=features;this.bonfire=bonfire.clone();
        }
    }
    public static Object snapshotAcrossReset(Player player) {
        if(player==null)return null;
        if(player.isNative950())return new ResetSnapshot(
                stored(player).with(Native950FiremakingState.TAG,Native950FiremakingState.capture(player)),
                Native950Bonfire.snapshot(player));
        return player.getTemporaryAttributtes().get(KEY);
    }
    public static void restoreAfterReset(Player player,Object kept) {
        if(player==null)return;
        ResetSnapshot snapshot=kept instanceof ResetSnapshot?(ResetSnapshot)kept:null;
        Native950FeatureState features=snapshot!=null?snapshot.features:
                kept instanceof Native950FeatureState?(Native950FeatureState)kept:null;
        if(features==null)return;
        player.getTemporaryAttributtes().put(KEY,features);
        if(player.isNative950()){
            Native950FiremakingState.restore(player,features.get(Native950FiremakingState.TAG));
            Native950FiremakingBoosts.pushRestoredFirelighter(player);
            // Bonfire health boosts persist through death, but keep their existing absolute/offline-running expiry.
            if(snapshot!=null){Native950Bonfire.restore(player,snapshot.bonfire);Native950Bonfire.pushRestoredBoost(player);}
        }
    }
    public static Native950FeatureState capture(Player player) {
        int[] mill=Native950QuestIngredients.snapshot(player);
        Native950FeatureState state=stored(player).with(MILL,mill[0]==0&&mill[1]==0?null:new byte[]{(byte)mill[0],(byte)mill[1]})
                .with(BANK_PREFERENCES,player.getBank().isLeavePlaceHolders()?new byte[]{1}:null)
                .with(Native950PotionTimers.TAG,Native950PotionTimers.capture(player))
                .with(Native950LunarCombat.SAVE_TAG,Native950LunarCombat.captureShield(player))
                .with(Native950FiremakingState.TAG,Native950FiremakingState.capture(player));
        // Shop shelves are the one optional block that can be large; if the envelope is already
        // full the shelves are dropped (they come back at base stock) rather than failing the save.
        byte[] shelves=Native950ShopShelves.capture(player);
        if(shelves==null)return state.with(Native950ShopShelves.TAG,null);
        try{return state.with(Native950ShopShelves.TAG,shelves);}
        catch(IllegalArgumentException tooLarge){return state.with(Native950ShopShelves.TAG,null);}
    }
    /** Records this snapshot as the player's current feature state, re-applying nothing.
     * A MID-SESSION checkpoint (Native950LifeSigns commits its cooldown this way) wants only this:
     * {@link #restore} is the login path and re-applies every block, which for the shop shelves
     * means forgetting the live ones and rebuilding only those the saved block's bounds held. */
    public void commit(Player player) {
        player.getTemporaryAttributtes().put(KEY,this);
    }
    public void restore(Player player) {
        commit(player);
        Native950PotionTimers.restore(player,get(Native950PotionTimers.TAG));
        Native950LunarCombat.restoreShield(player,get(Native950LunarCombat.SAVE_TAG));
        Native950FiremakingState.restore(player,get(Native950FiremakingState.TAG));
        Native950ShopShelves.restore(player,get(Native950ShopShelves.TAG));
        byte[] bank=get(BANK_PREFERENCES);
        player.getBank().restoreNativePlaceholders(bank!=null&&bank.length==1&&bank[0]==1);
        byte[] mill=get(MILL);
        if(mill!=null&&mill.length==2&&mill[0]>=0&&mill[0]<=1&&mill[1]>=0&&mill[1]<=30)
            Native950QuestIngredients.restore(player,new int[]{mill[0],mill[1]});
        else Native950QuestIngredients.restore(player,new int[2]);
    }
    public void encode(DataOutputStream out)throws IOException {
        // Keeping an empty extension absent preserves the byte layout of all existing profiles.
        if(fields.isEmpty())return;
        out.writeInt(MAGIC);out.writeShort(VERSION);out.writeShort(fields.size());
        for(Map.Entry<Integer,byte[]> row:fields.entrySet()) {
            out.writeShort(row.getKey());out.writeInt(row.getValue().length);out.write(row.getValue());
        }
    }
    /** A character checkpoint must not turn unreadable economic custody into an empty feature tail. */
    static final class CustodyException extends IOException {
        CustodyException(String message){super(message);}
        CustodyException(IOException cause){super("Invalid saved feature custody; original profile retained",cause);}
    }
    /** Historical direct decoder retains bounded non-economic field recovery for standalone callers. */
    public static Native950FeatureState decode(DataInputStream in)throws IOException {return decode(in,false);}
    /** Full character loads are strict about the envelope: an earlier bad length can hide housing or escrow. */
    static Native950FeatureState decodeSaved(DataInputStream in)throws IOException {
        try{return decode(in,true);}catch(CustodyException failure){throw failure;}
        catch(IOException failure){throw new CustodyException(failure);}
        catch(IllegalArgumentException failure){throw new CustodyException(new IOException("Invalid feature state",failure));}
    }
    private static Native950FeatureState decode(DataInputStream in,boolean custody)throws IOException {
        if(in.available()==0)return EMPTY; // Profiles written before optional features had no extension.
        if(in.readInt()!=MAGIC||in.readUnsignedShort()!=VERSION){if(custody)throw new CustodyException("Unknown saved feature header");return EMPTY;}
        int count=in.readUnsignedShort(),total=8;
        if(count>MAX_FIELDS){if(custody)throw new CustodyException("Too many saved feature fields");return EMPTY;}
        Map<Integer,byte[]> fields=new TreeMap<>();
        for(int i=0;i<count;i++) {
            if(in.available()<6){if(custody)throw new CustodyException("Truncated saved feature metadata");break;}
            int tag=in.readUnsignedShort(),length=in.readInt();
            if(length<0||length>in.available()||length>fieldLimit(tag)||total+6+length>MAX_BYTES){
                if(custody||tag==Native950HousingState.TAG)throw new CustodyException("Invalid saved feature "+tag+" length");break;
            }
            byte[] data=new byte[length];in.readFully(data);total+=6+length;
            if(tag==0||fields.containsKey(tag)){
                if(custody||tag==Native950HousingState.TAG)throw new CustodyException("Invalid or duplicate saved feature "+tag);continue;
            }
            if(tag==MILL&&(length!=2||data[0]<0||data[0]>1||data[1]<0||data[1]>30))continue;
            if(tag==BANK_PREFERENCES&&(length!=1||data[0]<0||data[0]>1))continue;
            if(tag==Native950LunarCombat.SAVE_TAG&&!Native950LunarCombat.validSavedShield(data))continue;
            if(tag==Native950HousingState.TAG)try{Native950HousingState.validateSaved(data);}catch(IOException invalid){throw new CustodyException(invalid);}
            if(tag==9)Native950MetalBank.validateSaved(data);
            if(tag==Native950CurrencyPouch.TAG)try{Native950CurrencyPouch.validateSaved(data);}catch(IOException invalid){throw new CustodyException(invalid);} // CURRENCYPOUCH
            if(tag==Native950PremiumCurrencyPouch.TAG)try{Native950PremiumCurrencyPouch.decode(data);}catch(IOException invalid){throw new CustodyException(invalid);}
            if(tag==Native950ActionBar.TAG&&!Native950ActionBar.validSaved(data))continue;
            if(tag==14)Native950Clues.validateSaved(data);
            if(tag==327)Native950MediumClues.validateSaved(data);
            if(tag==329)Native950HardClues.validateSaved(data);
            if(tag==334)Native950EliteClues.validateSaved(data);
            if(tag==339)Native950MasterClues.validateSaved(data);
            if(tag==Native950PotionTimers.TAG)try{Native950PotionTimers.validateSaved(data);}catch(IOException corrupt){continue;}
            if(tag==Native950ShopShelves.TAG)try{Native950ShopShelves.validateSaved(data);}catch(IOException corrupt){continue;}
            if(tag==Native950QuestAux.TAG&&!Native950QuestAux.validSaved(data))continue; // QUESTS100: a corrupt quest sub-state field is dropped alone
            if(tag==Native950PofState.TAG&&!Native950PofState.validSaved(data)){
                boolean future=length>0&&length<=Native950PofState.MAX_BYTES&&(data[0]&255)>Native950PofState.VERSION;
                if(!future||custody)throw new CustodyException("Unsupported or invalid saved farm custody; original profile retained");
            } // Future farms remain opaque to standalone tools; login refuses rather than reinitializing animals.
            if(tag==Native950DivinationHall.TAG&&!Native950DivinationHall.validSaved(data))continue; // SKILLS11 divination: a corrupt Hall of Memories field is dropped alone
            if(tag==Native950DivinationPorter.TAG&&!Native950DivinationPorter.validSaved(data))continue; // SKILLS11 divination: sign of the porter charges
            if(tag==Native950DivinationMemorial.TAG&&!Native950DivinationMemorial.validSaved(data))continue; // SKILLS11P2 divination: Memorial to Guthix
            if(tag==Native950MoneyPouch.SAVE_TAG&&!Native950MoneyPouch.validSavedHigh(data)){if(custody)throw new CustodyException("Invalid saved money pouch");continue;} // COINS64: coins are custody
            if(tag==Native950PofGuild.TAG&&!Native950PofGuild.validSaved(data))continue; // BIG8P2 pof: a corrupt Farming Guild field is dropped alone
            if(tag==Native950HerbloreBoosts.TAG&&!Native950HerbloreBoosts.validSaved(data))continue; // SKILLS11 herblore: Wasteless Herblore flag (tag 150)
            if(tag==Native950WeaponPoison.TAG&&!Native950WeaponPoison.validSaved(data))continue; // SKILLS11P2 herblore: weapon poison timer (tag 151)
            if(tag==Native950HerbloreRowan.TAG&&!Native950HerbloreRowan.validSaved(data))continue; // SKILLS15 herblore: Granny Rowan introduction stage (tag 355); a corrupt field is dropped alone
            if(tag==Native950AnachroniaCamp.TAG&&!Native950AnachroniaCamp.validSaved(data))continue; // Giles's base camp tutorial stage (tag 371); a corrupt field is dropped alone
            if(tag==Native950ChristmasActions.TAG&&!Native950ChristmasActions.validSaved(data))continue; // Christmas Village spirit/paper/NSSS/postbox state (tag 480)
            if(tag==Native950WarsRetreatState.TAG&&!Native950WarsRetreatState.validSaved(data))continue; // War's Retreat hub state (tag 392); a corrupt field is dropped alone
            if(tag==Native950SmithingBoosts.TAG&&!Native950SmithingBoosts.validSaved(data))continue; // SKILLS11 smithing: ring of forging charges; a corrupt field is dropped alone
            if(tag==Native950SmithingMasterwork.TAG&&!Native950SmithingMasterwork.validSaved(data))continue; // SKILLS11P2 smithing: masterwork/efficiency/overheat flags (tag 146)
            if(tag==Native950SmithingWorkshop.TAG&&!Native950SmithingWorkshop.validSaved(data))continue; // SKILLS11P2 smithing: Artisans' Workshop respect + rewards (tag 147)
            if(tag==Native950SmithingSkills15Swords.TAG&&!Native950SmithingSkills15Swords.validSaved(data))continue; // SKILLS15 smithing: ceremonial sword order/bonus flags (tag 325)
            if(tag==Native950ConstructionFort.TAG&&!Native950ConstructionFort.validSaved(data))continue; // SKILLS11 construction: a corrupt fort field is dropped alone
            if(tag==Native950ConstructionContracts.TAG&&!Native950ConstructionContracts.validSaved(data))continue; // SKILLS11 construction: contracts/credits
            if(tag==Native950ConstructionPlankBox.TAG&&!Native950ConstructionPlankBox.validSaved(data))continue; // SKILLS11 construction: plank box
            if(tag==Native950ConstructionFortBenefits.TAG&&!Native950ConstructionFortBenefits.validSaved(data))continue; // SKILLS11P2 construction: Town Hall rested experience (tag 138)
            if(tag==Native950MagicBooks.TAG&&!Native950MagicBooks.validSaved(data))continue; // SKILLS11 magic: a corrupt spellbook field is dropped alone
            if(tag==Native950PrayerAttuned.TAG&&!Native950PrayerAttuned.validSaved(data))continue; // SKILLS11P2 prayer: attuned ectoplasmator charges (tag 160)
            if(tag==Native950SlayerRewards.TAG&&!Native950SlayerRewards.validSaved(data))continue; // SKILLS11 slayer: a corrupt Slayer Rewards field is dropped alone
            if(tag==Native950HunterBigGame.TAG&&!Native950HunterBigGame.validSaved(data))continue; // SKILLS11P2 hunter: Big Game Hunter marks (tag 125); a corrupt field is dropped alone
            if(tag==Native950HunterCharmSprites.TAG&&!Native950HunterCharmSprites.validSaved(data))continue; // SKILLS11P2 hunter: charm sprite catch counts (tag 126)
            if(tag==Native950SlayerMasks.TAG&&!Native950SlayerMasks.validSaved(data))continue; // SKILLS11P2 slayer: a corrupt Slayer mask field is dropped alone
            if(tag==Native950SlayerHelmetFusing.TAG&&!Native950SlayerHelmetFusing.validSaved(data))continue; // SKILLS11P2 slayer: fused-helm ring charges
            if(tag==Native950BossState.TAG&&!Native950BossState.validSaved(data))continue; // bounded boss progress; unknown versions remain opaque
            if(tag==Native950Achievements.TAG)try{Native950Achievements.validateSaved(data);}catch(IllegalArgumentException invalid){throw new CustodyException("Invalid saved achievement history");}
            if(tag==Native950AchievementEvents.TAG)try{Native950AchievementEvents.validateSaved(data);}catch(IllegalArgumentException invalid){throw new CustodyException("Invalid saved achievement events");}
            if(tag==Native950BossRewardContainers.TAG)try{Native950BossRewardContainers.validateSaved(data);}catch(IOException invalid){throw new CustodyException(invalid);}
            if(tag==Native950BroochOfTheGods.TAG&&!Native950BroochOfTheGods.valid(data))throw new CustodyException("Invalid brooch storage");
            if(tag==Native950LuckPotions.TAG&&!Native950LuckPotions.valid(data))throw new CustodyException("Invalid luck potion timers");
            if(tag==Native950SkillPortals.TAG&&!Native950SkillPortals.valid(data))throw new CustodyException("Invalid skill portal attunements");
                if(tag==Native950GraceOfTheElves.TAG&&!Native950GraceOfTheElves.validSaved(data))throw new CustodyException("Invalid Grace enchantment/settings");
                if(tag==Native950Nexus.TAG&&!Native950Nexus.validSaved(data))throw new CustodyException("Invalid saved nexus custody");
            if(tag==Native950NecromancyStorage.TAG_CONTAINERS)try{Native950NecromancyStorage.validateContainers(data);}catch(IOException invalid){throw new CustodyException(invalid);} // SKILLS11 necromancy: ritual chest + focus storage (tag 140) are item custody
            if(tag==Native950FamiliarScrollStore.TAG&&!Native950FamiliarScrollStore.validSaved(data))throw new CustodyException("Invalid saved familiar scrolls"); // SKILLS11P2 summoning: stored scrolls (tag 115) are item custody
            if(tag==Native950NecromancyStorage.TAG_PROGRESS&&!Native950NecromancyStorage.validProgress(data))continue; // SKILLS11 necromancy: a corrupt moth/crafted block (tag 141) is dropped alone
            if(tag==Native950NecromancyUngael.TAG&&!Native950NecromancyUngael.validSaved(data))continue; // SKILLS11P2 necromancy: a corrupt Ungael site block (tag 142) is dropped alone
            if(tag==Native950Kingdom.TAG&&!Native950Kingdom.validSaved(data))continue; // NPCSPAWNS3 kingdom: a corrupt Miscellania kingdom field (tag 170) is dropped alone
            if(tag==Native950HunterYaktwee.TAG&&!Native950HunterYaktwee.validSaved(data))throw new CustodyException("Invalid saved Yaktwee bag custody");
            if(tag==Native950DgRing.TAG&&!Native950DgRing.validSaved(data)&&(data.length==0||data[0]==1))throw new CustodyException("Invalid saved Ring of Kinship token custody");
            if(tag==Native950CraftingMasterwork.TAG&&!Native950CraftingMasterwork.validSaved(data))throw new CustodyException("Invalid saved Crafting achievement progress");
            if(tag==Native950CraftingPerks.TAG&&!Native950CraftingPerks.validSaved(data))throw new CustodyException("Invalid saved artificer gem custody");
            if(tag==Native950CraftingGemBags.TAG&&!Native950CraftingGemBags.validSaved(data))throw new CustodyException("Invalid saved gem bag custody");
            if(tag==Native950RunecraftingPouchTxn.TAG&&!Native950RunecraftingPouchTxn.validSaved(data))throw new CustodyException("Invalid saved massive pouch custody");
            if(tag==Native950InventionMachines.TAG&&!Native950InventionMachines.validSaved(data))throw new CustodyException("Invalid saved Invention machine custody");
            if(tag==Native950InventionDeviceState.TAG&&!Native950InventionDeviceState.validSaved(data))throw new CustodyException("Invalid saved Invention device custody");
            // Purchased upgrades, stored herbs and consumed supplies must not reset on load.
            if(tag==Native950DropCleaners.TAG&&!Native950Herbicide.validSaved(data))throw new CustodyException("Invalid saved Herbicide settings");
            if(tag==Native950Dnd.TAG&&!Native950HerbloreBag.validSaved(data))throw new CustodyException("Invalid saved herb bag custody");
            if(tag==Native950ProteanBoosts.TAG&&!Native950ProteanBoosts.validSaved(data))throw new CustodyException("Invalid saved protean consumable duration");
            if(tag==Native950CraftingAction.THREAD_TAG&&!Native950CraftingAction.validThreadSaved(data))throw new CustodyException("Invalid saved Crafting thread remainder");
            fields.put(tag,data);
        }
        if(custody&&in.available()!=0)throw new CustodyException("Trailing saved feature data");
        return new Native950FeatureState(fields);
    }
}
