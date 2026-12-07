import io
out = []
H = """# Fourth-pass Fishing spot table for revision 950. Owned by the Fishing skill; do not edit from another skill.
# One row per (NPC id, native menu slot). The slot is the 1-based client menu index: slot 1 is menu option index 0
# and slot 3 is index 2, which is how the 950 fishing-spot definitions lay out "Net/-/Bait", "Lure/-/Bait",
# "Cage/-/Harpoon" and "Net/-/Harpoon". The option text must match the live 950 definition exactly before the row
# is used, so a repurposed id can never quietly become a different spot.
#
# Site-to-id attribution comes from the wiki spot pages' Infobox NPC npcid lists
# (Fishing spot (small fishing net, bait) / (lure, bait) / (cage, harpoon) / (big fishing net, harpoon) /
# (crayfish) / (Karambwan) / (Holy Lake) / (frog spawn, eels) / (slimy eels) / (lava eels) / (Meiyerditch Dungeon) /
# (Menaphos) / (Otto's Grotto) / (Piscatoris Fishing Colony), Cavefish shoal, Rocktail shoal, Minnow (fishing spot),
# Prifddinas Waterfall Fishing). Every npc id is SHA-256 pinned in fishing-fourthpass-950.properties.
#
# role     tool family for substitute tools and the wiki highchance multipliers (Module:Fishing chance calculator).
# tool     the item the row requires in the backpack or on the tool belt; 0 = none needed.
# anim     pinned sequence id. delay: ticks between attempts (Fishing#Mechanics; 5 for the module's delay=5 fish).
# modes    bait alternatives in priority order, "bait:FISH,FISH". bait 0 = no bait. The first mode whose bait the
#          player holds is used, so stripy feathers take precedence over ordinary feathers at a Lure spot.
# bare     fish attempted instead when barehanded fishing is learned and active (Barbarian Fishing); "-" if none.
# back     item handed back when the mode's bait is consumed (the karambwan vessel empties); 0 = nothing.
# flags    "nomatic" = the fishing rod-o-matic does not work here (Fishing rod-o-matic, Raw lava eel); "-" none.
#
# npc\tslot\toption\trole\ttool\tanim\tdelay\tmodes\tbare\tback\tflags\tsite\twiki"""
out.append(H)


def row(npc, slot, opt, role, tool, anim, delay, modes, bare, back, flags, site, wiki):
    out.append("\t".join(str(x) for x in [npc, slot, opt, role, tool, anim, delay, modes, bare, back, flags, site, wiki]))


NETBAIT = {316: "Fishing Platform", 319: "Entrana", 320: "Catherby", 323: "Musa Point", 325: "Rimmington",
           326: "Wilderness Bandit Camp", 327: "Draynor Village", 330: "Al Kharid", 1331: "Rellekka",
           2724: "Barbarian Outpost", 4908: "Lumbridge Swamp", 7045: "Feldip Hills"}
LUREBAIT = {309: "SW Tree Gnome Stronghold", 310: "West of the Fishing Guild", 311: "North of the Chaos Druid Tower",
            314: "Fisher Realm", 315: "North of Seers Village", 317: "Shilo Village", 318: "Entrana",
            328: "Barbarian Village", 329: "Lumbridge", 927: "East of the Observatory", 1189: "Elf Camp",
            1190: "East of the Elf Camp", 3019: "Water Ravine Dungeon", 26461: "Spirit grove", 26462: "Spirit grove"}
CAGEHARP = {312: "Fishing Guild", 321: "Catherby", 324: "Musa Point", 1332: "Rellekka", 1399: "Miscellania",
            3804: "SE of the Demonic Ruins", 5470: "Jatizso", 7046: "Feldip Hills", 26458: "Spirit grove",
            26459: "Spirit grove", 26460: "SE Anachronia"}
NETHARP = {313: "Fishing Guild", 322: "Catherby", 1333: "Rellekka", 1405: "Ape Atoll", 1406: "Ape Atoll",
           3574: "Burgh de Rott", 3575: "Burgh de Rott", 5471: "Jatizso", 7044: "Feldip Hills", 20104: "Elf Camp",
           26463: "SE Anachronia"}
