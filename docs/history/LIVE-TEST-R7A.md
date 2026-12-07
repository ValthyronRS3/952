# Live-test fixes checklist (round 7a, 22 September 2026)

Short checks for the fixes made after your last session. Each step is independent. The server log now
names every NPC and option you click, and every dialogue click, so if anything "does nothing" the log
shows whether the click arrived.

## Banks and counters

1. **Varrock West Bank.** Right-click a banker standing behind a booth > Bank (not the two corner
   bankers, far south-west and far north-east - they have no booth in front of them). Fixed: you walk
   to the booth and the bank opens. Broken: "You can't reach that" / "You cannot reach that NPC".
2. Right-click a **booth** > Bank: the bank opens. Booth > Collect: "The Grand Exchange is not available
   yet, so there is nothing in your collection box."
3. Banker > Talk to: "Good day, How may I help you?", then a two-row menu; "I'd like to access my bank
   account, please." opens the bank.
4. **Grand Exchange** (south side of the desk): Clerk > Talk to opens the conversation; the banker just
   west of the clerk > Bank opens the bank.

## Conversations

5. **Hans** (castle courtyard) > Talk-to. Fixed: "Hello. What are you doing here?" at once, then a
   FIVE-row menu with every row filled. Broken: one filled row over blank rows.
6. Click option 1. Fixed: "Who, the Duke? He's in his study, on the first floor."
7. Talk-to again, choose "I wondered what happened to the castle?": he talks about the battering the
   castle took, then offers a two-row menu.
8. Hans > right-click **Buy veteran capes**: "Sadly you are not eligible for the five-year veteran cape."
9. Duke Horacio > "Where can I find money?": his answer about skills.

## Skybox and filters

The window: right-click the world-map button > Skybox and Filter Settings. If the line under the tabs
is red ("obscured while High Contrast Mode is active"), toggle High Contrast off first.

10. Skybox tab > **Menaphos (Desert)**. Fixed: within about 5 s the sky turns dusty blue. Broken: nothing
    changes (tell me - that means the client ignores the sky packet), or a disconnect (tell me).
11. Try Throne, Goshima, Shattered Worlds and Paterdomus: the sky changes each time. "Dusk", "Dawn",
    "Eclipse" and "DotD" answer "This skybox is not available on this server yet." (their retail values
    are not in the cache).
12. Filter tab > **Greyscale**: everything turns grey within about 5 s. Colour Invert inverts colours.
13. Log out and back in **without** ticking "apply saved data on login": you start on the normal sky (as
    the wiki describes). Tick the box, choose a skybox, relog: it comes back. Clear filter / Clear skybox
    when done.

## Shops

14. Trade with **Bob** (Lumbridge axe shop): the title reads "Bob's Brilliant Axes".
15. Sell tab > an Attack potion > Sell 1: "You can't sell this item to this shop." and you keep it.
16. The shop's X closes it on the first click.

## Signpost

17. The signpost at the crossroads east of Lumbridge Castle > "South-west: Lumbridge Castle": you walk
    to the sign and face it (no error).
