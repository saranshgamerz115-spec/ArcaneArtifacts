# ArcaneArtifacts

Paper 1.21.11 / Java 21 plugin for a Survival SMP. Adds ten non-combat magic utility artifacts.

## Build
Run `mvn clean package` with Java 21 and Maven installed. The plugin JAR is created in `target/`.

## Install
1. Upload `target/ArcaneArtifacts-1.0.0.jar` to your server's `plugins` folder.
2. Restart the Paper server.
3. Use `/arcane list` and `/arcane give <player> <artifact-id>` as an operator.

## Artifacts
- `wayfinder` — teleport to safe world spawn
- `skyglass` — short flight and slow falling
- `mender` — restore health/food and clear selected effects
- `tidecaller` — water breathing, dolphin's grace and night vision
- `groveheart` — grow nearby crops
- `echo_lantern` — night vision and subtle ground markers
- `recall_stone` — teleport to a safe respawn point in the same world
- `hearth_charm` — fire resistance and slow falling
- `builder_prism` — grants scaffolding
- `companion_bell` — summons a temporary, friendly Allay

Recipes use rare ingredients plus diamond, gold, amethyst and netherite materials. Right-click an artifact to activate it. Cooldowns are per-player and per-artifact.

## Resource pack
Use the accompanying `ArcaneArtifacts-Resource-Pack.zip`. This pack uses custom model data on selected base items. Enable it on your client or configure it as your server resource pack.
