package com.rs.game.player.client;

import static com.rs.game.player.client.Native950QBrokenHome.*;

/**
 * Wiki quick-guide room graph for Broken Home. Each room is a Gulvas source AABB copied into a
 * private one-room instance; edges are door/stairs slots the player Opens to move room-to-room.
 */
final class Native950QBrokenHomeRooms {
    private Native950QBrokenHomeRooms() { }

    /** Door / stairs slot on the current room's walls. */
    static final class Edge {
        final String slot;
        final int to;
        final int key;
        final boolean smoke;

        Edge(String slot, int to) { this(slot, to, 0, false); }
        Edge(String slot, int to, int key) { this(slot, to, key, false); }
        Edge(String slot, int to, int key, boolean smoke) {
            this.slot = slot; this.to = to; this.key = key; this.smoke = smoke;
        }
    }

    /** Interactable placed at a local offset from the room centre when the room loads. */
    static final class Fix {
        final int objectId;
        final int npcId;
        final int dx, dy;

        static Fix obj(int id, int dx, int dy) { return new Fix(id, -1, dx, dy); }
        static Fix npc(int id, int dx, int dy) { return new Fix(-1, id, dx, dy); }
        Fix(int objectId, int npcId, int dx, int dy) {
            this.objectId = objectId; this.npcId = npcId; this.dx = dx; this.dy = dy;
        }
    }

    static final class Room {
        final int id;
        final String name;
        final int x0, y0, x1, y1, plane;
        /** Preferred stand tile in source Gulvas coords; -1 = pick densest walkable tile in the AABB. */
        final int landX, landY;
        final boolean safe;
        final Edge[] edges;
        final Fix[] fixes;
        /** Quest flag: items granted once when first entering this room. */
        final int enterFlag;
        final int[] enterItems;

        Room(int id, String name, int x0, int y0, int x1, int y1, int plane, boolean safe,
             Edge[] edges, Fix[] fixes, int enterFlag, int... enterItems) {
            this(id, name, x0, y0, x1, y1, plane, -1, -1, safe, edges, fixes, enterFlag, enterItems);
        }

        Room(int id, String name, int x0, int y0, int x1, int y1, int plane, int landX, int landY,
             boolean safe, Edge[] edges, Fix[] fixes, int enterFlag, int... enterItems) {
            this.id = id; this.name = name;
            this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1; this.plane = plane;
            this.landX = landX; this.landY = landY;
            this.safe = safe; this.edges = edges; this.fixes = fixes == null ? NO_FIX : fixes;
            this.enterFlag = enterFlag; this.enterItems = enterItems == null ? NO_ITEMS : enterItems;
        }
    }

    private static final Fix[] NO_FIX = {};
    private static final int[] NO_ITEMS = {};
    private static final int ENTERED_SHIFT = 24; // high quest-flag bits unused by PATH/BOOK/STATUE

