# ArcaneArtifacts — Paper 1.21.11

A starter plugin with 15 **non-combat utility artifacts** and a matching pixel-art resource pack. Requires Java 21.

## Included artifacts

| ID | Item | Ability |
|---|---|---|
| `blink` | Blinkstone | Short safe forward teleport |
| `windstep` | Windstep Charm | Speed for 20 seconds |
| `featherfall` | Featherfall Sigil | Slow falling for 20 seconds |
| `glow` | Glow Orb | Night vision for 90 seconds |
| `tide` | Tideglass | Water breathing for 60 seconds |
| `harvest` | Harvest Charm | Mature nearby crops |
| `repair` | Mending Rune | Repair the item held in the main hand |
| `recall` | Recall Stone | Record a location, then return to it in the same world |
| `homeward` | Homeward Token | Teleport to the world's spawn |
| `spring` | Springbound Seal | Give the player an upward boost |
| `miner` | Deepdelver Emblem | Haste for 30 seconds |
| `warmth` | Hearthstone | Fire resistance for 30 seconds |
| `waypoint` | Wayfinder | Display world-spawn coordinates |
| `sun` | Sun Dial | Clear weather in the current world |
| `dolphin` | Current Pearl | Dolphin's Grace for 30 seconds |

## Build the plugin JAR

The project targets Paper API `1.21.11-R0.1-SNAPSHOT` and Java 21.

- With Maven installed: run `mvn package` in this folder. The JAR will be `target/ArcaneArtifacts-1.0.0.jar`.
- Or push this folder to a GitHub repository. The included GitHub Actions workflow builds the JAR; open **Actions → Build ArcaneArtifacts → Artifacts** and download `ArcaneArtifacts-Paper-1.21.11`.

## Install on the server

1. Stop the Paper server.
2. Put `ArcaneArtifacts-1.0.0.jar` in the server's `plugins` folder.
3. Start the server and check the console for `ArcaneArtifacts enabled`.
4. As an operator, use `/artifact give <player> <id>` to give an artifact.
5. Right-click an artifact to activate it.

Example: `/artifact give YourPlayerName blink`

## Resource pack

Use `ArcaneArtifacts-Resource-Pack.zip` with Minecraft Java 1.21.11. For a local test, place the ZIP in `.minecraft/resourcepacks` and enable it in Options → Resource Packs. Players need the pack enabled to see the custom icons; without it, artifacts still function but look like amethyst shards.

## Notes

- Admin command permission: `arcaneartifacts.admin` (operators by default).
- Cooldowns are per-player and in-memory; they reset when the server restarts.
- This is a first implementation. Test on a backup/test world before adding it to a live SMP.
