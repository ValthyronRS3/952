package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

import static com.rs.game.player.client.Native950QSeaSlug.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Sea Slug conversations, line for line from <a href="https://runescape.wiki/w/Transcript:Sea_Slug">Transcript:Sea Slug</a>
 * (read 3 Oct 2026). "Screen fades" beats are the boat ride ({@link Native950QSeaSlug#travel}: a short scene, the move,
 * then the transcript's arrival box); overhead "RSChat" lines are ForceTalk; {@code {{mes}}} lines are game messages.
 * Post-quest Caroline, Bailey and Kent play the shared NPC transcript table (its quest=94 rows are the wiki's post-quest lines).
 */
final class Native950QSeaSlugTalk {
    private final Native950QSeaSlug q;
    Native950QSeaSlugTalk(Native950QSeaSlug q) { this.q = q; }

    void talk(Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> lines(p, n), () -> q.handlesNpc(p, n, 1) && Native950QuestReach.nearNpc(p, n)));
    }

    private static String lad(Player p) { return p.getAppearence() == null || p.getAppearence().isMale() ? "lad" : "lass"; }
    private static String mister(Player p) { return p.getAppearence() == null || p.getAppearence().isMale() ? "mister" : "miss"; }

    List<Step> lines(Player p, NPC n) {
        switch (n.getId()) {
            case CAROLINE: return caroline(p, n);
            case HOLGART: return holgart(p, n);
            case HOLGART_PLATFORM: return holgartPlatform(p);
            case HOLGART_ISLAND: return holgartIsland(p);
            case KENNITH: return platformKennith(n) ? kennith(p) : kennithHome(p);
            case KENT: return kent(p);
            case BAILEY: return bailey(p, n);
            case FISHERMAN_1: case FISHERMAN_2: case FISHERMAN_3: return fisherman(p, n.getId());
            default: return steps(END);
        }
    }

    // ---- Caroline ------------------------------------------------------------------------------------------------------
    private List<Step> caroline(Player p, NPC n) {
        int s = q.stage(p);
        String name = p.getDisplayName();
        if (s == 0) return steps(me("Hello there."), say(CAROLINE, "Is there any chance you could help me?"), me("What's wrong?"),
                say(CAROLINE, "It's my husband, he works on a fishing platform. Once a month he takes our son, Kennith, out with him."),
                say(CAROLINE, "They usually write to me regularly, but I've heard nothing all week. It's very strange."),
                me("Maybe the post was lost!"),
                say(CAROLINE, "Maybe, but no-one's heard from the other fishermen on the platform. Their families are becoming quite concerned."),
                say(CAROLINE, "Is there any chance you could visit the platform and find out what's going on?"),
                accept(p, KEY, "Sea Slug",
                        steps(me("I suppose so, how do I get there?"), say(CAROLINE, "That's very good of you " + name + ". My friend Holgart will take you there."),
                                me("Ok, I'll go and see if they're ok."),
                                say(CAROLINE, "I'll reward you for your time. It'll give me peace of mind to know Kennith and my husband, Kent, are safe."), END),
                        steps(me("I'm sorry, I'm too busy."), say(CAROLINE, "That's a shame."), me("Bye."), say(CAROLINE, "Bye."), END)));
        if (s == RESCUED) return steps(me("Hello."), say(CAROLINE, "Brave " + name + ", you've returned!"),
                say(CAROLINE, "Kennith told me about the strange goings-on at the platform. I had no idea it was so serious."),
                say(CAROLINE, "I could have lost my son and my husband if it wasn't for you."),
                me("We found Kent stranded on an island."),
                say(CAROLINE, "Yes, Holgart told me and sent a rescue party out. Kent's back home now, resting with Kennith. I don't think he'll be doing any fishing for a while."),
                say(CAROLINE, "Here, take these Oyster pearls as a reward. They're worth quite a bit and can be used to make lethal crossbow bolts."),
                me("Thanks!"), say(CAROLINE, "Thank you. Take care of yourself " + name + "."),
                act(() -> { q.complete(p, n); return steps(END); }));
        if (s == COMPLETE) return steps(say(CAROLINE, "Here, take these Oyster pearls as a reward. They're worth quite a bit and can be used to make lethal crossbow bolts."),
                act(() -> { q.claim(p, n); return steps(END); }));
        return steps(me("Hello Caroline."), say(CAROLINE, "Brave " + name + ", have you any news about my son and his father?"),
                me("I'm working on it now Caroline."), say(CAROLINE, "Please bring them back safe and sound."), me("I'll do my best."), END);
    }

    // ---- Holgart -------------------------------------------------------------------------------------------------------
    private List<Step> holgart(Player p, NPC n) {
        int s = q.stage(p);
        boolean paste = Native950QuestExchange.ordinaryHeld(p, SWAMP_PASTE, 1);
        if (s == STARTED) {
            List<Step> out = steps(me("Hello."), say(HOLGART, "Hello m'hearty."), me("I would like a ride on your boat to the fishing platform."),
                    say(HOLGART, "I'm afraid it isn't sea worthy, it's full of holes. To fill the holes I'll need some swamp paste."),
                    me("Swamp paste?"), say(HOLGART, "Yes, swamp tar mixed with flour and heated over a fire."));
            if (!paste) return join(out, steps(me("Where can I find swamp tar?"),
                    say(HOLGART, "Unfortunately the only supply of swamp tar is in the swamps below Lumbridge. It's too far for an old man like me to travel. If you make me some swamp paste I'll give you a ride in my boat."),
                    me("I'll see what I can do."), act(() -> { q.advance(p, STARTED, ASKED_FOR_PASTE); return steps(END); })));
            return join(out, steps(say(HOLGART, "In fact, unless me nose be mistaken, you've got some in yer pack."),
                    me("Oh yes, I forgot about that stuff. Can you use it?"), say(HOLGART, "Aye " + lad(p) + ". That be perfect."), handOver(p, n, STARTED)));
        }
        if (s == ASKED_FOR_PASTE) {
            List<Step> out = steps(me("Hello Holgart."), say(HOLGART, "Hello m'hearty. Did you manage to make some swamp paste?"));
            if (!paste) return join(out, steps(me("I'm afraid not."),
                    say(HOLGART, "It's simply swamp tar mixed with flour heated over a fire. Unfortunately the only supply of swamp tar is in the swamps below Lumbridge. I can't fix my row boat without it."),
                    me("Ok, I'll try to find some."), END));
            return join(out, steps(me("Yes, I have some here."), handOver(p, n, ASKED_FOR_PASTE)));
        }
        return steps(me("Hello Holgart."), say(HOLGART, "Hello again land lover. There's some strange goings on, on that platform, I tell you."),
                menu("Select an Option", labels("Will you take me there?", "I'm keeping away from there."),
                        steps(me("Will you take me there?"), say(HOLGART, "Of course m'hearty. If that's what you want."),
                                perform(() -> travel(p, PLATFORM_LANDING, "You arrive at the fishing platform.")), END),
                        steps(me("I'm keeping away from there."), say(HOLGART, "Fair enough m'hearty."), END)));
    }
    /** "You give Holgart the swamp paste." - the paste and the stage move first; then the box and his two lines while he works. */
    private Step handOver(Player p, NPC n, int from) {
        return act(() -> q.takePaste(p, n, from)
                ? steps(item(SWAMP_PASTE, "You give Holgart the swamp paste."), perform(() -> repairBoat(n)), END)
                : steps(END));
    }

    private List<Step> holgartPlatform(Player p) {
        int s = q.valid(p) ? q.stage(p) : -1;
        if (s == FOUND_KENNITH) return steps(me("Holgart, something strange is going on here."),
                say(HOLGART_PLATFORM, "You're telling me, none of the sailors seem to remember who I am."),
                me("Apparently Kennith's father left for help a couple of days ago."),
                say(HOLGART_PLATFORM, "That's a worry, no-one's heard from him on shore. Come on, we'd better go look for him."),
                perform(() -> travel(p, ISLAND_LANDING, "You arrive on a small island.")), END);
        if (s == RESCUED) return steps(me("Did you get the kid back to shore?"),
                say(HOLGART_PLATFORM, "Yes, he's safe and sound with his parents. Your turn to return to land now adventurer."),
                me("Looking forward to it."), perform(() -> travel(p, WITCHAVEN_LANDING, "The boat arrives at Witchaven.")), END);
        return steps(me("Hey, Holgart."), say(HOLGART_PLATFORM, "Have you had enough of this place yet? It's really starting to scare me."),
                menu("Select an Option", labels("No, I'm going to stay a while.", "Okay, let's go back."),
                        steps(me("No, I'm going to stay a while."), say(HOLGART_PLATFORM, "Okay... you're the boss."), END),
                        steps(me("Okay, let's go back."), say(HOLGART_PLATFORM, "Okay m'hearty, jump on."),
                                perform(() -> travel(p, WITCHAVEN_LANDING, "The boat arrives at Witchaven.")), END)));
    }

    private List<Step> holgartIsland(Player p) {
        if (q.at(p, FOUND_KENNITH)) return steps(me("Where are we?"), say(HOLGART_ISLAND, "Someway off mainland still. You'd better see if me old matey's okay."), END);
        return steps(me("We'd better get back to the platform so we can see what's going on."), say(HOLGART_ISLAND, "You're right. It all sounds pretty creepy."),
                perform(() -> travel(p, PLATFORM_LANDING, "You arrive at the fishing platform.")), END);
    }

    // ---- Kennith ---------------------------------------------------------------------------------------------------------
    private List<Step> kennith(Player p) {
        int s = q.stage(p);
        if (s == BOAT_FIXED) return steps(me("Are you okay young one?"), say(KENNITH, "No, I want my daddy!"), me("Where is your father?"),
                say(KENNITH, "He went to get help days ago."),
                say(KENNITH, "The nasty fishermen tried to throw me and daddy into the sea. So he told me to hide here."),
                me("That's good advice, you stay here and I'll go try and find your father."),
                act(() -> { q.advance(p, BOAT_FIXED, FOUND_KENNITH); return steps(END); }));
        if (s == PAST_FISHERMEN || s == KENNITH_SCARED) return steps(me("Hello Kennith, are you okay?"), say(KENNITH, "No, I want my daddy."),
                me("You'll be able to see him soon. First we need to get you back to land, come with me to the boat."),
                say(KENNITH, "No!"), me("What, why not?"), say(KENNITH, "I'm scared of those nasty sea slugs. I won't go near them."),
                me("Okay, you wait here and I'll go figure another way to get you out."),
                act(() -> { q.advance(p, PAST_FISHERMEN, KENNITH_SCARED); return steps(END); }));
        if (s == WALL_KICKED || s == KENNITH_READY) return steps(me("Kennith, I've made an opening in the wall. You can come out through there."),
                say(KENNITH, "Are there any sea slugs on the other side?"), me("Not one."), say(KENNITH, "How will I get downstairs?"),
                me("I'll figure that out in a moment."), say(KENNITH, "Ok, when you have I'll come out."),
                act(() -> { q.advance(p, WALL_KICKED, KENNITH_READY); return steps(END); }));
        return steps(me("Are you okay?"), say(KENNITH, "I want to see daddy!"), me("I'm working on it."), END);
    }
    private List<Step> kennithHome(Player p) {
        String m = mister(p);
        return steps(me("Hello there, Kennith. How are you today?"), say(KENNITH, "Great " + m + "! Thanks again for rescuing me."),
                me("It was my pleasure Kennith. You take care now."), say(KENNITH, "Sure " + m + ". Goodbye now."), END);
    }

    // ---- Kent ------------------------------------------------------------------------------------------------------------
    private List<Step> kent(Player p) {
        int s = q.stage(p);
        String name = p.getDisplayName();
        if (s == FOUND_KENNITH) return steps(say(KENT, "Oh thank Saradomin! I thought I'd be left out here forever."),
                me("Your wife sent me out to find you and your boy. Kennith's fine by the way, he's on the platform."),
                say(KENT, "I knew the row boat wasn't sea worthy. I couldn't risk bringing him along but you must get him off that platform."),
                me("What's going on here?"),
                say(KENT, "Five days ago we pulled in a huge catch. As well as fish we caught small slug like creatures, hundreds of them."),
                say(KENT, "That's when the fishermen began to act strange."),
                say(KENT, "It was the sea slugs, they attack themselves to your body and somehow take over the mind of the carrier."),
                say(KENT, "I told Kennith to hide until I returned but I was washed up here."),
                say(KENT, "Please go back and get my boy, you can send help for me later."),
                act(() -> { q.advance(p, FOUND_KENNITH, FOUND_KENT); return q.at(p, FOUND_KENT) ? null : steps(END); }),
                say(KENT, name + " wait!"),
                perform(() -> { p.sendMessage("*slooop*"); p.sendMessage("He pulls a sea slug from under your top."); }),
                say(KENT, "A few more minutes and that thing would have full control of your body."),
                me("Yuck! Thanks Kent."), END);
        if (s == RESCUED) return steps(say(KENT, "Hello there, " + name + "!"), me("Hello again Kent."),
                say(KENT, "I never did get the chance to thank you properly for saving Kennith and myself."),
                me("Oh, don't be silly, it was nothing really."), say(KENT, "Play it down if you will. It was a truly brave thing you did."),
                me("I only did what anyone would have done in my position. I have to go now, take care."), say(KENT, "You too, " + name + ". Goodbye."), END);
        return steps(me("Hello."), say(KENT, "Oh my, I must get back to shore."), END);
    }

    // ---- Bailey ----------------------------------------------------------------------------------------------------------
    private List<Step> bailey(Player p, NPC n) {
        int s = q.stage(p);
        String name = p.getDisplayName();
        if (s == BOAT_FIXED || s == FOUND_KENNITH) return steps(me("Hello there."), say(BAILEY, "What? Who are you? Come inside quickly!"),
                say(BAILEY, "What are you doing here?"), me("I'm trying to find out what happened to a boy named Kennith."),
                say(BAILEY, "Oh you mean Kent's son. He's around somewhere, probably hiding if he knows what's good for him."),
                me("Hiding from what? What's got you so frightened?"), say(BAILEY, "Haven't you seen all those things out there?"), me("The sea slugs?"),
                say(BAILEY, "It all began about a week ago. We pulled up a haul of deep sea flatfish. Mixed in with them we found those slug things, but thought nothing of it."),
                say(BAILEY, "Not long after that my friends began to change, now they spend all day pulling in hauls of fish, only to throw back the fish and keep those nasty sea slugs."),
                say(BAILEY, "What am I supposed to do with those? I haven't figured out how to kill one yet, if I put them near the stove they squirm and jump away."),
                me("I doubt they would taste too good."), say(BAILEY, "This is no time for humour."), me("I'm sorry, I didn't mean to upset you."),
                say(BAILEY, "That's okay. I just can't shake the feeling that this is the start of something... Terrible."), END);
        if (s == RESCUED) return steps(me("Hello Bailey."),
                say(BAILEY, "Hello again. I saw you managed to get Kennith off the platform. Well done. He wasn't safe around those slugs."),
                me("Are you going to come back with us?"),
                say(BAILEY, "No, these fishermen are my friends, I'm sure they can be saved. I'm going to stay and try to get rid of all these slugs."),
                me("Do you have a way of removing the slugs once they've attached themselves to someone?"), say(BAILEY, "Not yet but I'll keep working on it."),
                me("I only hope they stay confined to the fishing platform."), say(BAILEY, "Yes, I dread to think what would happen if they got to Witchaven nearby."),
                say(BAILEY, "I guess I'll just have to keep an eye on things here until a way of removing the slugs can be found."),
                me("You're braver than most. Take care of yourself Bailey."), say(BAILEY, "You too " + name + "."), END);
        if (p.getInventory().containsItem(LIT_TORCH, 1)) return steps(act(() -> { q.heard(p); return null; }), me("I've managed to light the torch."),
                say(BAILEY, "Well done traveller, you'd better get Kennith out of here soon."),
                say(BAILEY, "The fishermen are becoming stranger by the minute, and they keep pulling up those blasted sea slugs."),
                me("Don't worry I'm working on it."), say(BAILEY, "Just be sure to watch your back. The fishermen seem to have taken notice of you."), END);
        List<Step> heat = steps(me("Hello."),
                say(BAILEY, "Oh, thank the gods it's you. They've all gone mad I tell you, one of the fishermen tried to throw me into the sea!"),
                me("They're all being controlled by the sea slugs."), say(BAILEY, "I figured as much."),
                me("I need to get Kennith off this platform, but I can't get past the fishermen."),
                say(BAILEY, "The sea slugs are scared of heat, I figured that out when I tried to cook them."));
        if (p.getInventory().containsItem(UNLIT_TORCH, 1))
            return join(heat, steps(act(() -> { q.heard(p); return null; }), me("I'd better find a way to light this torch, and soon."), END));
        return join(heat, steps(say(BAILEY, "Here."),
                act(() -> q.giveTorch(p, n) ? null : steps(END)),
                item(UNLIT_TORCH, "Bailey gives you a torch."),
                say(BAILEY, "I doubt the fishermen will come near you if you can get this torch lit."),
                say(BAILEY, "The only problem is all the wood and flint are damp... I can't light a thing!"), END));
    }

    // ---- the possessed fishermen ---------------------------------------------------------------------------------------------
    private List<Step> fisherman(Player p, int id) {
        List<Step> open = steps(me("Hello there."), box("His eyes are staring vacantly into space."));
        switch (Native950BossRandom.live().between(0, 5)) {
            case 0: return join(open, steps(say(id, "You are not part of our family..."), me("Umm. Not last time I checked."),
                    say(id, "Soon you will be... Soon you will..."), me("Really?"), say(id, "She is coming..."), END));
            case 1: return join(open, steps(say(id, "Must escape the blue.. Deep deep blue"), me("Pardon?"),
                    say(id, "Family... Under the blue... Must escape the blue..."), END));
            case 2: return join(open, steps(say(id, "Lost to us.. She is Lost to us..."), me("Who is lost?"), say(id, "Trapped by the light... Lost and trapped..."),
                    me("Ermm... So you don't want to tell me then?"), say(id, "Trapped... In stone and darkness..."), END));
            case 3: return join(open, steps(say(id, "Must find family..."), me("What?"), say(id, "Soon we will all be together..."), me("Are you ok?"),
                    say(id, "Must find family... They are all under the blue... Deep deep under the blue..."), me("Ermm... I'll leave you to it then."), END));
            case 4: return join(open, steps(say(id, "Below the deep, deep blue she waits..."), me("Who waits?"), say(id, "They came to her with fire and faith..."),
                    me("Who? Who came to who?"), say(id, "Too many... Too many..."), me("Too many what? Make sense!"), say(id, "Locked away for all eternity..."),
                    me("You'd better start making sense Sonny Jim or I'll..."), say(id, "Free... Soon to be free..."), END));
            default: return join(open, steps(say(id, "Free of the deep blue we are..."), say(id, "We must find..."), me("Yes?"), say(id, "a new home..."),
                    say(id, "We must leave this place..."), me("Where will you go?"), say(id, "Away.. Away to her..."), me("Riiight."), END));
        }
    }

    // ---- the crane -------------------------------------------------------------------------------------------------------------
    /** "Rotating the crane" after the wall: the stage commits first, then the transcript's two boxes; the scene ends with them. */
    List<Step> rescue(Player p) {
        return steps(act(() -> { if (!q.at(p, KENNITH_READY)) { Native950QuestScene.end(p); return steps(END); } q.set(p, RESCUED, 0); return null; }),
                box("Kennith scrambles through the broken wall..."),
                box("Down below, you see Holgart collect the boy from the crane and lead him away to safety."),
                perform(() -> Native950QuestScene.end(p)), END);
    }
}