    // --- room ids (wiki order, corridors kept as discrete nodes) ---
    static final int FOYER = 0, SAFE1 = 1, HALL_A = 2, RAVEN_R = 3, SAFE1B = 4;
    static final int HALL_RAVEN = 5, HALL_B = 6, LIBRARY = 7;
    static final int TO_STATUE_1 = 8, TO_STATUE_2 = 9, TO_STATUE_3 = 10, TO_STATUE_4 = 11, STATUE_PUZ = 12;
    static final int STATUE_N = 13, UPPER_LAND = 14, UPPER_E1 = 15, UPPER_E2 = 16, STUDY = 17;
    static final int LOBBY_A = 18, LOBBY_B = 19, LOBBY_C = 20, LOBBY_UNBOLT = 21;
    static final int SPIDER_DOOR = 22, SERVANT = 23, FACELESS_R = 24;
    static final int TO_FOUR_1 = 25, TO_FOUR_2 = 26, TO_FOUR_3 = 27, TO_FOUR_4 = 28, FOUR_1 = 29;
    static final int FOUR_2 = 30, FOUR_3 = 31, FOUR_4 = 32, SCYTHE_BACK = 33;
    static final int TO_SHRINE_1 = 34, TO_SHRINE_2 = 35, TO_SHRINE_3 = 36, TO_SHRINE_4 = 37, TO_SHRINE_5 = 38;
    static final int SAFE2 = 39, SHRINE_R = 40;
    static final int PURPLE_1 = 41, PURPLE_2 = 42, PURPLE_3 = 43, SAFE_PURPLE = 44;
    static final int SKULL_HALL = 45, SKULL_DOOR = 46, SCRIBBLE = 47, PIANO_HALL = 48, PIANO_R = 49;
    static final int SKELE_HALL = 50, SKELE_R = 51, SKELE_OUT = 52, DOWN_KNIVES = 53;
    static final int BUTLER_R = 54, CLEAVER_HALL = 55, KNIVES_R = 56, ALK_DRAW = 57, ALK_PIG = 58, ALK_FURN = 59, ALK_CAUL = 60;
    static final int DOLL_R = 61, SNAKE_R = 62, TUSKS_UP = 63, TUSKS_R = 64, THIEF_PATH = 65, THIEF_R = 66;
    static final int SON_PATH = 67, SON_R = 68, SPIRIT_R = 69, NOOSE_PATH = 70, CUPBOARD_R = 71;
    static final int BASE_CORR = 72, ANCIENT_R = 73, GEAR_R = 74, CURSE_UP = 75, SENEC_R = 76, EXIT_HALL = 77;

    static final Room[] ROOMS;

    static Room get(int id) {
        if (id < 0 || id >= ROOMS.length || ROOMS[id] == null)
            throw new IllegalArgumentException("Unknown Broken Home room " + id);
        return ROOMS[id];
    }

    static int startRoom() { return FOYER; }

    /** Foyer island used when a section has no unique Gulvas AABB. */
    private static Room hall(int id, String name, Edge... edges) {
        return new Room(id, name, 2998, 6256, 3010, 6270, 0, false, edges, NO_FIX, 0);
    }

    private static Room safe(int id, String name, Edge[] edges, Fix[] fixes, int enterFlag, int... items) {
        return new Room(id, name, 2998, 6256, 3010, 6270, 0, true, edges, fixes, enterFlag, items);
    }

    private static Edge e(String slot, int to) { return new Edge(slot, to); }
    private static Edge e(String slot, int to, int key) { return new Edge(slot, to, key); }
    private static Edge smoke(String slot, int to) { return new Edge(slot, to, 0, true); }

