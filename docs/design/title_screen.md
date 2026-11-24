# Design: Title screen

Part of [design.md](../../design.md) (the story, tone and priorities are there).

## Title screen

- **Custom main menu screen:** done (checked in game) (`client/HorrorTitleScreen.java`, shown instead of the vanilla title screen). A near-black screen; the normal Minecraft logo with the splash text at the top left; the menu (Singleplayer, Multiplayer, Mods, Options, Quit) as smears of dried blood from the bottom left edge, each its own shape, running well past its label and wiped out to the right; the one under the pointer (or picked with the keyboard) flows: it brightens to a wet red, creeps a little further out, its drips run down and a sheen keeps gliding along it, then it settles back when the pointer leaves; two pale support-link boxes at the bottom right (Discord, Ko-fi: placeholders that say "Link coming soon" until the URLs are filled in, `DISCORD_URL`/`KOFI_URL`); and Odie (his own model) standing toward the right, as tall as the screen, tipping his hat to the player, dimly lit and fading into the dark at his feet, his face lost in shadow under the brim. GIVE ME BACK MY SKIN MARYL sits in the bottom middle, patchy like old ink, in a dried-blood red, in IM Fell English Italic slanted far over; below it, Forge's version lines and Mojang's credits link, small. (The very first title screen opens before Forge passes events on, so it's swapped out on the first tick.) Art made by `art/tools/title_screen_art.py`. **Open:** the Discord and Ko-fi links.
- **Menu backgrounds:** done (to check in game) (`client/HorrorScreens.java`). Every menu outside a world (Singleplayer, the multiplayer warning and server list, Options, Mods and the rest, other mods' menus too) has the title screen's art behind it instead of the vanilla panorama: the near-black and Odie, dimmed a little so the menu reads over him. Menus opened inside a world keep the blurred world behind them.
- **Loading and saving screens:** done (to check in game) (`client/HorrorScreens.java`). The screens while a world opens and closes (reading the world, preparing it, loading terrain, saving) and while going through a Nether or End portal have the title screen's look instead of the vanilla panorama: the same near-black, the mod's name in dried-blood red in the middle, the message under it in pale text, and while the world is being prepared a thin line of blood filling up under it (in place of the vanilla chunk map).

### Splash texts

Done: `assets/minecraft/texts/splashes.txt` **replaces** the vanilla list, and `client/ModSplashes.java` blocks vanilla's holiday splashes and the rare "<name> IS YOU", so only these lines ever show. Each line is styled with `§` codes (chosen per line by the user; see the file).

- My eczema is really killing me…
- Maryl said I needed to grow thicker skin.
- What are you wearing?
- Is that your birthday suit?
- I'm sorry.
- WHERE IS MY SKIN, MARYL!
- Don't eat my skin. I need it.
- This skin doesn't fit me.
