package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.Channel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Finite native admin catalogue. No arbitrary commands, reflection, scripts or file paths. */
public final class Native950AdminActions {
    public static final int MAX_INPUT = 120;
    private static final int SEARCH_WINDOW = 512, SEARCH_RESULTS = 16;
    private static final Object BOOKMARK = new Object(), PREVIOUS_TILE = new Object();
    private static final Map<String, Action> ACTIONS = new LinkedHashMap<String, Action>();

    private interface Validator { String validate(String input); }
    private interface Run { String execute(Player player, Channel channel, String input); }

    public static final class Action {
        public final String id, category, label, description, prompt;
        public final boolean confirmation, opensUi;
        private final Validator validator;
        private final Run run;
        private Action(String id, String category, String label, String description, String prompt,
                       boolean confirmation, boolean opensUi, Validator validator, Run run) {
            this.id=id; this.category=category; this.label=label; this.description=description;
            this.prompt=prompt; this.confirmation=confirmation; this.opensUi=opensUi;
            this.validator=validator; this.run=run;
        }
    }

    private Native950AdminActions() { }

    static {
        add("self_status", "Character", "Character status", "Inspect life points, prayer, energy, combat and development overrides.", null, false,
                (p,c,s) -> status(p));
        add("self_heal", "Character", "Heal life points", "Restore your life points to your current maximum.", null, false,
                (p,c,s) -> { p.setHitpoints(p.getMaxHitpoints()); p.refreshHitPoints(); return "Life points restored."; });
        add("self_restore", "Character", "Restore all vitals", "Restore drained skills, life points, prayer and run energy; cure poison.", null, false,
                (p,c,s) -> { p.getSkills().restoreSkills(); p.setHitpoints(p.getMaxHitpoints()); p.refreshHitPoints();
                    p.getPrayer().restorePrayer(100000); p.setRunEnergy(100); p.getPoison().reset(); return "Skills and vitals restored; poison cured."; });
        add("self_prayer", "Character", "Restore prayer", "Restore prayer points without changing active prayers.", null, false,
                (p,c,s) -> { p.getPrayer().restorePrayer(100000); return "Prayer points restored."; });
        add("self_energy", "Character", "Restore run energy", "Refill your run energy to 100 percent.", null, false,
                (p,c,s) -> { p.setRunEnergy(100); return "Run energy restored."; });
        add("self_cure", "Character", "Cure poison", "Remove your current poison status.", null, false,
                (p,c,s) -> { p.getPoison().reset(); return "Poison cured."; });
        add("self_restore_skills", "Character", "Restore drained skills", "Restore current levels to saved experience levels; XP stays unchanged.", null, false,
                (p,c,s) -> { p.getSkills().restoreSkills(); return "Current skill levels restored."; });
        add("self_stop", "Character", "Stop actions and combat", "Cancel your skilling action, route, walk and outgoing combat target.", null, false,
                (p,c,s) -> { stop(p); return "Your actions, route and outgoing combat stopped."; });
        add("self_god_on", "Character", "Enable god mode", "Prevent incoming life-point loss for this login session.", null, false,
                (p,c,s) -> Native950GodMode.command(p,new String[]{"on"}));
        add("self_god_off", "Character", "Disable god mode", "Restore normal incoming damage and death behavior.", null, false,
                (p,c,s) -> Native950GodMode.command(p,new String[]{"off"}));
        add("self_damage", "Character", "Set outgoing damage multiplier", "Scale outgoing hits before normal boss defenses. Session only; 1 restores normal damage.", "Multiplier 1-1000", true,
                number(1,1000), (p,c,s) -> Native950GodMode.command(p,new String[]{"dmg",s}));
        add("self_damage_reset", "Character", "Restore normal damage", "Remove your development outgoing damage multiplier.", null, false,
                (p,c,s) -> Native950GodMode.command(p,new String[]{"dmg","off"}));

        add("travel_position", "Travel", "Tile and region information", "Show world coordinates, map square, local tile and collision.", null, false,
                (p,c,s) -> position(p));
        add("travel_coordinates", "Travel", "Teleport to coordinates", "Move to a loaded map tile. Solid tiles are refused; your previous tile is remembered.", "x y plane (for example: 3217 3258 0)", false,
                integers(new int[]{0,0,0},new int[]{16383,16383,3}),
                (p,c,s) -> { int[] a=ints(s); return teleport(p,new WorldTile(a[0],a[1],a[2])); });
        add("travel_offset", "Travel", "Move by tile offset", "Teleport a short offset from your current tile with collision checking.", "dx dy (-64 to 64 each)", false,
                integers(new int[]{-64,-64},new int[]{64,64}),
                (p,c,s) -> { int[] a=ints(s); return teleport(p,new WorldTile(p.getX()+a[0],p.getY()+a[1],p.getPlane())); });
        add("travel_plane", "Travel", "Change plane", "Move to the same coordinates on another plane if the tile is clear.", "Plane 0-3", false,
                number(0,3),(p,c,s) -> teleport(p,new WorldTile(p.getX(),p.getY(),Integer.parseInt(s))));
        add("travel_mark", "Travel", "Bookmark current tile", "Remember this tile until you log out. Replaces your previous bookmark.", null, false,
                (p,c,s) -> { p.getTemporaryAttributtes().put(BOOKMARK,new WorldTile(p)); return "Bookmarked "+tile(p)+" for this session."; });
        add("travel_bookmark", "Travel", "Return to bookmark", "Teleport to your session bookmark with collision checking.", null, false,
                (p,c,s) -> savedTeleport(p,BOOKMARK,"No tile is bookmarked yet."));
        add("travel_back", "Travel", "Return to previous tile", "Undo your last coordinate, offset, plane, preset or bookmark teleport.", null, false,
                (p,c,s) -> savedTeleport(p,PREVIOUS_TILE,"No previous admin teleport is recorded."));
        destination("lumbridge","Lumbridge bank",3217,3258,0);
        destination("burthorpe","Burthorpe",2922,3578,0);
        destination("menaphos","Menaphos lodestone",3216,2717,0);
        destination("anachronia","Anachronia base camp",5461,2339,0);
        destination("prifddinas","Prifddinas",2220,3300,1);
        destination("invention","Invention Guild",2970,3406,0);
        destination("archaeology","Archaeology Campus",3356,3394,0);
        destination("summoning","Taverley obelisk",2932,3447,0);
        destination("smithing","Lumbridge forge yard",3228,3255,0);
        destination("artisans","Artisans' Workshop",3055,3340,0);
        destination("crafting","Crafting Guild",2934,3283,0);
        destination("thieving","Ardougne market",2662,3310,0);
        destination("roguesden","Rogues' Den",3042,4959,0);
        destination("agility","Gnome agility course",2474,3437,0);
        destination("hefin","Hefin agility course",2176,3402,1);
        destination("mining","Varrock mining site",3285,3365,0);
        destination("lrc","Living Rock Caverns",3650,5110,0);
        destination("essence","Rune essence mine",2910,4830,0);
        destination("prayer","Varrock church",3253,3485,0);
        destination("ecto","Ectofuntus",3657,3520,0);

        add("inventory_inspect", "Items and equipment", "Inspect backpack", "List occupied slots, item IDs and amounts in your native backpack.", null, false,
                (p,c,s) -> inventory(p,false));
        add("equipment_inspect", "Items and equipment", "Inspect equipment", "List your native equipment slots, IDs and amounts.", null, false,
                (p,c,s) -> inventory(p,true));
        add("item_give", "Items and equipment", "Give backpack item", "Add a cache-valid item atomically; refuse insufficient space or stack capacity.", "Item ID and quantity (for example: 995 1000)", true,
                itemAmount(),(p,c,s) -> give(p,s,false));
        add("item_bank", "Items and equipment", "Give bank item", "Add a cache-valid item directly to your bank; refuse insufficient bank space.", "Item ID and quantity", true,
                itemAmount(),(p,c,s) -> give(p,s,true));
        add("item_remove", "Items and equipment", "Remove backpack item", "Consume the specified amount of an ordinary item from your backpack. This is saved.", "Item ID and quantity", true,
                itemAmount(),(p,c,s) -> { int[] a=ints(s); return containers(p).consumeItem(a[0],a[1])?"Removed "+a[1]+" of item "+a[0]+".":"Removal refused: quantity unavailable or item state protected."; });
        add("inventory_deposit", "Items and equipment", "Deposit entire backpack", "Move backpack items to your native bank with capacity checks.", null, true,
                (p,c,s) -> "Deposited "+containers(p).depositAll()+" backpack slot(s). Items that could not fit stay in your backpack.");
        add("bank_placeholders", "Items and equipment", "Remove bank placeholders", "Remove empty native bank placeholders while keeping actual items.", null, true,
                (p,c,s) -> "Removed "+containers(p).removeBankPlaceholders()+" bank placeholder(s).");
        add("item_inspect", "Items and equipment", "Inspect item definition", "Read the item's native name, stackability, equipment slot and inventory options.", "Item ID", false,
                number(0,Native950ItemCatalog.MAX_ITEM_ID),(p,c,s) -> itemInfo(p,Integer.parseInt(s)));
        add("item_search", "Items and equipment", "Search cache item names", "Search up to 512 cache IDs per request, with 16 results and a continuation cursor.", "Name fragment | starting ID (for example: rune | 1000)", false,
                Native950AdminActions::searchInput,(p,c,s) -> searchDefinitions("item",s));
        add("kit_skilling", "Items and equipment", "Give basic skilling tools", "Supply a bronze hatchet, bronze pickaxe and tinderbox atomically.", null, true,
                (p,c,s) -> kit(p,new Item[]{new Item(1351,1),new Item(1265,1),new Item(590,1)}));
        add("kit_ranged", "Items and equipment", "Give ranged test kit", "Supply the native ranged training kit if your backpack has space.", null, true,
                (p,c,s) -> Native950RangedTraining.supply(p)?"Ranged training kit supplied.":"Ranged kit refused: free enough backpack slots and verify native item availability.");

        add("skill_list", "Skills and combat", "Inspect all skill levels", "Show each skill's ID, current level, XP level and normal level cap.", null, false,
                (p,c,s) -> skillList(p));
        add("skill_set", "Skills and combat", "Set saved skill level", "Replace a skill's level and XP. Constitution stays at least 10; normal caps apply.", "Skill ID and level (for example: 0 99)", true,
                Native950AdminActions::skillInput,(p,c,s) -> { int[] a=ints(s); stop(p); p.getSkills().setXpWithoutRefresh(a[0],Skills.getXPForLevel(a[0],a[1])); p.getSkills().set(a[0],a[1]); return Skills.SKILL_NAME[a[0]]+" saved at level "+a[1]+"."; });
        add("skill_max", "Skills and combat", "Max all saved skills", "Set every skill to its normal cap and replace its saved XP. This changes progression.", null, true,
                (p,c,s) -> { stop(p); for(int i=0;i<Skills.SKILL_COUNT;i++){int level=Skills.getLevelCap(i);p.getSkills().setXpWithoutRefresh(i,Skills.getXPForLevel(i,level));p.getSkills().set(i,level);} return "All skills set to their normal caps."; });
        add("combat_status", "Skills and combat", "Combat diagnostics", "Inspect native combat target state, adrenaline, mode and experience settings.", null, false,
                (p,c,s) -> (p.getNative950Combat()==null?"Combat is not attached.":p.getNative950Combat().status())+" Adrenaline "+(Native950Abilities.adrenaline(p)/10.0)+"%. "+Native950CombatSettings.describe(p));
        add("combat_adrenaline", "Skills and combat", "Set adrenaline", "Set your native adrenaline within 0-100 percent.", "Adrenaline 0-100", false,
                number(0,100),(p,c,s) -> { Native950Abilities.setAdrenaline(p,Integer.parseInt(s)*10); return "Adrenaline set to "+(Native950Abilities.adrenaline(p)/10.0)+" percent."; });
        add("combat_reset", "Skills and combat", "Reset ability cooldowns", "Clear native ability cooldowns and temporary ability effects; adrenaline resets to zero.", null, false,
                (p,c,s) -> { stop(p); Native950Abilities.reset(p); return "Ability cooldowns, effects and adrenaline reset."; });
        add("combat_retaliate_on", "Skills and combat", "Enable auto-retaliate", "Enable auto-retaliate and publish the native HUD setting.", null, false,
                (p,c,s) -> { Native950AutoRetaliate.set(p,true); return Native950CombatSettings.describe(p); });
        add("combat_retaliate_off", "Skills and combat", "Disable auto-retaliate", "Disable auto-retaliate and publish the native HUD setting.", null, false,
                (p,c,s) -> { Native950AutoRetaliate.set(p,false); return Native950CombatSettings.describe(p); });
        add("combat_xp", "Skills and combat", "Choose combat experience", "Select the skills receiving combat experience; omitted combat styles retain their settings.", "attack strength defence ranged rangeddefence, or all", false,
                choices(true,"attack","strength","defence","ranged","rangeddefence","all"),
                (p,c,s) -> Native950CombatSettings.select(p,s.split(" ")));
        add("abilities_status", "Skills and combat", "Ability catalogue status", "Show the number of registered native abilities.", null, false,
                (p,c,s) -> Native950AbilityUnlocks.command(p,new String[0]));
        add("abilities_unlock", "Skills and combat", "Unlock implemented abilities", "Grant implemented ability unlocks to this saved character; equipment and skill requirements remain.", null, true,
                (p,c,s) -> Native950AbilityUnlocks.command(p,new String[]{"unlockall"}));
        add("bar_inspect", "Skills and combat", "Inspect action bar", "List configured ability slots and combat mode.", null, false,
                (p,c,s) -> Native950ActionBar.command(p,new String[0]));
        add("bar_assign", "Skills and combat", "Assign action-bar slot", "Assign an implemented ability, or clear one slot. Changes are saved.", "Slot 1-14 then ability name, or clear", false,
                Native950AdminActions::barInput,(p,c,s) -> Native950ActionBar.command(p,s.split(" ")));
        add("bar_mode", "Skills and combat", "Choose combat mode", "Select full manual, revolution or classic mode.", "full, revolution, or classic", false,
                choices(false,"full","revolution","classic"),(p,c,s) -> Native950ActionBar.command(p,new String[]{"mode",s}));
        add("spellbook", "Skills and combat", "Change spellbook", "Select your native standard, ancient or lunar spellbook.", "standard, ancient, or lunar", true,
                choices(false,"standard","ancient","lunar"),(p,c,s) -> Native950MagicBooks.devSet(p,s));

        add("npc_nearby", "World and NPCs", "Inspect nearby NPCs", "List up to 20 live native NPCs within 16 tiles, with IDs, indexes and coordinates.", null, false,
                (p,c,s) -> nearbyNpcs(p));
        add("npc_inspect", "World and NPCs", "Inspect NPC combat definition", "Inspect native cache identity, combat owner, supported profile and drop metadata.", "NPC ID", false,
                number(0,0x7fffff),(p,c,s) -> Native950CombatInspector.command(p,s));
        add("npc_spawn", "World and NPCs", "Spawn diagnostic NPC", "Spawn one native diagnostic NPC at your tile; cache and world-thread checks apply.", "NPC ID", true,
                number(0,0x7fffff),(p,c,s) -> { stop(p);return Native950DiagnosticSpawns.spawnNpc(p,Integer.parseInt(s)); });
        add("npc_search", "World and NPCs", "Search cache NPC names", "Search up to 512 native NPC definitions, with at most 16 results and a next-ID cursor.", "Name fragment | starting ID (for example: goblin | 0)", false,
                Native950AdminActions::searchInput,(p,c,s) -> searchDefinitions("npc",s));
        add("npc_animation", "World and NPCs", "Preview nearest NPC animation", "Queue one cache-valid sequence on the closest matching NPC within 12 tiles.", "Sequence ID 0-65535 and optional NPC name", true,
                Native950AdminActions::animationInput,(p,c,s) -> Native950NpcAnimationPreview.preview(p,s.split(" ")));
        add("objects_nearby", "World and NPCs", "Inspect nearby scenery", "List up to 20 nearby scene objects within 3 tiles, including shape, rotation and scene slot.", null, false,
                (p,c,s) -> nearbyObjects(p));
        add("object_spawn", "World and NPCs", "Spawn diagnostic object", "Spawn cache-valid scenery at your tile without overwriting occupied scene slots.", "Object ID [shape 0-22] [rotation 0-3]", true,
                Native950AdminActions::objectInput,(p,c,s) -> { int[] a=ints(s);stop(p);return Native950DiagnosticSpawns.spawnObject(p,a[0],a.length>1?a[1]:-1,a.length>2?a[2]:0); });
        add("object_inspect", "World and NPCs", "Inspect object definition", "Read the selected cache object's name, size, shapes and options.", "Object ID", false,
                number(0,0x7fffff),(p,c,s) -> objectInfo(Integer.parseInt(s)));
        add("object_search", "World and NPCs", "Search cache object names", "Search up to 512 scenery definitions with at most 16 results and a next-ID cursor.", "Name fragment | starting ID (for example: bank | 10000)", false,
                Native950AdminActions::searchInput,(p,c,s) -> searchDefinitions("object",s));
        add("object_select", "Object editor", "Select scenery for editing", "Select an object by relative tile and scene slot. Selection is session scoped.", "dx dy slot (offsets -16..16; slot 0..3)", false,
                integers(new int[]{-16,-16,0},new int[]{16,16,3}),(p,c,s) -> editor(p,"select "+s));
        add("object_add", "Object editor", "Place editable scenery", "Place an object at your tile and add it to the editor undo history; Save persists the edits.", "Object ID [shape 0-22] [rotation 0-3]", true,
                Native950AdminActions::objectInput,(p,c,s) -> editor(p,"add "+s));
        add("object_rotate", "Object editor", "Rotate selected scenery", "Rotate the editor selection; the prior placement can be undone.", "Rotation 0-3", true,
                number(0,3),(p,c,s) -> editor(p,"rotate "+s));
        add("object_remove", "Object editor", "Remove selected scenery", "Remove only the editor's selected object. Undo restores the previous placement.", null, true,
                (p,c,s) -> editor(p,"remove"));
        add("object_undo", "Object editor", "Undo last scenery edit", "Undo your last object edit if no one has changed that scene slot since.", null, false,
                (p,c,s) -> editor(p,"undo"));
        add("object_save", "Object editor", "Save world scenery edits", "Persist the shared editor's current placements and removals so regions restore them after restart.", null, true,
                (p,c,s) -> editor(p,"save"));

        add("quests_list", "Quests and bosses", "List registered quests", "List implemented quest IDs, names and module failures.", null, false,
                (p,c,s) -> Native950QuestDevCommand.run(p,new String[0]));
        quest("status","Inspect quest progress","Read a registered quest's stage, flags and progress.",false);
        quest("tp","Teleport to quest start","Move to a registered quest's verified start tile.",false);
        quest("reset","Reset quest progress","Clear this character's saved quest and auxiliary progress. Rewards already received are kept.",true);
        add("quest_complete", "Quests and bosses", "Complete a registered quest", "Stage the selected quest complete and run its completion pipeline, including eligible rewards.", "Quest ID or unique name", true,true,
                Native950AdminActions::questName,(p,c,s) -> Native950QuestDevCommand.run(p,(s+" complete").split(" ")));
        add("bosses_list", "Quests and bosses", "List registered bosses", "List native boss module keys, failures and unavailable modules.", null, false,
                (p,c,s) -> Native950BossDevCommand.run(p,new String[0]));
        boss("status","Inspect boss encounter","Inspect encounter state, live battles, phases and your owned instance.",false);
        boss("tp","Teleport to boss","Move to the registered boss module's verified development tile.",false);
        boss("kc","Inspect boss kill counts","Read normal and hard-mode kills and best fight times.",false);
        boss("reset","Reset saved boss state","Clear this character's saved module state for one boss; reward containers are retained.",true);

        add("lighting", "Visuals and diagnostics", "Choose world lighting", "Set your saved local lighting override or restore the map lighting.", "default, auto, dawn, day, dusk, or night", false,
                choices(false,"default","auto","dawn","day","dusk","night"),(p,c,s) -> Native950Environment.command(p,new String[]{s}));
        add("graphic_preview", "Visuals and diagnostics", "Preview verified player effect", "Queue one player graphic only if its identity is verified for the paired native cache.", "Graphic ID 0-65535 (examples: 94, 184, 436, 1576)", false,
                number(0,65535),(p,c,s) -> { int id=Integer.parseInt(s);if(!Native950PlayerEffects.isVerifiedGraphic(id))return "That graphic is not verified for native player effects.";p.setNextGraphics(new Graphics(id));return "Queued verified graphic "+id+"."; });
        add("graphic_clear", "Visuals and diagnostics", "Clear player effects", "Clear all four of your queued native player graphic slots.", null, false,
                (p,c,s) -> { Native950PlayerEffects.queueClear(p);return "Player graphics cleared."; });
        add("healthbar", "Visuals and diagnostics", "Preview health bar", "Publish your current health bar without changing life points.", null, false,
                (p,c,s) -> {p.addHitBars();return "Current health bar queued.";});
        add("masks", "Visuals and diagnostics", "Inspect native entity masks", "Read native player and NPC update-block counters and refusals.", null, false,
                (p,c,s) -> "Player masks "+Native950EntityMasks.playerBlocks()+"; NPC masks "+Native950EntityMasks.npcBlocks()+"; refused masks "+Native950EntityMasks.refusals()+".");
        for(String operation:new String[]{"start","stop","status","coverage"}) {
            final String op=operation;
            add("qa_"+op,"Visuals and diagnostics","Combat QA: "+op,"Use the bounded native combat QA recorder; recordings use the server's fixed diagnostics location.",null,false,
                    (p,c,s) -> Native950CombatQa.command(p,op));
        }
        add("qa_mark", "Visuals and diagnostics", "Mark combat QA recording", "Add a short marker to your active combat QA recording.", "Marker description (up to 120 characters)", false,
                Native950AdminActions::requiredText,(p,c,s) -> Native950CombatQa.command(p,"mark "+s));
        add("server_status", "Server and players", "Server status", "Inspect native uptime, online population and runtime health.", null,false,
                (p,c,s) -> Native950AdminOperations.execute(p,c,"status",s));
        add("player_roster", "Server and players", "Online player roster", "List online native players for moderation and testing.", null,false,
                (p,c,s) -> Native950AdminOperations.execute(p,c,"roster",s));
        for(String operation:new String[]{"inspect","inventory","equipment","goto","bring","heal","kick"}) {
            final String op=operation;
            String label=op.equals("goto")?"Teleport to player":op.equals("bring")?"Bring player here":op.equals("heal")?"Heal online player":op.equals("kick")?"Disconnect online player":op.equals("inventory")?"Inspect player backpack":op.equals("equipment")?"Inspect player equipment":"Inspect online player";
            add("player_"+op,"Server and players",label,"Target one live native player by account name. State and ownership are rechecked when you execute.","Online player account name",
                    op.equals("bring")||op.equals("kick")||op.equals("heal"),Native950AdminActions::playerName,
                    (p,c,s) -> Native950AdminOperations.execute(p,c,op,s));
        }
        add("server_broadcast", "Server and players", "Broadcast server announcement", "Send an administrative announcement to all online native players.", "Announcement (up to 120 characters)",true,
                Native950AdminActions::requiredText,(p,c,s) -> Native950AdminOperations.execute(p,c,"broadcast",s));
    }