    static {
        Room[] r = new Room[80];
        // Getting raven key
        // AABB hugs real foyer stairs/door island (3003,6261); land beside the stairs.
        r[FOYER] = new Room(FOYER, "Entrance hall", 2998, 6256, 3010, 6270, 0,
                3004, 6264, false,
                new Edge[]{e("W_S", SAFE1), e("EXIT", -1)}, NO_FIX, 0);
        r[SAFE1] = safe(SAFE1, "Safe room", new Edge[]{e("N", HALL_A), e("S", FOYER)},
                new Fix[]{Fix.obj(CLOCK_OBJ, 2, 0), Fix.obj(CHEST_MEAT, -2, 0)}, 0);
        r[HALL_A] = hall(HALL_A, "Corridor", e("W", RAVEN_R), e("S", SAFE1));
        r[RAVEN_R] = new Room(RAVEN_R, "Raven room", 2996, 6254, 3008, 6268, 0, false,
                new Edge[]{e("E", SAFE1B), e("W", HALL_A)}, NO_FIX, 1 << 0, KEY_RAVEN, CLOCK_HANDS);
        // enterFlag bit 0 = raven loot given (tracked in instance attrs, not quest flags)
        r[SAFE1B] = safe(SAFE1B, "Safe room", new Edge[]{e("E", HALL_RAVEN), e("N", HALL_A)},
                new Fix[]{Fix.obj(CLOCK_OBJ, 2, 0), Fix.obj(CHEST_MEAT, -2, 0)}, 0);
        r[HALL_RAVEN] = hall(HALL_RAVEN, "Raven door", e("E", HALL_B, KEY_RAVEN), e("W", SAFE1B));
        r[HALL_B] = hall(HALL_B, "Post-cutscene hall", e("S", LIBRARY), e("W", HALL_RAVEN));
        r[LIBRARY] = new Room(LIBRARY, "Library", 2996, 6254, 3008, 6268, 0, false,
                new Edge[]{e("W", TO_STATUE_1), e("W_BACK", HALL_B)},
                new Fix[]{Fix.obj(BOOKS, 1, 1)}, 0);

        r[TO_STATUE_1] = hall(TO_STATUE_1, "Hall", e("N", TO_STATUE_2), e("E", LIBRARY));
        r[TO_STATUE_2] = hall(TO_STATUE_2, "Hall", e("E", TO_STATUE_3), e("S", TO_STATUE_1));
        r[TO_STATUE_3] = hall(TO_STATUE_3, "Hall", e("N", TO_STATUE_4), e("W", TO_STATUE_2));
        r[TO_STATUE_4] = hall(TO_STATUE_4, "Hall", e("S_M", STATUE_PUZ), e("S", TO_STATUE_3));
        r[STATUE_PUZ] = new Room(STATUE_PUZ, "Statue puzzle", 2946, 6254, 2964, 6268, 0, false,
                new Edge[]{e("N", STATUE_N), e("S_M", TO_STATUE_4)},
                new Fix[]{Fix.obj(STATUE, -2, 0), Fix.obj(STATUE, 2, 0), Fix.obj(STATUE, 0, -2)}, 0);

        r[STATUE_N] = hall(STATUE_N, "Stairs landing", e("STAIRS_UP", UPPER_LAND), e("S", STATUE_PUZ));
        r[UPPER_LAND] = new Room(UPPER_LAND, "Upper landing", 2996, 6254, 3008, 6268, 1, false,
                new Edge[]{e("E", UPPER_E1), e("STAIRS_DOWN", STATUE_N)}, NO_FIX, 0);
        r[UPPER_E1] = hall(UPPER_E1, "Upper hall", e("E", UPPER_E2), e("W", UPPER_LAND));
        r[UPPER_E2] = hall(UPPER_E2, "Upper hall", e("W_S", STUDY), e("W", UPPER_E1));
        r[STUDY] = new Room(STUDY, "Ingram's study", 2990, 6228, 3002, 6240, 1, false,
                new Edge[]{e("E", LOBBY_A), e("E_BACK", UPPER_E2)},
                new Fix[]{Fix.obj(NOTES, 0, 0)}, 0);

        r[LOBBY_A] = hall(LOBBY_A, "Upper corridor", e("W_N", LOBBY_B), e("W", STUDY));
        r[LOBBY_B] = hall(LOBBY_B, "Upper corridor", e("W", LOBBY_C), e("E", LOBBY_A));
        r[LOBBY_C] = hall(LOBBY_C, "Upper corridor", e("S", LOBBY_UNBOLT), e("E", LOBBY_B));
        r[LOBBY_UNBOLT] = hall(LOBBY_UNBOLT, "Upstairs lobby", e("W", SPIDER_DOOR, KEY_SPIDER), e("N", LOBBY_C));
        r[SPIDER_DOOR] = hall(SPIDER_DOOR, "Spider door", e("S", SERVANT), e("E", LOBBY_UNBOLT));
        r[SERVANT] = new Room(SERVANT, "Servant room", 2996, 6258, 3008, 6270, 1, false,
                new Edge[]{e("W", FACELESS_R), e("N", SPIDER_DOOR)},
                new Fix[]{Fix.obj(DEAD_SERVANT, 1, 1)}, 0);
        r[FACELESS_R] = new Room(FACELESS_R, "Faceless servant", 2996, 6258, 3008, 6270, 1, false,
                new Edge[]{e("E", TO_FOUR_1), e("E_BACK", SERVANT)},
                new Fix[]{Fix.obj(CURTAIN, -1, 0), Fix.obj(FACELESS, 1, 0)}, 0);

        r[TO_FOUR_1] = hall(TO_FOUR_1, "Hall", e("N", TO_FOUR_2), e("W", FACELESS_R));
        r[TO_FOUR_2] = hall(TO_FOUR_2, "Hall", e("N", TO_FOUR_3), e("S", TO_FOUR_1));
        r[TO_FOUR_3] = hall(TO_FOUR_3, "Hall", e("E", TO_FOUR_4), e("S", TO_FOUR_2));
        r[TO_FOUR_4] = hall(TO_FOUR_4, "Hall", e("S_W", FOUR_1, KEY_STATUE), e("W", TO_FOUR_3));
        r[FOUR_1] = new Room(FOUR_1, "Statue one", 2946, 6254, 2964, 6268, 0, false,
                new Edge[]{e("W", FOUR_2), e("N", TO_FOUR_4)},
                new Fix[]{Fix.obj(STATUE, 0, 0)}, 1 << 5, EYE);
        r[FOUR_2] = new Room(FOUR_2, "Statue two", 2946, 6254, 2964, 6268, 0, false,
                new Edge[]{e("S", FOUR_3), e("E", FOUR_1)}, new Fix[]{Fix.obj(STATUE, 0, 0)}, 0);
        r[FOUR_3] = new Room(FOUR_3, "Statue three", 2946, 6254, 2964, 6268, 0, false,
                new Edge[]{e("E", FOUR_4), e("N", FOUR_2)}, new Fix[]{Fix.obj(STATUE, 0, 0)}, 0);
        r[FOUR_4] = new Room(FOUR_4, "Scythe key", 2946, 6254, 2964, 6268, 0, false,
                new Edge[]{e("W", SCYTHE_BACK), e("W_BACK", FOUR_3)}, new Fix[]{Fix.obj(STATUE, 0, 0)}, 1 << 1, KEY_SCYTHE, EYE);
        r[SCYTHE_BACK] = hall(SCYTHE_BACK, "Hall", e("N", TO_SHRINE_1), e("E", FOUR_4));

        r[TO_SHRINE_1] = hall(TO_SHRINE_1, "Hall", e("N", TO_SHRINE_2), e("S", SCYTHE_BACK));
        r[TO_SHRINE_2] = hall(TO_SHRINE_2, "Hall", e("W", TO_SHRINE_3), e("S", TO_SHRINE_1));
        r[TO_SHRINE_3] = hall(TO_SHRINE_3, "Hall", e("S", TO_SHRINE_4), e("E", TO_SHRINE_2));
        r[TO_SHRINE_4] = hall(TO_SHRINE_4, "Hall", e("E", TO_SHRINE_5), e("N", TO_SHRINE_3));
        r[TO_SHRINE_5] = hall(TO_SHRINE_5, "Scythe door", e("E", SAFE2, KEY_SCYTHE), e("W", TO_SHRINE_4));
        r[SAFE2] = safe(SAFE2, "Shrine safe room", new Edge[]{e("S_E", SHRINE_R), e("W", TO_SHRINE_5)},
                new Fix[]{Fix.obj(CHEST_MEAT, -2, 0)}, 0);
        r[SHRINE_R] = new Room(SHRINE_R, "Saradomin shrine", 2988, 6212, 3000, 6224, 1, true,
                new Edge[]{e("N", PURPLE_1), e("N_BACK", SAFE2)},
                new Fix[]{Fix.obj(SHRINE_OBJ, 0, 0), Fix.obj(CHEST_MEAT, 2, 0)}, 0);

        r[PURPLE_1] = hall(PURPLE_1, "Purple hall", smoke("S_E", PURPLE_2), e("S", SHRINE_R));
        r[PURPLE_2] = hall(PURPLE_2, "Shattered windows", smoke("W", PURPLE_3), e("E", PURPLE_1));
        r[PURPLE_3] = hall(PURPLE_3, "Purple hall", smoke("W", SAFE_PURPLE), e("E", PURPLE_2));
        r[SAFE_PURPLE] = safe(SAFE_PURPLE, "Safe area", new Edge[]{e("N", SKULL_HALL), e("E", PURPLE_3)}, NO_FIX, 0);
        r[SKULL_HALL] = hall(SKULL_HALL, "Hall", e("N", SKULL_DOOR, KEY_SKULL), e("S", SAFE_PURPLE));
        r[SKULL_DOOR] = hall(SKULL_DOOR, "Skull door", e("E_S", SCRIBBLE), e("S", SKULL_HALL));
        r[SCRIBBLE] = new Room(SCRIBBLE, "Ormod's scribblings", 2990, 6260, 3002, 6272, 0, false,
                new Edge[]{e("W", PIANO_HALL), e("W_BACK", SKULL_DOOR)},
                new Fix[]{Fix.obj(SCRIBBLINGS, 0, 0)}, 0);
        r[PIANO_HALL] = hall(PIANO_HALL, "Hall", e("N", PIANO_R), e("E", SCRIBBLE));
        r[PIANO_R] = new Room(PIANO_R, "Grand piano", 2980, 6238, 2994, 6250, 0, false,
                new Edge[]{e("W", SKELE_HALL), e("S", PIANO_HALL)},
                new Fix[]{Fix.obj(PIANO, 0, 0)}, 0);
        r[SKELE_HALL] = hall(SKELE_HALL, "Hall", e("S", SKELE_R), e("E", PIANO_R));
        r[SKELE_R] = new Room(SKELE_R, "Scorched skeleton", 2980, 6238, 2994, 6250, 0, false,
                new Edge[]{e("N", SKELE_OUT), e("N_BACK", SKELE_HALL)},
                new Fix[]{Fix.obj(SKELETON, 2, -1)}, 0);
        r[SKELE_OUT] = hall(SKELE_OUT, "Hall", e("E", DOWN_KNIVES), e("S", SKELE_R));
        r[DOWN_KNIVES] = hall(DOWN_KNIVES, "Stairs down", e("S_E", BUTLER_R), e("STAIRS_DOWN", BUTLER_R), e("W", SKELE_OUT));

        r[BUTLER_R] = new Room(BUTLER_R, "Butler", 2940, 6198, 2954, 6212, 2, false,
                new Edge[]{e("E", CLEAVER_HALL), e("STAIRS_UP", DOWN_KNIVES)},
                new Fix[]{Fix.obj(BUTLER, 0, 0)}, 0);
        r[CLEAVER_HALL] = hall(CLEAVER_HALL, "Cleaver door", e("N_E", KNIVES_R, KEY_CLEAVER), e("W", BUTLER_R));
        r[KNIVES_R] = new Room(KNIVES_R, "Knives corridor", 2960, 6196, 2972, 6210, 2, false,
                new Edge[]{e("S_E", ALK_DRAW), e("W", CLEAVER_HALL)}, NO_FIX, 0);
        r[ALK_DRAW] = new Room(ALK_DRAW, "Drawers", 2980, 6185, 2994, 6198, 2, false,
                new Edge[]{e("S", ALK_PIG), e("N", KNIVES_R)}, new Fix[]{Fix.obj(DRAWERS, 0, 0)}, 0);
        r[ALK_PIG] = new Room(ALK_PIG, "Pig", 2980, 6185, 2994, 6198, 2, false,
                new Edge[]{e("N_E", ALK_FURN), e("N", ALK_DRAW)}, new Fix[]{Fix.obj(PIG, 0, 0)}, 0);
        r[ALK_FURN] = new Room(ALK_FURN, "Furnace", 2980, 6185, 2994, 6198, 2, false,
                new Edge[]{e("S", ALK_CAUL), e("W", ALK_PIG)}, new Fix[]{Fix.obj(FURNACE, 0, 0)}, 0);
        r[ALK_CAUL] = new Room(ALK_CAUL, "Cauldron", 2980, 6185, 2994, 6198, 2, false,
                new Edge[]{e("S", DOLL_R), e("N", ALK_FURN)}, new Fix[]{Fix.obj(CAULDRON, -1, -1)}, 0);

        r[DOLL_R] = new Room(DOLL_R, "Frozen servant", 2980, 6185, 2994, 6198, 2, false,
                new Edge[]{e("E", SNAKE_R), e("N", ALK_CAUL)}, new Fix[]{Fix.obj(FROZEN, 0, 0)}, 0);
        r[SNAKE_R] = new Room(SNAKE_R, "Snake key", 2980, 6185, 2994, 6198, 2, false,
                new Edge[]{e("E_N", TUSKS_UP), e("LADDER", TUSKS_UP, KEY_SNAKE), e("W", DOLL_R)}, NO_FIX, 1 << 2, KEY_SNAKE);
        r[TUSKS_UP] = hall(TUSKS_UP, "Grand hall stairs", e("W", TUSKS_R, KEY_DOLL), e("STAIRS_UP", TUSKS_R), e("LADDER_DOWN", SNAKE_R));
        r[TUSKS_R] = new Room(TUSKS_R, "Tusks key", 2996, 6254, 3008, 6268, 1, false,
                new Edge[]{e("STAIRS_DOWN", TUSKS_UP), e("E", THIEF_PATH)}, NO_FIX, 1 << 3, KEY_TUSKS);
        r[THIEF_PATH] = hall(THIEF_PATH, "Hall", e("N", THIEF_R), e("S_E", THIEF_R, KEY_TUSKS), e("W", TUSKS_R));
        r[THIEF_R] = new Room(THIEF_R, "Thief", 2996, 6248, 3008, 6260, 0, false,
                new Edge[]{e("N", SON_PATH), e("LADDER", THIEF_PATH)},
                new Fix[]{Fix.obj(THIEF, 0, 0), Fix.obj(TRAP, -2, -1)}, 0);

        r[SON_PATH] = hall(SON_PATH, "Hall", e("S_W", SON_R), e("S", THIEF_R));
        r[SON_R] = new Room(SON_R, "Shrine of the son", 2980, 6260, 2994, 6272, 1, true,
                new Edge[]{e("W", SPIRIT_R), e("E", SON_PATH)},
                new Fix[]{Fix.obj(SHRINE_SON, 0, 0)}, 0);
        r[SPIRIT_R] = new Room(SPIRIT_R, "Emaciated spirit", 2996, 6254, 3008, 6268, 1, true,
                new Edge[]{e("E", NOOSE_PATH), e("STAIRS_UP", NOOSE_PATH), e("E_BACK", SON_R)},
                new Fix[]{Fix.npc(SPIRIT, 0, 1)}, 0);
        r[NOOSE_PATH] = hall(NOOSE_PATH, "Chase halls", smoke("E", CUPBOARD_R), e("S", CUPBOARD_R, KEY_NOOSE), e("W", SPIRIT_R));
        r[CUPBOARD_R] = new Room(CUPBOARD_R, "Cupboard", 2996, 6258, 3008, 6270, 1, false,
                new Edge[]{e("CUPBOARD", BASE_CORR), e("W", NOOSE_PATH)},
                new Fix[]{Fix.obj(CUPBOARD, 0, 0)}, 0);

        // Peephole corridor is south of the asylum (93707 @2956,6155,2) — keep a plane-1 approach room.
        r[BASE_CORR] = new Room(BASE_CORR, "Hidden basement", 2948, 6194, 2964, 6208, 1, false,
                new Edge[]{e("N", ANCIENT_R), e("PEEPHOLE", ANCIENT_R)},
                new Fix[]{Fix.obj(PEEPHOLE, 0, 2)}, 0);
        // Real ancient door @2954,6201,1; stairs east @2962,6201. Land east of the door by the stairs.
        // Cache already has the plate circuit — do not spawn extra statues/plates.
        r[ANCIENT_R] = new Room(ANCIENT_R, "Ancient door", 2948, 6192, 2964, 6208, 1,
                2960, 6201, false,
                new Edge[]{e("STAIRS_DOWN", GEAR_R), e("S", BASE_CORR)},
                NO_FIX, 0);
        // Mountaineering gear @2977,6202,1 — real pit room floor.
        r[GEAR_R] = new Room(GEAR_R, "Mountaineering gear", 2970, 6196, 2984, 6210, 1,
                2976, 6204, false,
                new Edge[]{e("STAIRS_UP", CURSE_UP), e("ROPE", CURSE_UP)},
                new Fix[]{Fix.obj(GEAR, 0, 0), Fix.obj(ROPE, 1, -1)}, 1 << 4, KEY_CHAINS, NABOR, KEY_DAGGER);
        r[CURSE_UP] = new Room(CURSE_UP, "Ingram's rantings", 2974, 6214, 2986, 6226, 1, false,
                new Edge[]{e("N", SENEC_R), e("STAIRS_DOWN", GEAR_R)},
                new Fix[]{Fix.obj(RANTINGS, 0, 0)}, 0);
        r[SENEC_R] = new Room(SENEC_R, "Senecianus", 2996, 6254, 3008, 6268, 0, false,
                new Edge[]{e("S", EXIT_HALL), e("S_BACK", CURSE_UP)},
                new Fix[]{Fix.npc(SENEC, 0, 0), Fix.npc(LENIAN, 2, 0)}, 0);
        r[EXIT_HALL] = hall(EXIT_HALL, "Exit", e("EXIT", -1), e("N", SENEC_R));

        ROOMS = r;
    }