CRAY = {6267: "Lumbridge / Taverley / west of Sinclair Mansion", 7862: "Lumbridge / Taverley / west of Sinclair Mansion",
        7863: "Lumbridge / Taverley / west of Sinclair Mansion", 14907: "Lumbridge / Taverley / west of Sinclair Mansion"}

out.append("#")
out.append("# Net/Bait family [Net,-,Bait]: shrimps+anchovies with a small net, sardine+herring with rod and bait.")
for npc, site in sorted(NETBAIT.items()):
    row(npc, 1, "Net", "NET", 303, 621, 4, "0:ANCHOVIES,SHRIMPS", "-", 0, "-", site, "Fishing spot (small fishing net, bait)")
    row(npc, 3, "Bait", "ROD", 307, 622, 4, "313:HERRING,SARDINE", "-", 0, "-", site, "Fishing spot (small fishing net, bait)")
out.append("#")
out.append("# Lure/Bait family [Lure,-,Bait]: fly rod with feathers (trout/salmon) or stripy feathers (rainbow fish); rod and bait for pike.")
for npc, site in sorted(LUREBAIT.items()):
    row(npc, 1, "Lure", "FLYROD", 309, 622, 4, "10087:RAINBOW_FISH|314:SALMON,TROUT", "-", 0, "-", site, "Fishing spot (lure, bait)")
    row(npc, 3, "Bait", "ROD", 307, 622, 4, "313:PIKE", "-", 0, "-", site, "Fishing spot (lure, bait)")
out.append("#")
out.append("# Cage/Harpoon family [Cage,-,Harpoon]: lobster pot, and harpoon for swordfish/tuna (barehanded once Otto has taught it).")
for npc, site in sorted(CAGEHARP.items()):
    row(npc, 1, "Cage", "POT", 301, 619, 4, "0:LOBSTER", "-", 0, "-", site, "Fishing spot (cage, harpoon)")
    row(npc, 3, "Harpoon", "HARPOON", 311, 618, 5, "0:SWORDFISH,TUNA", "SWORDFISH_BAREHAND,TUNA_BAREHAND", 0, "-", site, "Fishing spot (cage, harpoon)")
out.append("#")
out.append("# Net/Harpoon family [Net,-,Harpoon]: big net (module order boots, seaweed, gloves, mackerel, oyster, casket, cod, bass) and harpoon for shark.")
for npc, site in sorted(NETHARP.items()):
    row(npc, 1, "Net", "BIGNET", 305, 620, 4, "0:LEATHER_BOOTS,SEAWEED,LEATHER_GLOVES,MACKEREL,OYSTER,CASKET,COD,BASS", "-", 0, "-", site, "Fishing spot (big fishing net, harpoon)")
    row(npc, 3, "Harpoon", "HARPOON", 311, 618, 5, "0:SHARK,GREAT_WHITE_SHARK", "SHARK_BAREHAND", 0, "-", site, "Fishing spot (big fishing net, harpoon)")
out.append("#")
out.append("# Crayfish [Cage]: the level 1-20 free method. The wiki lists 6267, 6996, 7862, 7863 and 14907 for the three")
out.append("# crayfish sites without saying which id is at which site; 6996 is REPURPOSED in 950 and is deliberately absent.")
for npc, site in sorted(CRAY.items()):
    row(npc, 1, "Cage", "CAGE", 13431, 619, 4, "0:CRAYFISH", "-", 0, "-", site, "Fishing spot (crayfish)")
out.append("#")
out.append("# Named single-purpose spots.")
row(952, 1, "Net", "NET", 303, 621, 5, "0:MONKFISH", "-", 0, "-", "Piscatoris Fishing Colony (910 roster id)", "Raw monkfish")
row(3848, 1, "Net", "NET", 303, 621, 5, "0:MONKFISH", "-", 0, "-", "Piscatoris Fishing Colony", "Fishing spot (Piscatoris Fishing Colony)")
row(3848, 3, "Harpoon", "HARPOON", 311, 618, 5, "0:SWORDFISH,TUNA", "SWORDFISH_BAREHAND,TUNA_BAREHAND", 0, "-", "Piscatoris Fishing Colony", "Fishing spot (Piscatoris Fishing Colony)")
row(1174, 1, "Net", "NET", 303, 621, 4, "0:KARAMBWANJI,SHRIMPS", "-", 0, "-", "Holy Lake", "Fishing spot (Holy Lake)")
for npc in (1176, 1177, 1178):
    row(npc, 1, "Bait", "VESSEL", 3159, 1193, 4, "3159:KARAMBWAN", "-", 3157, "nomatic", "North-east Karamja", "Fishing spot (Karambwan)")
