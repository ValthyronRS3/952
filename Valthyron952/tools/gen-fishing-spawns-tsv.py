import io

rows = []
H = """# Fourth-pass Fishing spawn table for revision 950. Owned by the Fishing skill; do not edit from another skill.
# Extra natural fishing-spot spawns for the sites the 910 data/npcs/spawns.json roster has no row for, so that every
# level band from 1 to 99 has a reachable retail site. Nothing here removes or edits a spawns.json row.
#
# Each tile is a wiki location-table coordinate from the {{FishingSpotLocLine}} rows of the named page
# (https://runescape.wiki/w/Fishing_spot); the NPC id for that site is the one the same page's Infobox NPC npcid
# list attributes to it. Native950World only turns a row into an NPC after the usual gates: the id must be SHA-256
# pinned here (fishing-fourthpass-950.properties), the live 950 definition must still carry the table's menu option,
# and the region must actually be loaded by a player.
#
# npc\tx\ty\tplane\tsite\twiki"""
rows.append(H)


def add(npc, coords, site, wiki, plane=0):
    for (x, y) in coords:
        rows.append("\t".join(str(v) for v in [npc, x, y, plane, site, wiki]))


NB = "Fishing spot (small fishing net, bait)"
LB = "Fishing spot (lure, bait)"
CH = "Fishing spot (cage, harpoon)"
NH = "Fishing spot (big fishing net, harpoon)"

