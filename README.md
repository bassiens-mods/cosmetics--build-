# Cosmetics

Client-side Fabric mod for Minecraft 1.21.11 (Java 21): a wardrobe for your own avatars and
cosmetics, running on the official Figura 1.21.11 avatar engine, so each avatar's own Lua scripts
and physics libraries run unchanged.

- `\` opens the menu (Skins, Hats, Wings, Pets, Extra); `Shift` + `\` switches outfit.
- Hold `B` for the avatar's action wheel.
- Avatars live in `figura/avatars/`; the bundled ones are copied there on first start.
- Remove any separate Figura jar and older cosmetics jars: this jar replaces them.
- Jiggle, Power and Shake affect the hat and pet items only; skins use their own physics.

Build: `./gradlew build`, jar in `fabric/build/libs/`.

Engine: [FiguraMC/Figura](https://github.com/FiguraMC/Figura), PolyForm Noncommercial 1.0.0
(see `LICENSE.md` and `CREDITS`). Not for sale or commercial use.
