import json,re,collections
src=open('table.py').read().replace("batch={48967:120,49016:120,49041:120}","batch={48967:120,49016:98,49041:106}")
src=src.split("for o in out:")[0]
exec(src)
DUNGH=['Sagewort','Valerian','Aloe','Wormwood','Magebane','Featherfoil',"Winter's grip",'Lycopus','Buckthorn']
DUNGP=["Weak ","Strong ","Magic potion","Ranged potion","Melee potion","Defence potion","Stat restore potion","Cure potion","Rejuvenation potion","Weapon poison","Gatherer's potion","Artisan's potion","Naturalist's potion","Survivalist's potion","Overload"]
DUNGM=['Void dust','Red moss','Misshapen claw','Firebreath whiskey','Strong ']
manual={
"Guam tar":"SERVED ELSEWHERE: Native950ProductionRecipes tar rows (19/30, same values)",
"Marrentill tar":"SERVED ELSEWHERE: Native950ProductionRecipes tar rows (31/42.5, same values)",
"Tarromin tar":"SERVED ELSEWHERE: Native950ProductionRecipes tar rows (39/55, same values)",
"Harralander tar":"SERVED ELSEWHERE: Native950ProductionRecipes tar rows (44/72.5, same values)",
"Broodoo victim":"NOT A RECIPE: Broodoo victim combat mechanic (Herblore XP = damage/5)",
"Coconut shell":"NOT BUILT: coconut shell by-product (Coconut milk record 5935 is admitted)",
"Black mushroom ink":"NOT HERBLORE TRAINING: 0 XP ink, no Herblore experience record",
"Troll potion":"QUEST ITEM: Eadgar's Ruse (not native); no cache production record",
"Potion (Watchtower)":"QUEST ITEM: Watchtower (not native); no cache production record",
"Vial (jangerberries and guam leaves)":"QUEST ITEM: Watchtower (not native); no cache production record",
"Vial (jangerberries)":"QUEST ITEM: Watchtower (not native); no cache production record",
"Bravery potion":"QUEST ITEM: Legends' Quest (not native); 0 XP",
"Ardrigal mixture":"QUEST ITEM: Legends' Quest (not native); cache unlock 91",
"Neem oil":"NOT BUILT: no cache production record (neem drupe + jug)",
"Harralander potion (unfinished)":"ADMITTED 97 at level 18: wiki Unfinished potions table says 18 (= cache); the infobox says 20 (wiki internal conflict)",
"Super cooking potion (3)":"ADMITTED 49002 at 177.5 XP: wiki prose says 177.5 (= cache); the infobox rounds to 177",
"Guthix balance (unfinished) (3)":"ADMITTED 7654 (cache name Guthix balance (unfinished))",
"Antidote":"QUEST ITEM: 0 XP",
"Artisan's cape":"NOT HERBLORE PRODUCTION: Artisans' Workshop shard cape (0 XP)",
"Artisan's helm":"NOT HERBLORE PRODUCTION: Artisans' Workshop shard helm (0 XP)",
"Zemouregal brew":"QUEST ITEM: 0 XP",
"Doogle potion (unfinished)":"QUEST ITEM: 0 XP",
"Elixir of Revealment":"QUEST ITEM: 0 XP",
"Vial of stench":"QUEST ITEM: 0 XP",
"Super Guthix balance":"QUEST: River of Blood (not native); quest-only ingredients; cache unlock 143",
"Extreme Guthix balance":"QUEST: River of Blood (not native); quest-only ingredients; cache unlock 144",
"Play around in the bubbles":"NOT HERBLORE PRODUCTION: 0 XP event record",
"Blessed flask":"NOT BUILT: Blessed flask (118 Herblore + 96 Crafting, 0 XP on the wiki recipe)",
"Mammoth head":"NOT HERBLORE PRODUCTION: Player-owned port icon",
"Apothecary":"NOT HERBLORE PRODUCTION: Anachronia base camp building",
"Mushroom patch (Shredflesh's Cave)":"NOT HERBLORE PRODUCTION: patch",
"Duckspeak potion":"SERVED ELSEWHERE: quest reward route (excluded record 58819)",
"Wooden spear (golden poison)":"NOT BUILT: poisoned wooden spear (wiki XP unknown)",
"Wooden spear (phantasmal poison)":"NOT BUILT: poisoned wooden spear (wiki XP unknown)",
"Wooden spear (sky-blue poison)":"NOT BUILT: poisoned wooden spear (wiki XP unknown)",
"Poisoned grenwall spikes (green)":"NOT BUILT: grenwall spikes (wiki level unknown)",
"Poisoned grenwall spikes (blue)":"NOT BUILT: grenwall spikes (wiki level unknown)",
"Poisoned grenwall spikes (purple)":"NOT BUILT: grenwall spikes (wiki level unknown)",
"Vial of oil (crushed hedgehog spine)":"QUEST: Hearts of Sanguine quest-only oil chain (cache block 60420-60453)",
"Vial of oil (crushed hedgehog spine, pressed Wendlewick poppy)":"QUEST: Hearts of Sanguine quest-only oil chain",
"Antisanguine":"QUEST: Hearts of Sanguine quest-only antisanguine (60424); the potion 60689 is admitted",
}
res=[]
for page,name,lvl,xp,mats,quest,status in out:
    if not status:
        if name in manual: status=manual[name]
        elif 'Sacred clay' in mats: status='MINIGAME: Stealing Creation sacred clay potions'
        elif 'Astral rune x2' in mats: status='MAGIC: Lunar spell variant (Magic owns the spell)'
        elif "sq'irk" in name.lower(): status="MINIGAME: Sorceress's Garden sq'irkjuice (0 XP)"
        elif 'Sliced mushrooms' in name: status='NOT HERBLORE TRAINING: The Arc mushroom slicing'
        elif 'Imp repellent' in name: status='NOT BUILT: no cache production record (anchovy oil + flowers)'
        elif (name.startswith('Clean ') and any(name[6:].lower().startswith(h.lower()) for h in DUNGH)) or any(name.startswith(h) for h in DUNGH) or 'Dungeoneering' in page or (any(name.startswith(p) for p in DUNGP) and any(m in mats for m in DUNGM)):
            status='DAEMONHEIM: Dungeoneering-only potion or herb'
        elif name.startswith('Clean ') and ('Jungle Potion' in quest or name=="Clean rogue's purse"):
            status='SERVED ELSEWHERE: Native950QJunglePotion cleans the Jungle Potion herbs behind its quest gate'
        elif '(unfinished)' in name and name.split(' (')[0] in ('Overload','Overload salve','Supreme overload','Supreme overload salve','Elder overload potion','Elder overload salve'):
            status="NOT BUILT: Granny Rowan unfinished overloads (tier 3 Botanist's Workbench, Fort Forinthry)"
        elif page.endswith('_4') and name in ('Supreme overload potion (6)','Elder overload potion (6)','Overload (3)'):
            status="NOT BUILT: master cape batch of Granny Rowan's unfinished overloads (Botanist's Workbench)"
        elif quest:
            status='QUEST: '+re.sub(r"\[\[|\]\]","",quest)+' (not native; quest-only item)'
        else: status='UNCLASSIFIED'
    res.append((page,name,str(lvl),str(xp),status))
for r in res:
    if r[4]=='UNCLASSIFIED': print('UNC',r)
print(collections.Counter(r[4].split(':')[0].split(' ')[0] for r in res))
with open('C:/Users/developer/Desktop/950RevTest/temp/skills11p2/wt/herblore/resources/native950/herblore-wiki-completeness-950.tsv','w',encoding='utf-8',newline='\n') as f:
    f.write('# SKILLS11P2 herblore: every RS3 wiki Herblore recipe (Bucket recipe, uses_skill=Herblore, fetched 29 Sep 2026) and its state here.\n')
    f.write('# page#version\toutput\twiki level\twiki xp\tstatus (ADMITTED <record> = a row of herblore-recipes-950.tsv; otherwise the reason)\n')
    for r in res: f.write('\t'.join(r)+'\n')
