package dev.bassiens.cosmetics.cosmetic;

/** Built-in cosmetics shown in the menu. */
public enum Cosmetic {
	CAT_EARS("Cat Ears"),
	FOX_TAIL("Fox Tail"),
	HALO("Halo"),
	TOP_HAT("Top Hat");

	public final String title;

	Cosmetic(String title) {
		this.title = title;
	}
}
