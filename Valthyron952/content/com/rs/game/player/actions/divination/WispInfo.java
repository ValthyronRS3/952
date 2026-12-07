package com.rs.game.player.actions.divination;

/**
 * Stores all Wisp NPC information.
 *
 * @author Noel.
 *
 * Fourth pass (950): ids are spelled out instead of derived, so the Elder tier (whose NPC ids are
 * not contiguous with the ordinary colonies) can be appended without disturbing ordinals 0..11 --
 * those ordinals are load-bearing for {@link MemoryInfo}, for the saved boon flags and for old
 * player snapshots. Harvest experience is the post-16-February-2026 "Early-Game Rebalance" set
 * published on each wisp page (RS3 wiki: Pale wisp ... Incandescent wisp, Elder wisp).
 */
public enum WispInfo {

	PALE(18150, 18150, 18173, 18173, 1, 1.3, 29313, 29384, 29384),
	FLICKERING(18151, 18152, 18174, 18175, 10, 2.3, 29314, 29385, 29396),
	BRIGHT(18153, 18154, 18176, 18177, 20, 3.5, 29315, 29386, 29397),
	GLOWING(18155, 18156, 18178, 18179, 30, 4.6, 29316, 29387, 29398),
	SPARKLING(18157, 18158, 18180, 18181, 40, 5.5, 29317, 29388, 29399),
	GLEAMING(18159, 18160, 18182, 18183, 50, 6.0, 29318, 29389, 29400),
	VIBRANT(18161, 18162, 18184, 18185, 60, 7.0, 29319, 29390, 29401),
	LUSTROUS(18163, 18164, 18186, 18187, 70, 8.0, 29320, 29391, 29402),
	BRILLIANT(18165, 18166, 18188, 18189, 80, 9.0, 29321, 29392, 29403),
	RADIANT(18167, 18168, 18190, 18191, 85, 10.0, 29322, 29393, 29404),
	LUMINOUS(18169, 18170, 18192, 18193, 90, 11.0, 29323, 29394, 29405),
	INCANDESCENT(18171, 18172, 18194, 18195, 95, 12.0, 29324, 29395, 29406),
	/** Elder Halls tier; appended so the ordinals above stay exactly where old snapshots expect them. */
	ELDER(13614, 13615, 13616, 13627, 75, 8.5, 31312, 31326, 31327);

	private final int npcId;
	private final int enrichedNpcId;
	private final int springNpcId;
	private final int enrichedSpringNpcId;
	private final int level;
	private final double harvestXp;
	private final int energyId;
	private final int memoryId;
	private final int enrichedMemoryId;

	WispInfo(int npcId, int enrichedNpcId, int springNpcId, int enrichedSpringNpcId, int level,
			double harvestXp, int energyId, int memoryId, int enrichedMemoryId) {
		this.npcId = npcId;
		this.enrichedNpcId = enrichedNpcId;
		this.springNpcId = springNpcId;
		this.enrichedSpringNpcId = enrichedSpringNpcId;
		this.level = level;
		this.harvestXp = harvestXp;
		this.energyId = energyId;
		this.memoryId = memoryId;
		this.enrichedMemoryId = enrichedMemoryId;
	}

	public static WispInfo forNpcId(int id) {
		for (WispInfo info : WispInfo.values()) {
			if (info.getNpcId() == id)
				return info;
		}
		return null;
	}
	public static WispInfo forEnergyId(int id) {
		for (WispInfo info : WispInfo.values()) {
			if (info.getEnergyId() == id)
				return info;
		}
		return null;
	}
	public double getHarvestXp() {
		return harvestXp;
	}

	public int getNpcId() {
		return npcId;
	}

	public int getSpringNpcId() {
		return springNpcId;
	}

	public int getEnrichedSpringNpcId() {
		return enrichedSpringNpcId;
	}

	public int getEnrichedNpcId() {
		return enrichedNpcId;
	}

	/** The pale tier has no enriched wisp, spring or memory at all. */
	public boolean hasEnriched() {
		return this != PALE;
	}

	public int getLevel() {
		return level;
	}

	public int getEnergyId() {
		return energyId;
	}

	public int getMemoryId() {
		return memoryId;
	}

	public int getEnrichedMemoryId() {
		return enrichedMemoryId;
	}

	public MemoryInfo memory() {
		return MemoryInfo.values()[ordinal()];
	}
}