rows.append("#")
rows.append("# Crayfish: the retail level 1-20 method. Lumbridge already has rows in spawns.json; these are the")
rows.append("# other two wiki sites. The wiki does not say which of 6267/7862/7863/14907 sits at which site.")
add(6267, [(2901, 3469), (2900, 3467), (2912, 3463), (2912, 3461)], "Taverley", "Fishing spot (crayfish)")
add(6267, [(2678, 3595), (2687, 3598), (2690, 3598), (2692, 3598)], "West of Sinclair Mansion", "Fishing spot (crayfish)")
rows.append("#")
rows.append("# Catherby: the wiki attributes 320 net/bait, 321 cage/harpoon and 322 net/harpoon to these tiles.")
add(320, [(2836, 3431), (2838, 3431)], "Catherby", NB)
add(321, [(2844, 3429), (2853, 3423)], "Catherby", CH)
add(322, [(2846, 3429), (2855, 3423), (2859, 3426)], "Catherby", NH)
rows.append("#")
rows.append("# Fishing Guild (retail requires Fishing 68; the guild door itself is not ported).")
add(312, [(2604, 3426), (2605, 3421), (2603, 3419), (2602, 3415), (2606, 3416), (2612, 3414), (2612, 3411), (2607, 3410)], "Fishing Guild", CH)
add(313, [(2602, 3426), (2605, 3425), (2601, 3422), (2605, 3420), (2599, 3419), (2603, 3417), (2602, 3412), (2612, 3412)], "Fishing Guild", NH)
rows.append("#")
rows.append("# Rellekka, Lumbridge Swamp, Barbarian Outpost, Fishing Platform, Al Kharid and Bandit Camp net/bait sites.")
add(1331, [(2633, 3693), (2633, 3690), (2633, 3687)], "Rellekka", NB)
add(1332, [(2639, 3699), (2642, 3699), (2639, 3695), (2642, 3695)], "Rellekka", CH)
add(1333, [(2648, 3711), (2642, 3708), (2645, 3708), (2648, 3708)], "Rellekka", NH)
add(4908, [(3244, 3150)], "Lumbridge Swamp", NB)
add(2724, [(2516, 3575), (2511, 3562), (2498, 3547)], "Barbarian Outpost", NB)
add(316, [(2794, 3283), (2795, 3279), (2790, 3273)], "Fishing Platform", NB)
rows.append("#")
rows.append("# Lure/bait sites with no roster row: north of Seers' Village, west of the Fishing Guild,")
rows.append("# north of the Chaos Druid Tower, east of the Observatory, Shilo Village and the Elf Camp.")
add(315, [(2714, 3533), (2714, 3532), (2716, 3530), (2718, 3529)], "North of Seers Village", LB)
add(310, [(2508, 3421), (2527, 3412), (2530, 3412), (2532, 3411), (2537, 3406), (2534, 3403)], "West of the Fishing Guild", LB)
add(311, [(2561, 3374), (2566, 3370)], "North of the Chaos Druid Tower", LB)
add(927, [(2474, 3153), (2468, 3157), (2465, 3156), (2461, 3150), (2462, 3145)], "East of the Observatory", LB)
add(317, [(2855, 2977), (2855, 2974), (2856, 2974)], "Shilo Village", LB)
add(1189, [(2213, 3232), (2210, 3237), (2215, 3248), (2225, 3243)], "Elf Camp", LB)
add(1190, [(2264, 3258), (2267, 3253), (2274, 3248), (2275, 3240), (2282, 3248)], "East of the Elf Camp", LB)
add(318, [(2842, 3359), (2849, 3361), (2840, 3356), (2845, 3356)], "Entrana", LB)
rows.append("#")
rows.append("# Remaining cage/harpoon and net/harpoon sites: Miscellania, Jatizso, Burgh de Rott, Ape Atoll, Elf Camp.")
add(1399, [(2571, 3860), (2577, 3854), (2576, 3850), (2582, 3851)], "Miscellania", CH)
add(5470, [(2419, 3789), (2401, 3781), (2414, 3783), (2414, 3780), (2424, 3782)], "Jatizso", CH)
add(5471, [(2403, 3778), (2409, 3780), (2409, 3783), (2419, 3783), (2422, 3789)], "Jatizso", NH)
add(3574, [(3471, 3199), (3474, 3193), (3479, 3189), (3484, 3185), (3490, 3183), (3494, 3178)], "Burgh de Rott", NH)
add(3575, [(3527, 3169), (3531, 3169), (3536, 3177), (3540, 3178), (3543, 3180)], "Burgh de Rott", NH)
add(1405, [(2780, 2741), (2694, 2706)], "Ape Atoll", NH)
add(20104, [(2186, 3255)], "Elf Camp", NH)
rows.append("#")
rows.append("# Piscatoris (monkfish 62+, swordfish/tuna), Otto's Grotto (Barbarian Fishing) and Otto Godblessed himself.")
add(3848, [(2314, 3703), (2326, 3700), (2343, 3702), (2349, 3702)], "Piscatoris Fishing Colony", "Fishing spot (Piscatoris Fishing Colony)")
add(2722, [(2520, 3518), (2500, 3512), (2500, 3506), (2504, 3497), (2506, 3493)], "Otto's Grotto", "Fishing spot (Otto's Grotto)")
add(2725, [(2501, 3487)], "Otto's Grotto", "Otto Godblessed")
rows.append("#")
rows.append("# Menaphos bait spots (desert sole 52, catfish 60, beltfish 72). The wiki lists 24571-24574 for the three")
rows.append("# districts without saying which id is where; one id per district, east/west port and the VIP skilling area.")
add(24571, [(3212, 2625), (3214, 2625)], "East Menaphos Port district", "Fishing spot (Menaphos)")
add(24572, [(3130, 2661), (3130, 2658)], "West Menaphos Port district", "Fishing spot (Menaphos)")
add(24573, [(3184, 2752), (3184, 2750), (3184, 2748)], "Menaphos VIP skilling area", "Fishing spot (Menaphos)")
rows.append("#")
rows.append("# Eels, frog spawn and lava eels.")
add(2067, [(3154, 9544)], "Lumbridge Swamp Caves", "Fishing spot (frog spawn, eels)")
add(2068, [(3243, 9570)], "Lumbridge Swamp Caves", "Fishing spot (frog spawn, eels)")
add(5748, [(2746, 5230)], "Dorgesh-Kaan South Dungeon", "Fishing spot (frog spawn, eels)")
add(5749, [(2694, 5226)], "Dorgesh-Kaan South Dungeon", "Fishing spot (frog spawn, eels)")
add(1236, [(3483, 3449), (3490, 3444), (3481, 3437), (3479, 3434), (3482, 3430)], "East Mort Myre Swamp", "Fishing spot (slimy eels)")
add(1237, [(3434, 3417), (3431, 3415), (3440, 3410), (3425, 3410), (3424, 3409), (3425, 3407)], "West Mort Myre Swamp", "Fishing spot (slimy eels)")
add(1238, [(3440, 3280), (3439, 3276), (3437, 3272), (3440, 3271), (3443, 3272), (3445, 3274)], "West of Mort'ton", "Fishing spot (slimy eels)")
add(800, [(2889, 9766), (2890, 9766), (2891, 9766)], "Taverley Dungeon", "Fishing spot (lava eels)")
add(15020, [(3070, 3839)], "Wilderness Lava Maze", "Fishing spot (lava eels)")
rows.append("#")
rows.append("# Ashdale minnow (the level 1 rod method) and the Meiyerditch Dungeon cave/slimy eel spots.")
add(19298, [(2439, 2697)], "Ashdale", "Minnow (fishing spot)")
add(7636, [(3620, 9732), (3618, 9736), (3624, 9736), (3625, 9738)], "Meiyerditch Dungeon", "Fishing spot (Meiyerditch Dungeon)")
rows.append("#")
rows.append("# Karambwan spots (the wiki tiles; the roster already carries 1176 and 1177 on nearby squares).")
add(1176, [(2899, 3119)], "North-east Karamja", "Fishing spot (Karambwan)")
add(1177, [(2912, 3119)], "North-east Karamja", "Fishing spot (Karambwan)")

path = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wt\fishing\resources\native950\fishing-spawns-950.tsv"
with io.open(path, "w", newline="\n", encoding="ISO-8859-1") as f:
    f.write("\n".join(rows) + "\n")
print(len([r for r in rows if not r.startswith("#")]), "spawn rows")
