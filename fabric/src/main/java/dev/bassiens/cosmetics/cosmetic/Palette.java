package dev.bassiens.cosmetics.cosmetic;

public final class Palette {
	public static final String[] NAMES = {"Orange", "Black", "White", "Purple", "Pink", "Blue", "Gold", "Red"};
	private static final int[] COLORS = {
		0xFFE8862E, 0xFF2B2B33, 0xFFEDEDED, 0xFF8E4FD0, 0xFFF28AB8, 0xFF3F7FE0, 0xFFF5C83C, 0xFFC8383C
	};

	private Palette() {}

	public static int color(int index) {
		return COLORS[Math.floorMod(index, COLORS.length)];
	}

	public static int defaultIndex(Cosmetic cosmetic) {
		return switch (cosmetic) {
			case CAT_EARS, FOX_TAIL -> 0;
			case HALO -> 6;
			case TOP_HAT -> 1;
		};
	}
}