    public static List<Action> all() { return Collections.unmodifiableList(new ArrayList<Action>(ACTIONS.values())); }
    public static Action find(String id) { return id==null?null:ACTIONS.get(id); }
    public static List<String> categories() {
        LinkedHashSet<String> result=new LinkedHashSet<String>();for(Action a:ACTIONS.values())result.add(a.category);
        return Collections.unmodifiableList(new ArrayList<String>(result));
    }
    public static List<Action> search(String query) {
        String needle=query==null?"":query.trim().toLowerCase(Locale.ROOT);
        String[] terms=needle.split("\\s+");
        List<Action> result=new ArrayList<Action>();
        for(Action a:ACTIONS.values()){
            String haystack=(a.id+" "+a.category+" "+a.label+" "+a.description).toLowerCase(Locale.ROOT);
            boolean matches=true;for(String term:terms)if(!haystack.contains(term)){matches=false;break;}
            if(matches)result.add(a);
        }
        return Collections.unmodifiableList(result);
    }

    /** Pure syntax validation, suitable before presenting a confirmation dialog. */
    public static String validate(Action action,String input) {
        if(action==null||ACTIONS.get(action.id)!=action)throw new IllegalArgumentException("Unknown administrative action.");
        String normalized=input==null?"":input;
        if(normalized.length()>MAX_INPUT)throw new IllegalArgumentException("Use at most "+MAX_INPUT+" characters.");
        for(int i=0;i<normalized.length();i++)if(normalized.charAt(i)<32||normalized.charAt(i)==127||normalized.charAt(i)=='<'||normalized.charAt(i)=='>')
            throw new IllegalArgumentException("Use plain text without control characters or markup.");
        normalized=normalized.trim().replaceAll("\\s+"," ");
        if(action.prompt==null){if(!normalized.isEmpty())throw new IllegalArgumentException("This action takes no input.");return "";}
        return action.validator.validate(normalized);
    }

