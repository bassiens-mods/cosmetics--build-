package dev.bassiens.cosmetics.library;

/** One bundled cosmetic. {@code kind} is "hat", "wings" or "pet". */
public record Entry(int id, String kind, String name) {}
