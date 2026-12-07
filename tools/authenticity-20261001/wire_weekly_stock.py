from pathlib import Path
import shutil
root=Path('Valthyron952/game/com/rs/game/player/client')
for name in ['Native950ShopRestock','Native950ShopStock','Native950ShopShelves']:
 p=root/(name+'.java');b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
p=root/'Native950ShopRestock.java';s=p.read_text();a=s.index(' * <p><b>Not modelled');b=s.index(' * <p>Reset boundary',a)
s=s[:a]+''' * <p>Verified 16 March 2026 seven-day stock changes override these older rules through
 * {@link Native950WeeklyShopStock}. Its per-store rows carry the explicit wiki caps and daily
 * additions. Unverified rows keep their existing rule until evidence establishes their rates.
 *
'''+s[b:];s=s.replace('verifyStores();','verifyStores();\n        Native950WeeklyShopStock.verify();')
a=s.index('    public static synchronized boolean consumeDayBoundary()');b=s.index('    /** Test seam:',a)
s=s[:a]+'''    public static synchronized boolean consumeDayBoundary() { return consumeElapsedDays() > 0; }

    /** Counts missed UTC boundaries, with no reset on startup or a backwards clock adjustment. */
    static synchronized int consumeElapsedDays() {
        long day = Math.floorDiv(clock.getAsLong(), DAY_MILLIS);
        if (lastDay == Long.MIN_VALUE) { lastDay = day; return 0; }
        if (day <= lastDay) return 0;
        int elapsed = (int) Math.min(7L, day - lastDay);
        lastDay = day;
        return elapsed;
    }

'''+s[b:];p.write_text(s)
p=root/'Native950ShopStock.java';s=p.read_text().replace('boolean dailyReset = Native950ShopRestock.consumeDayBoundary();','int days = Native950ShopRestock.consumeElapsedDays();\n        boolean dailyReset = days > 0;')
needle='''                        if (storeDaily || Native950ShopRestock.refreshesDaily(shelf.main[i].getId())) {'''
s=s.replace(needle,'''                        int weekly = Native950WeeklyShopStock.next(shelf.shop, shelf.main[i].getId(), current, base, days);
                        if (weekly >= 0) {
                            if (weekly != current) { shelf.main[i].setAmount(weekly); moved = true; }
                            continue;
                        }
'''+needle)
s=s.replace('''        if (shelf == null || minutes < 0) return;
        boolean storeDaily''','''        catchUp(shelf, minutes, dailyReset ? 1 : 0);
    }

    static synchronized void catchUp(Shelf shelf, int minutes, int days) {
        if (shelf == null || minutes < 0) return;
        boolean dailyReset = days > 0;
        boolean storeDaily''')
s=s.replace('''            int base = shelf.shop.nativeBaseAmount(i);
            if (storeDaily''','''            int base = shelf.shop.nativeBaseAmount(i);
            int weekly = Native950WeeklyShopStock.next(shelf.shop, shelf.main[i].getId(), shelf.main[i].getAmount(), base, days);
            if (weekly >= 0) { shelf.main[i].setAmount(weekly); continue; }
            if (storeDaily''')
s=s.replace(' * <p>Nothing here is saved: a restart restocks every shelf.', ' * <p>Personal shelves are persisted through Native950ShopShelves.')
p.write_text(s)
p=root/'Native950ShopShelves.java';s=p.read_text().replace('MAX_CATCHUP_MINUTES = 4096','MAX_CATCHUP_MINUTES = 7 * 24 * 60')
s=s.replace('''        boolean dayCrossed = Math.floorDiv(now, Native950ShopRestock.DAY_MILLIS)
                != Math.floorDiv(block.savedAt, Native950ShopRestock.DAY_MILLIS);''','''        int days = (int) Math.max(0L, Math.min(7L, Math.floorDiv(now, Native950ShopRestock.DAY_MILLIS)
                - Math.floorDiv(block.savedAt, Native950ShopRestock.DAY_MILLIS)));''').replace('catchUp(shelf, minutes, dayCrossed)','catchUp(shelf, minutes, days)').replace('a straight refresh to base for the rows the wiki resets daily when the UTC day changed. Beyond','daily additions for verified weekly rows and a refresh for other daily rows. Beyond')
p.write_text(s)