    /** Rechecks authorization at the final world-thread mutation boundary, including direct callers. */
    public static String execute(Player player,Channel channel,String id,String input) {
        if(!Native950AdminAccess.allowed(player,channel))return "Administrative tools are not authorized for this connection.";
        if(!Native950AdminAccess.ready(player,channel))return "Wait until your character can act.";
        if(player.getNextWorldTile()!=null||player.isNative950ForceMovementActive()||player.getNextForceMovement()!=null)
            return "Wait for your movement to finish first.";
        Action action=find(id);
        try { String normalized=validate(action,input);return action.run.execute(player,channel,normalized); }
        catch(IllegalArgumentException refused){return "Refused: "+refused.getMessage();}
        catch(IllegalStateException unavailable){return "Unavailable: "+unavailable.getMessage();}
    }

    private static void add(String id,String category,String label,String description,String prompt,boolean confirmation,Run run) {
        add(id,category,label,description,prompt,confirmation,false,Native950AdminActions::requiredText,run);
    }
    private static void add(String id,String category,String label,String description,String prompt,boolean confirmation,Validator validator,Run run) {
        add(id,category,label,description,prompt,confirmation,false,validator,run);
    }
    private static void add(String id,String category,String label,String description,String prompt,boolean confirmation,boolean opensUi,Validator validator,Run run) {
        if(ACTIONS.put(id,new Action(id,category,label,description,prompt,confirmation,opensUi,validator,run))!=null)
            throw new IllegalStateException("Duplicate admin action "+id);
    }
    private static void destination(String id,String label,int x,int y,int plane) {
        add("travel_"+id,"Travel presets",label,"Teleport to "+label+" ("+x+", "+y+", "+plane+") after checking the destination.",null,false,
                (p,c,s) -> teleport(p,new WorldTile(x,y,plane)));
    }
    private static void quest(String verb,String label,String description,boolean confirmation) {
        add("quest_"+verb,"Quests and bosses",label,description,"Quest ID or unique name",confirmation,
                Native950AdminActions::questName,(p,c,s) -> "tp".equals(verb)&&insideInstance(p)?"Leave your current instance before using a quest teleport.":Native950QuestDevCommand.run(p,(s+" "+verb).split(" ")));
    }
    private static void boss(String verb,String label,String description,boolean confirmation) {
        add("boss_"+verb,"Quests and bosses",label,description,"Registered boss key or unique fragment",confirmation,
                s -> {String key=requiredText(s).toLowerCase(Locale.ROOT);if(!key.matches("[a-z0-9_-]{1,64}"))throw new IllegalArgumentException("Use a registered boss key.");return key;},
                (p,c,s) -> {if("tp".equals(verb)&&insideInstance(p))return "Leave your current instance before using a boss teleport.";String key=Native950BossDevCommand.resolve(s);return key==null?"No unique registered boss matches that key.":Native950BossDevCommand.run(p,new String[]{key,verb});});
    }
    private static Validator number(int min,int max) {return integers(new int[]{min},new int[]{max});}
    private static Validator integers(int[] min,int[] max) {
        return input -> {String[] parts=requiredText(input).split(" ");if(parts.length!=min.length)throw new IllegalArgumentException("Enter exactly "+min.length+" whole number(s).");
            StringBuilder out=new StringBuilder();for(int i=0;i<parts.length;i++){int value=integer(parts[i],min[i],max[i]);if(i>0)out.append(' ');out.append(value);}return out.toString();};
    }
    private static int integer(String value,int min,int max) {
        int n;try{n=Integer.parseInt(value);}catch(NumberFormatException bad){throw new IllegalArgumentException("Use whole numbers from "+min+" to "+max+".");}
        if(n<min||n>max)throw new IllegalArgumentException("Value must be from "+min+" to "+max+".");return n;
    }
    private static Validator itemAmount(){return integers(new int[]{0,1},new int[]{Native950ItemCatalog.MAX_ITEM_ID,1000000});}
    private static String requiredText(String input){if(input.isEmpty())throw new IllegalArgumentException("Enter a value, or cancel.");return input;}
    private static int[] ints(String input){String[] words=input.split(" ");int[] result=new int[words.length];for(int i=0;i<words.length;i++)result[i]=Integer.parseInt(words[i]);return result;}
    private static Validator choices(boolean multiple,String... options){return input -> {String s=requiredText(input).toLowerCase(Locale.ROOT);String[] words=s.split(" ");if(!multiple&&words.length!=1)throw new IllegalArgumentException("Choose one of: "+String.join(", ",options));
        for(String word:words)if(!Arrays.asList(options).contains(word))throw new IllegalArgumentException("Choose from: "+String.join(", ",options));return s;};}
    private static String skillInput(String s){String normal=integers(new int[]{0,1},new int[]{Skills.SKILL_COUNT-1,120}).validate(s);int[] a=ints(normal);
        if(a[1]>Skills.getLevelCap(a[0])||(a[0]==Skills.HITPOINTS&&a[1]<10))throw new IllegalArgumentException("Use that skill's normal cap; Constitution must be at least 10.");return normal;}
    private static String objectInput(String s){String[] a=requiredText(s).split(" ");if(a.length>3)throw new IllegalArgumentException("Enter ID, optional shape, optional rotation.");
        String result=""+integer(a[0],0,0x7fffff);if(a.length>1)result+=" "+integer(a[1],0,22);if(a.length>2)result+=" "+integer(a[2],0,3);return result;}
    private static String animationInput(String s){String[] a=requiredText(s).split(" ",2);int id=integer(a[0],0,65535);if(a.length>1&&a[1].length()>80)throw new IllegalArgumentException("NPC name filter is limited to 80 characters.");return id+(a.length==1?"":" "+a[1]);}
    private static String barInput(String s){String[] a=requiredText(s).split(" ",2);if(a.length!=2)throw new IllegalArgumentException("Enter slot 1-14 then ability name or clear.");
        int slot=integer(a[0],1,14);String name=a[1].toLowerCase(Locale.ROOT);if(!name.equals("clear")&&Native950AbilityBook.byName(name)==null)throw new IllegalArgumentException("That ability is not implemented.");return slot+" "+name;}
    private static String questName(String s){String value=requiredText(s).toLowerCase(Locale.ROOT);if(!value.matches("[a-z0-9 '\\-]{1,80}"))throw new IllegalArgumentException("Enter a quest ID or name.");
        if(value.matches("[0-9]+"))integer(value,0,Native950QuestProgress.MAX_KEY);
        for(String word:value.split(" "))if(Arrays.asList("status","reset","set","complete","tp").contains(word))throw new IllegalArgumentException("Enter only the quest ID or name, without an action.");return value;}
    private static String playerName(String s){return Native950Save.canonicalUsername(requiredText(s));}
    private static String searchInput(String s){String[] parts=requiredText(s).split("\\|",-1);if(parts.length>2)throw new IllegalArgumentException("Use name fragment | starting ID.");String name=parts[0].trim().toLowerCase(Locale.ROOT);
        if(name.length()<2||name.length()>60)throw new IllegalArgumentException("Use a name fragment of 2-60 characters.");int start=parts.length==2?integer(parts[1].trim(),0,Native950ItemCatalog.MAX_ITEM_ID):0;return name+" | "+start;}

