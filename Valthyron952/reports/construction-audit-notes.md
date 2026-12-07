# Construction audit - working notes (in progress)

## Settled: the flatpack / POH-rework question
- Live wiki `Flatpack` carries `{{Deleted content|Flatpacks|update=[[Update:Player Owned Housing Rework Out Now!]]}}`.
- `Update:Player Owned Housing Rework Out Now!` is dated **13 July 2026** and also raised Construction to 120.
- The 950 cache **already contains the post-rework content**: item 61929 "Crude wooden chair"
  (wiki `Crude wooden chair`: `release = 13 July 2026`, `id = 61929`), object 139147 "Furniture workbench"
  [Construct], object 139146 "Furniture storage" [Open, Deposit all], object 139148 "Sawmill" [Cut plank],
  item 63190 "Eternal plank" (level 95), items 62581/62583 "Eternal long/round table" (levels 110/106),
  item 62003 "Gold sink" (level 115) -> 120 Construction is in-cache.
- `grep -ic flatpack dumps/items.txt` = **0**. No item in the 950 cache is named "(flatpack)".
- Therefore: the existing `Native950Construction` is NOT implementing flatpacks even though it labels its
  recipes "Flatpack: <name>". It is implementing post-rework **furniture items** while sourcing XP from the
  910-era `HouseConstants.HObject` enum (pre-rework, partly OSRS-shaped numbers).