row(8841, 1, "Bait", "ROD", 307, 622, 5, "313:CAVEFISH", "-", 0, "-", "Living Rock Caverns", "Cavefish shoal")
row(8842, 1, "Bait", "ROD", 307, 622, 5, "15263:ROCKTAIL", "-", 0, "-", "Living Rock Caverns", "Rocktail shoal")
for npc, site in ((2067, "Lumbridge Swamp Caves"), (2068, "Lumbridge Swamp Caves"),
                  (5748, "Dorgesh-Kaan South Dungeon"), (5749, "Dorgesh-Kaan South Dungeon")):
    row(npc, 1, "Net", "NET", 303, 621, 4, "0:FROG_SPAWN,SWAMP_WEED", "-", 0, "-", site, "Fishing spot (frog spawn, eels)")
    row(npc, 3, "Bait", "ROD", 307, 622, 4, "313:SLIMY_EEL,CAVE_EEL", "-", 0, "-", site, "Fishing spot (frog spawn, eels)")
row(7636, 3, "Bait", "ROD", 307, 622, 4, "313:SLIMY_EEL,CAVE_EEL", "-", 0, "-", "Meiyerditch Dungeon", "Fishing spot (Meiyerditch Dungeon)")
for npc in (1236, 1237, 1238):
    row(npc, 1, "Bait", "ROD", 307, 622, 4, "313:SLIMY_EEL", "-", 0, "nomatic", "Mort Myre", "Fishing spot (slimy eels)")
for npc, site in ((800, "Taverley Dungeon"), (15020, "Wilderness Lava Maze")):
    row(npc, 1, "Bait", "OILYROD", 1585, 622, 5, "313:LAVA_EEL", "-", 0, "nomatic", site, "Fishing spot (lava eels)")
for npc in (24571, 24572, 24573, 24574):
    row(npc, 1, "Bait", "ROD", 307, 622, 4, "313:BELTFISH,CATFISH,DESERT_SOLE", "-", 0, "-", "Menaphos", "Fishing spot (Menaphos)")
row(19298, 1, "Fish", "ROD", 307, 622, 4, "0:MINNOW", "-", 0, "-", "Ashdale", "Minnow (fishing spot)")
row(21778, 1, "Catch", "ROD", 307, 622, 4, "0:SMALL_URCHIN", "-", 0, "-", "Prifddinas Waterfall", "Prifddinas Waterfall Fishing")
row(21779, 1, "Catch", "ROD", 307, 622, 4, "0:MEDIUM_URCHIN", "-", 0, "-", "Prifddinas Waterfall", "Prifddinas Waterfall Fishing")
row(21780, 1, "Catch", "ROD", 307, 622, 4, "0:LARGE_URCHIN", "-", 0, "-", "Prifddinas Waterfall", "Prifddinas Waterfall Fishing")
out.append("#")
out.append("# Barbarian Fishing. Bait priority is the wiki's: fishing bait, then feathers, then fish offcuts, then caviar/roe.")
BARB = "LEAPING_STURGEON,LEAPING_SALMON,LEAPING_TROUT"
row(2722, 1, "Use-rod", "BARBROD", 11323, 622, 4,
    "|".join("%d:%s" % (b, BARB) for b in (313, 314, 11334, 11326, 11324)), "-", 0, "-",
    "Otto's Grotto", "Fishing spot (Otto's Grotto)")

path = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\fishing\resources\native950\fishing-spots-950.tsv"
with io.open(path, "w", newline="\n", encoding="ISO-8859-1") as f:
    f.write("\n".join(out) + "\n")
print(len([l for l in out if not l.startswith("#")]), "data rows")