    private static String tile(WorldTile p){return p.getX()+", "+p.getY()+", "+p.getPlane();}
    private static String status(Player p){return p.getDisplayName()+": LP "+((long)p.getHitpoints()*10)+"/"+((long)p.getMaxHitpoints()*10)+", prayer "+p.getPrayer().getPrayerpoints()+", run "+p.getRunEnergy()+"%, adrenaline "+(Native950Abilities.adrenaline(p)/10.0)+"%. God mode "+(Native950GodMode.active(p)?"ON":"OFF")+", outgoing damage x"+Native950GodMode.damageMultiplier(p)+". Tile "+tile(p)+".";}
    private static String position(Player p){return "Tile "+tile(p)+"; region "+p.getRegionId()+"; map square "+(p.getX()>>6)+", "+(p.getY()>>6)+"; local "+p.getXInRegion()+", "+p.getYInRegion()+"; floor "+(World.isFloorFree(p.getPlane(),p.getX(),p.getY())?"clear":"blocked")+"; area type "+Native950MapAreas.resolvedAreaType(p.getX(),p.getY())+".";}
    private static void stop(Player p){Native950Firemaking.cancelPending(p);if(p.getNative950Combat()!=null)p.getNative950Combat().cancelAttack(p);p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);}
    private static boolean insideInstance(Player p){return Native950Instances.of(p)!=null||Native950Instances.byRegion(p.getRegionId())!=null||p.isAtDynamicRegion();}
    private static String teleport(Player p,WorldTile destination){if(destination.getX()<0||destination.getY()<0||destination.getX()>16383||destination.getY()>16383)return "That destination is outside the world.";
        if(insideInstance(p)||Native950Instances.byRegion(destination.getRegionId())!=null)return "Leave instances through their normal exit before using an admin teleport.";
        World.getRegion(destination.getRegionId(),true);if(!World.isRegionLoaded(destination.getRegionId())||!World.canMoveNPC(destination,p.getSize()))return "Destination unavailable or blocked in this cache.";
        if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);stop(p);p.getTemporaryAttributtes().put(PREVIOUS_TILE,new WorldTile(p));p.setNextWorldTile(destination);return "Moving to "+tile(destination)+".";}
    private static String savedTeleport(Player p,Object key,String missing){Object stored=p.getTemporaryAttributtes().get(key);return stored instanceof WorldTile?teleport(p,new WorldTile((WorldTile)stored)):missing;}
    private static Native950Containers containers(Player p){Native950Containers c=Native950Skilling.containers(p);if(c==null)throw new IllegalStateException("Native containers are not attached.");return c;}
    private static String give(Player p,String input,boolean bank){int[] a=ints(input);Native950Containers c=containers(p);Native950ItemCatalog.Entry type=c.itemType(a[0]);if(type==null)return "That item is absent from the native item catalogue.";
        if(!p.getControlerManager().canAddInventoryItem(a[0],a[1]))return "Your current activity does not allow receiving that item.";
        Native950Containers.Result r=bank?c.receiveBankItem(new Item(a[0],a[1])):c.receiveGroundItem(new Item(a[0],a[1]));
        return r.moved>0?"Added "+r.moved+" x "+type.name+" ("+a[0]+") to your "+(bank?"bank":"backpack")+".":"Item delivery refused: "+r.reason+".";}
    private static String kit(Player p,Item[] items){for(Item item:items)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return "Your current activity does not allow this kit.";
        return containers(p).receiveItems(items)?"Skilling tool kit supplied.":"Kit refused: free enough backpack space and verify cache item availability.";}
    private static String inventory(Player p,boolean equipped){Native950Containers c=containers(p);Native950Containers.Snapshot snapshot=equipped?c.equipmentSnapshot():c.inventorySnapshot();StringBuilder out=new StringBuilder(equipped?"Equipment:":"Backpack:");int used=0;
        for(int i=0;i<snapshot.ids.length;i++){if(snapshot.ids[i]<0||snapshot.amounts[i]<1)continue;used++;Native950ItemCatalog.Entry item=c.itemType(snapshot.ids[i]);out.append(" Slot ").append(i).append(": ").append(item==null?"unknown":item.name).append(" [").append(snapshot.ids[i]).append("] x").append(snapshot.amounts[i]).append(';');}
        return out.append(" ").append(used).append('/').append(snapshot.ids.length).append(" occupied.").toString();}
    private static String itemInfo(Player p,int id){Native950ItemCatalog.Entry item=containers(p).itemType(id);if(item==null)return "Item "+id+" is not available in this native cache.";StringBuilder out=new StringBuilder("Item "+id+": "+item.name+"; stackable="+item.stackable+"; equip slot="+item.equipSlot+"; options:");for(int i=1;i<=5;i++)if(item.option(i)!=null)out.append(' ').append(i).append('=').append(item.option(i)).append(';');return out.toString();}
    private static String skillList(Player p){StringBuilder out=new StringBuilder("Skills (ID: current/XP level/cap):");for(int i=0;i<Skills.SKILL_COUNT;i++)out.append(' ').append(i).append(' ').append(Skills.SKILL_NAME[i]).append(": ").append(p.getSkills().getLevel(i)).append('/').append(p.getSkills().getLevelForXp(i)).append('/').append(Skills.getLevelCap(i)).append(';');return out.toString();}
    private static String nearbyNpcs(Player p){StringBuilder out=new StringBuilder("Nearby NPCs:");int n=0;for(NPC npc:World.getNPCs()){if(npc==null||!npc.isNative950()||npc.hasFinished()||npc.isDead()||npc.getPlane()!=p.getPlane()||Math.max(Math.abs(npc.getX()-p.getX()),Math.abs(npc.getY()-p.getY()))>16)continue;
        out.append(' ').append(npc.getName()).append(" [id ").append(npc.getId()).append(", index ").append(npc.getIndex()).append(", ").append(tile(npc)).append("];");if(++n==20){out.append(" First 20 shown.");break;}}return n==0?"No live native NPCs within 16 tiles.":out.toString();}
    private static String nearbyObjects(Player p){StringBuilder out=new StringBuilder("Nearby objects:");int n=0;for(int r=0;r<=3;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;WorldTile t=new WorldTile(p.getX()+dx,p.getY()+dy,p.getPlane());if(!World.isRegionLoaded(t.getRegionId()))continue;for(int slot=0;slot<4;slot++){WorldObject o=World.getObjectWithSlot(t,slot);if(o==null)continue;out.append(' ').append(o.getId()).append(" at ").append(dx).append(',').append(dy).append(" slot ").append(slot).append(" shape ").append(o.getType()).append(" rot ").append(o.getRotation()).append(';');if(++n==20)return out.append(" First 20 shown.").toString();}}return n==0?"No scene objects within 3 tiles.":out.toString();}
    private static String objectInfo(int id){if(raw(16,id,8)==null)return "Object "+id+" is absent from the native cache.";ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);return "Object "+id+": "+d.name+"; size "+d.sizeX+"x"+d.sizeY+"; shapes "+Arrays.toString(d.shapes)+"; options "+Arrays.toString(d.options)+"; variable forms="+(d.transforms!=null)+".";}
    private static String editor(Player p,String command){return Native950ObjectEditor.command(p,command.split(" "));}
    private static byte[] raw(int index,int id,int shift){if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("The paired native cache is unavailable.");Index[] indexes=Cache.STORE.getIndexes();if(index>=indexes.length||indexes[index]==null)return null;return indexes[index].getFile(id>>>shift,id&((1<<shift)-1));}
    private static String searchDefinitions(String kind,String input){String[] parts=input.split("\\|",-1);String needle=parts[0].trim();int start=Integer.parseInt(parts[1].trim());int index=kind.equals("item")?19:kind.equals("npc")?18:16,shift=kind.equals("npc")?7:8;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return "The paired native cache is unavailable.";Index[] indexes=Cache.STORE.getIndexes();if(index>=indexes.length||indexes[index]==null)return "That cache index is unavailable.";
        int max=(int)Math.min(Native950ItemCatalog.MAX_ITEM_ID,((long)indexes[index].getLastArchiveId()+1)*(1<<shift)-1);if(start>max)return "Starting ID exceeds this cache's last "+kind+" ID "+max+".";
        int end=Math.min(max+1,start+SEARCH_WINDOW),next=end,matches=0;StringBuilder out=new StringBuilder("Cache "+kind+" search "+start+"-"+(end-1)+":");
        for(int id=start;id<end;id++){try{byte[] data=raw(index,id,shift);if(data==null||data.length==0)continue;String name;
            if(kind.equals("item")){Native950ItemCatalog.Entry e=Native950CacheItems.entry(id);name=e==null?null:e.name;}
            else if(kind.equals("npc"))name=NPCDefinitions.decodeStrict947(id,data,null).name;
            else name=ObjectDefinitions.getObjectDefinitions(id).name;
            if(name!=null&&name.toLowerCase(Locale.ROOT).contains(needle)){out.append(' ').append(id).append('=').append(name).append(';');if(++matches==SEARCH_RESULTS){next=id+1;break;}}
        }catch(IllegalArgumentException|IllegalStateException malformed){/* One unsupported cache row does not abort a bounded name search. */}}
        if(matches==0)out.append(" no matches.");return next<=max?out.append(" Continue with: ").append(needle).append(" | ").append(next).toString():out.append(" End of cache.").toString();}
}
