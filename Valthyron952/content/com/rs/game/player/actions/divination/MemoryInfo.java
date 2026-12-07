package com.rs.game.player.actions.divination;

/**
 * Stores all Memory information.
 *
 * @author Noel
 *
 * Fourth pass (950): conversion experience is the post-16-February-2026 "Early-Game Rebalance" set
 * quoted on each memory page (RS3 wiki: Pale memory 4, Flickering 4.6, Bright 5.6, Glowing 7.7,
 * Sparkling 13, Gleaming 19, Vibrant 25, Lustrous 32, Brilliant 35, Radiant 38, Luminous 42,
 * Incandescent 45, Elder 33.5). Ordinals 0..11 must not move: they index the saved boon flags.
 */
public enum MemoryInfo {

	PALE(29384, 29384, 29313, 1, 4.0),
	FLICKERING(29385, 29396, 29314, 10, 4.6),
	BRIGHT(29386, 29397, 29315, 20, 5.6),
	GLOWING(29387, 29398, 29316, 30, 7.7),
	SPARKLING(29388, 29399, 29317, 40, 13.0),
	GLEAMING(29389, 29400, 29318, 50, 19.0),
	VIBRANT(29390, 29401, 29319, 60, 25.0),
	LUSTROUS(29391, 29402, 29320, 70, 32.0),
	BRILLIANT(29392, 29403, 29321, 80, 35.0),
	RADIANT(29393, 29404, 29322, 85, 38.0),
	LUMINOUS(29394, 29405, 29323, 90, 42.0),
	INCANDESCENT(29395, 29406, 29324, 95, 45.0),
	/** Appended, like WispInfo.ELDER, so ordinals 0..11 stay stable for saved boon flags. */
	ELDER(31326, 31327, 31312, 75, 33.5);

	private final int level;
	private final int memoryId;
	private final int enrichedMemoryId;
	private final int energyId;
	private final double xp;

	MemoryInfo(int memoryId, int enrichedMemoryId, int energyId, int level, double xp) {
		this.memoryId = memoryId;
		this.enrichedMemoryId = enrichedMemoryId;
		this.energyId = energyId;
		this.level = level;
		this.xp = xp;
	}

	public int getLevel() {
		return level;
	}

	public int getMemoryId() {
		return memoryId;
	}

	public int getEnrichedMemoryId() {
		return enrichedMemoryId;
	}

	/** The pale tier has no enriched memory. */
	public boolean hasEnriched() {
		return this != PALE;
	}

	public double getXp() {
		return xp;
	}

	public int getEnergyId() {
		return energyId;
	}
}
