# Working in this repository

## Ask the owner first
Before building something new or changing how something works, ask the owner questions, with suggested answers to pick from,
until it is clear exactly what they want and expect. Then build that. Look up what the code or earlier answers already say
instead of asking it.

For a major feature (a new plugin, game mode, system or big rework; not fixes, balance numbers, textures or small additions), search GitHub first,
before designing or writing code: find projects that do something similar, read how the best few work, and tell the owner in plain words
what they are (with links), what is worth taking over and what ours should do differently. Talk that through with the owner, then build.
Take ideas, not code, unless the licence allows it (GPL/AGPL code never goes into our plugins).

## This branch
- `mc-26.2` is Reef for Minecraft 26.2 (Java 25). `main` is still 1.21.11, which is what the live servers download. Commit 26.2 work here and don't merge it into `main`.
- Pushing here publishes the `dev-mc-26.2` release.

## Git
- Commit and push straight to `main`. The owner doesn't want pull requests or feature branches; they asked not to have to merge each change.
- Before pushing, make sure the change builds: pushing to `main` runs `.github/workflows/build.yml`, which builds the jar and publishes it as the `dev-main` release. Servers and the Ginjer Panel shard egg download that release, so a broken `main` reaches servers on their next update.

## The project
- Reef is a Paper fork built with paperweight. Minecraft source changes are patches in `reef-server/minecraft-patches/features/`; Reef's own classes are in `reef-server/src/main/java/dev/reef/`.
- Sharding is `dev/reef/sharding/Sharding.java` (see `SHARDING.md`). Nodes and GinjerMap call its `ownsBlock` and `ownerAt` by reflection, so keep those signatures.
- Related repositories: `ginjerul/ginjer-nodes` (Nodes and GinjerMap) and `ginjerul/ginjer-panel` (the Pelican plugin that manages sharded networks).
