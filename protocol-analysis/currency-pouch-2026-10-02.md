# Currency pouch: cache-based UI and server half (2 October 2026)

The user asked to "use the rs3 wiki to implement the currency pouch with its proper cache based UI". Marker: `// CURRENCYPOUCH`.
Backups of the touched files: `backups/currency-pouch-20261002/`. Research tooling: `temp/currency-pouch/`. Tools there:

- `cs2show.py`, a 950 script lister pointed at the live tools.
- `index.py`, which decodes and pickles all 21,113 scripts.
- `CurrencyTableProbe.java`, which dumps a DB table.
- `switchmap.py`, which turns a script switch into a row → var map.
- `comps.py` and `scanhooks.py`, for interface component hooks.
- `gen_resources.py`, which regenerates the resources below.

## Wiki behaviour

[Currency pouch](https://runescape.wiki/w/Currency_pouch) is the source for these rules:

- The pouch is opened from the backpack.
- "Opening the currency pouch in the backpack interface opens a list of premium and favourited currencies."
- "View All Currency" opens the full Currencies interface, with Standard / D&D / Minigames / Premium / Seasonal sections.
- Object currencies such as Tokkul are converted into the pouch ("Added a manual-convert option").
- The total held is shown in chat when currency is added.

## What the 950 cache says (and therefore what the server must do)

| Evidence | Meaning |
|---|---|
| DB table 66, rows 2065-18385 (78) | The currency list. Columns: 0 currency id, 1 value source, 2 max, 3 sprite, 4 object, 5 name, 6 enabled, 7 category (0 Standard, 1 D&D, 2 Minigames, 3 Seasonal), 8/9 extra ops (Teleport, Examine, Configure). |
| Script 14966 (switch, 76 cases) | Row → varp/varbit holding the balance, e.g. Tokkul varp 6526, Slayer points varbit 9071, Dungeoneering tokens varp 1097. |
| Scripts 14967 / 14964 | Source-1 rows (Chronotes, Stardust) read `inv_total(889, object)` plus the backpack. |
| Interface 1790 onLoad 12774 | Builds every enabled row into category container 1790:28/38/48/74. Child index = currency id. Ops: 1 "Favourite", 2 = col 8, 3 = col 9. |
| 1790:7 → 3523, and 14968 | The favourites strip: 8 currency ids in varbits 33764-33767 and 37037-37040. Cells 1790:63 carry op 1 "Clear" plus the row's cols 8/9. |
| 1790:6 → 3520/3521 | Premium: bonds (varbits 23015/23016) plus inventory 795 objects. |
| Strip row 1013 (DB table 28) | Ops "Check Currency Pouch" (flag 0, client-local) and "View All Currency" (flag 1). |
| Scripts 9906 → 5388, 12407/12409 | "Check" toggles the backpack popup 1473:12 itself, filled from the same favourites varbits and inventories 795/889. |
| Item options | Tokkul and Fist of Guthix tokens have "Convert"; Chronotes and Stardust have "Add to currency pouch". |

The previous code (`Native950ArcCurrencyPouch`) opened 1790 for both strip ops. It published only chimes, taijitu and
supplies, armed no cells, and so favourites and every other balance were dead.

## Implemented

- **`Native950CurrencyPouch`** (new), with resources `currency-pouch-950.tsv` (78 rows) and `currency-pouch-950.properties`.
  The properties file holds 94 SHA pins (78 DB rows plus 16 client scripts) and is verified at login.
- **Balances.** Each balance comes from one of three places:
  - **Owner-backed** rows are read from their native system and published from here: Dungeoneering tokens, Slayer
    points, Runespan points, memory strands (Memorial pouch) and Flash Powder Factory points.
  - **Published elsewhere** rows are left to their owner: Arc chimes, taijitu and supplies; pilfer points; penguin points.
  - **Pouch-held** rows are every other row, saved in **feature tag 231** (version 1). Each row is capped at its table
    maximum. Custody is validated: a corrupt save keeps the original profile.
- **Publishing.** Every pouch-owned var is published at login. After that, only changes are sent, checked on each
  action next to the money-pouch observer. Inventory 889 carries Chronotes and Stardust.
- **Object currencies.** The cache's own "Convert" and "Add to currency pouch" options move the backpack stack into the
  pouch, up to the cap. The chat then shows the total: "You now have N <name> in your currency pouch."
- **The full window (1790).** Opening it arms the four category containers (child 0-127) and the favourites cells
  (1790:63, slots 0-7) for ops 1-3. The ops do this:
  - **Favourite.** Fills the first free slot; a duplicate or a ninth favourite is refused.
  - **Clear.** Empties that favourite slot.
  - **Examine.** Reports the balance.
  - **Teleport and Configure.** Reply that they are not available yet.
- **The strip.** "Check Currency Pouch" no longer opens the full window: the client draws its own popup, and the server
  just refreshes the data. "View All Currency" opens 1790.
- **Tokkul in TzHaar shops** (`Native950ShopTransactions`).
  - Buying spends backpack Tokkul first, then the pouch. Sale proceeds go to the pouch first.
  - Varp 6526 is shared by the pouch and the shop header (script 12750 case 2). It therefore publishes backpack plus
    pouch: what a shop can spend.

## Tests

- **`Native950CurrencyPouchAcceptance`: 32 checks, PASS.** It covers:
  - The pins and the registry.
  - Cache option labels.
  - The Dungeoneering token var.
  - A real backpack "Convert" (1,000 Tokkul into varp 6526).
  - Fist of Guthix tokens and Chronotes.
  - Encrypted strip clicks: Check doesn't open 1790; View All does.
  - Encrypted Favourite, duplicate and ninth-favourite refusals, varbits 33764 and 37040, and Clear.
  - Examine.
  - Save round-trip and corruption refusal.
  - A real TzHaar rune store buying from pouch-only Tokkul (974 left), then backpack-first (958 left), and proceeds
    credited to the pouch.
- **`Native950CurrencyPouchTest` (JUnit, 3 tests).** It covers the registry, the deposit labels, and save
  round-trip/rejection (owner-backed row, over-cap, version).
- **Full JUnit: 3,671 tests, 0 failures.** The full acceptance batch result is recorded in the HANDOFF entry.

## Not built (and why)

- **Interacting from the backpack popup.** The popup (1473:12/17) and its favourites are drawn by the client from the
  published data. Its cell ops are not armed: the child indexing there has not been verified live.
- **Teleport and Configure.** The memory strand and Stardust Teleport, and the Challenge tokens Configure, only reply with
  a message.
- **Bonds.** The Premium section's bond counts (varbits 23015/23016) and inventory 795 premium objects are not populated;
  no native bond system exists.
- **Auto-deposit.** Currencies whose items have no cache option (ecto-tokens, tickets, fragments, ...) only enter the pouch
  if a system credits them. Rows for minigames that are not native read 0.
- **Withdrawing Chronotes or Stardust** back out of the pouch is not offered; the wiki does not document it for 950.
