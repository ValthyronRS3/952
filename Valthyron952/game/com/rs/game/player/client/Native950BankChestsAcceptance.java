package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.player.ControlerManager;
import com.rs.game.player.controllers.Controller;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Paired-cache and encrypted-input checks for common bank chests' previously missing Use service. */
public final class Native950BankChestsAcceptance {
    public static void main(String[] args) throws Exception {
        try {
            if (args.length != 1) throw new IllegalArgumentException("Supply the flat cache directory");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World.getInstance().execute(() -> {
                Native950BankChests.verifyCacheBindings();
                try (Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture()) { check(f); }
                return null;
            }).get(120, TimeUnit.SECONDS);
            System.out.println("PASS: " + Native950BankChests.IDS.length + " pinned bank-chest identities; ordinary Use and slot-1 Use open native bank; wrong options, special chests and controller veto rejected");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    private static void check(Native950ProductionThirdPassAcceptance.Fixture f) throws Exception {
        for (int id : Native950BankChests.IDS) {
            WorldObject object = new WorldObject(id, 10, 0, 3215, 3257, 0);
            String[] options = object.getDefinitions().options;
            require(Native950Bankers.isBankObject(object), "Not recognized as banking scenery: " + id);
            for (int slot = 1; slot <= 5; slot++) {
                Native950Bankers.Service actual = Native950Bankers.objectService(object, slot);
                String option = options[slot-1];
                Native950Bankers.Service expected = ("Use".equals(option) || "Open".equals(option)) ? Native950Bankers.Service.BANK
                        : "Collect".equals(option) ? Native950Bankers.Service.COLLECT
                        : "Load Last Preset from".equals(option) ? Native950Bankers.Service.LAST_PRESET : null;
                require(actual == expected, "Wrong service for chest " + id + " slot " + slot);
            }
            require(Native950Bankers.objectService(object, 0) == null && Native950Bankers.objectService(object, 6) == null,
                    "Invalid option admitted");
        }
        // Dedicated multilocs / decorative shells keep their own owners (not this ordinary table).
        for (int id : new int[]{112369,112405,125115,134035,14382,102793,106585,117840,125262,24207}) {
            WorldObject special = new WorldObject(id, 10, 0, 3215, 3257, 0);
            require(!Native950BankChests.isOrdinaryChest(special), "Special chest admitted: " + id);
            if (id == 112369 || id == 112405 || id == 125115 || id == 134035) {
                String[] options = special.getDefinitions().options;
                if (options != null) for (int slot = 1; slot <= options.length; slot++) if ("Use".equals(options[slot-1]))
                    require(Native950Bankers.objectService(special, slot) != Native950Bankers.Service.BANK, "Special chest bypasses its owner");
            }
        }
        for (int id : new int[]{83634,20607,115427,89398,92692}) {
            f.clear(); WorldObject chest = f.station(id); int option = useOption(chest);
            f.object(chest, option); f.run(4);
            require(f.input.snapshot().bankOpen, "Encrypted Use did not open chest " + id + " option " + option);
            f.input.walking(); f.run(2);
            require(!f.input.snapshot().bankOpen, "Walking did not close chest bank");
        }
        f.clear(); WorldObject chest = f.station(83634);
        Controller veto = new Controller() {
            @Override public void start() { }
            @Override public boolean processObjectClick2(WorldObject object) { return false; }
        };
        Field controller = ControlerManager.class.getDeclaredField("controler"); controller.setAccessible(true);
        Field initialized = ControlerManager.class.getDeclaredField("inited"); initialized.setAccessible(true);
        Object previous = controller.get(f.player.getControlerManager());
        boolean previousInitialized = initialized.getBoolean(f.player.getControlerManager());
        controller.set(f.player.getControlerManager(), veto); initialized.setBoolean(f.player.getControlerManager(), true);
        try {
            f.object(chest, useOption(chest)); f.run(4);
            require(!f.input.snapshot().bankOpen, "Bank Use ignored the controller veto");
        } finally {
            controller.set(f.player.getControlerManager(), previous);
            initialized.setBoolean(f.player.getControlerManager(), previousInitialized);
        }
    }

    private static int useOption(WorldObject object) {
        String[] options = object.getDefinitions().options;
        for (int i = 0; i < options.length; i++) if ("Use".equals(options[i])) return i + 1;
        throw new AssertionError("No Use option");
    }
    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