    /** Local door tile offsets from room centre for each slot name. */
    static int[] slotOffset(String slot) {
        switch (slot) {
            case "N": case "N_BACK": return new int[]{0, 6};
            case "S": case "S_BACK": return new int[]{0, -6};
            case "E": case "E_BACK": return new int[]{6, 0};
            case "W": case "W_BACK": return new int[]{-6, 0};
            case "W_S": return new int[]{-6, -3};
            case "W_N": return new int[]{-6, 3};
            case "E_S": return new int[]{6, -3};
            case "E_N": return new int[]{6, 3};
            case "S_W": return new int[]{-3, -6};
            case "S_M": return new int[]{0, -6};
            case "S_E": return new int[]{3, -6};
            case "N_W": return new int[]{-3, 6};
            case "N_E": return new int[]{3, 6};
            case "N_M": return new int[]{0, 6};
            case "STAIRS_UP": case "STAIRS_DOWN": case "LADDER": case "LADDER_DOWN":
            case "CUPBOARD": case "PEEPHOLE": case "ROPE": return new int[]{0, 4};
            case "EXIT": return new int[]{0, -8};
            default: return new int[]{0, 6};
        }
    }

    static int slotObject(String slot) {
        if (slot.startsWith("STAIRS_UP")) return STAIRS_A;
        if (slot.startsWith("STAIRS_DOWN")) return STAIRS_D;
        if (slot.startsWith("LADDER")) return LADDER;
        if (slot.equals("CUPBOARD")) return CUPBOARD;
        if (slot.equals("PEEPHOLE")) return PEEPHOLE;
        if (slot.equals("ROPE")) return ROPE;
        if (slot.equals("EXIT")) return DOOR_PLAIN;
        return DOOR;
    }
}
