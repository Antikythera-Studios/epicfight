# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]
### Added
- The player in battle mode now fades when the camera is close with Shoulder Surfing, like the vanilla player (#2285).
- New settings screen with tabs, a description for every option, and buttons to save or discard your changes.
- Emotes: hold Y to open the emote wheel, where you can also edit it. Datapacks can add their own.
- Datapack item files can now set `swing_sound`, `hit_sound` and `hit_particle` for weapons, like on 1.21.1.
- New `maxPassiveSkills` game rule for how many passive skills a player can equip, up to 16.
- Skills can now be unequipped in the skill window, which also stays open after you pick one.

### Changed
- The red outline on the targeted entity is now off by default. It can be turned on in the graphics settings.
- All passive skills now share one slot button in the skill window.
- Dodging and getting up from a knockdown now need you to stand on the ground.
- Dash attacks now need a short sprint first, and end the sprint.
- Weapons now stay in the hands while riding.
- Greatswords, longswords, tachis, spears, daggers and the uchigatana have new looks, with hitboxes and trails that match.

### Fixed
- Weapons that keep their target at a distance with `reach` now have colliders long enough to hit it (#2186).
- GeckoLib and AzureLib armor that leaves out some faces now shows its own model in battle mode (#2626).
- Modded armor no longer shows scrambled or missing pieces depending on the order you put it on.
- Capes and other loose parts of modded armor and trinkets now keep moving in battle mode.
- Armor now updates right away when its dye, trim or modules change while you wear it.
- Modded armor now fits both slim and wide players at the same time.
- Mobs riding a chicken, spider or other mob now chase and attack.
- Clicking on a text box again now lets you type in it.
- Players now play the shot animation when they fire a crossbow (#2606).
- The neck no longer bends too far when flying up or down with an elytra (#2633).
- The skill of a held weapon no longer stays after dying with `keepSkills` on (#2608).
- Fixed a log spam with enchanted items and mods that merge render layers (#2615).

## [20.15.5] - 2026-12-21
### Added
- Weapons can now be used from either hand. Attacks, guards, skills and bows are mirrored when the weapon is in the offhand.
- Switching hands now has its own motion: the player passes the weapon over and steps into the new stance.
- Datapack weapons that need both hands can allow this with `can_lead_from_offhand`.
- The datapack editor can now change how fast attack animations play (#1787).
- Imported animations can now be trimmed in the datapack editor (#2243).
- The layers of any living animation can now be changed in the datapack editor (#2243).
- Weapon innate skills can now be made in the datapack editor, with your own icon (#2243).
- Imported animations can now be removed in the datapack editor, without a restart (#2324).
- KubeJS skills can now set their cost, cooldown and description with `consumption` and `description`.
- KubeJS scripts can now use categories from addons and play animations by their id.
- New armor enchantments: Lightweight (less weight) and Unshakable (more stun armor) (#2570).
- New weapon enchantments: Impactful (more impact) and Armor Piercing (more armor negation).
- Skills can now require other skills to be equipped with `canEquip`. It works in KubeJS too (#1886).
- Locking on to a mount now targets its rider first. You can turn this off in the control options (#2549).
- You can now choose which items keep the TPS camera centered in the graphic options (#1562).
- Weapons now reach further with more entity reach, like from other mods. Datapack weapons can set `reach` (#2186).

### Changed
- Eating, drinking, the spyglass, shields and mining now share one animation for both hands.
- Attacks aimed at a rider now hit the rider before the mount.
- The datapack editor has a new look.
- The datapack editor now shows where you can drop files.
- Error messages in the datapack editor now say what is wrong, where it is and how to fix it.

### Fixed
- Bows and crossbows in the offhand are no longer invisible in first person while being used.
- Tachis and spears in the offhand are now held the same way as in the main hand.
- Weapons from datapacks no longer fall back to the sword moveset when the weapon type has capital letters in its name.
- One broken weapon type in a datapack no longer stops everyone from joining the server.
- Servers no longer fail to start when a datapack weapon uses a skill from a missing addon.
- The stats of a weapon in the main hand now update when you put a shield in the offhand or take it away.
- Guard, parry and the longsword stance now block attacks while you look straight up or down.
- Armor now shines correctly in combat mode with shader packs.
- Detailed (PBR) textures on armor and mobs are no longer stretched with shader packs.
- Attacks that start with a jump now reach their full height with every weapon.
- Right clicking while looking straight down in the TPS camera no longer turns your character.
- Glowing and enchanted skin pixels from Entity Texture Features are no longer invisible. Glowing mob textures work too.
- The datapack editor now tells you when files of a pack could not be imported.
- The datapack editor no longer loses animation settings and trail settings when you open and export a pack.
- The datapack editor no longer crashes on colliders written without decimals.
- Dropping a wrong file into the datapack editor no longer removes your current pack.
- Items in the datapack editor now show weapon types made in the same pack.
- KubeJS skills no longer crash the game when the category or texture is missing, or when the script has a mistake.
- KubeJS skills with a cooldown or weapon charge can now be used. Their stack size and duration work too.
- KubeJS weapon skills now show their icon, and charged skills no longer get stuck.
- KubeJS scripts can now use Epic Fight skills and players on dedicated servers without errors.
- Using an item no longer stops when the item in the other hand changes, like with the Galena Gauntlet from Alex's Caves (#1541).
- Arms that other mods pose while an item is used now show in combat mode too (#1541).

## [20.15.4] - 2026-12-17
### Fixed
- Fixed a crash on startup with the newest Better Lock On.
- Fixed a crash with Avalon and Dungeons and Combat EpicFied when they draw armor.
- Enchanted armor no longer turns black when Better Lock On fades your character.

## [20.15.3] - 2026-12-17
### Added
- Option to dodge backward when no direction is held (#2582).
- Option to pick your own color for charged weapon skill icons (#2595).
- Seven skill books that had no source, like Meteor Slam and Revelation, now drop from bosses, mobs and chests (#1536).
- Mobs now have their own blood color, like purple for endermen and green for zombies.
  You can set it for any mob, even from other mods, in the datapack editor (#1474).

### Changed
- Weapon skill icons are gray while charging and show their own colors when ready (#2595).
- A successful parry now interrupts melee attackers and pushes them away (#2043).

### Fixed
- Legs stay bent and on the ground while attacking and moving (#2624).
- You can attack while riding any saddled mount, like pigs and striders (#2561).
- Worlds load much faster in big modpacks with lots of loot tables (#2609).
- Mobs given Epic Fight's custom renderer are no longer see-through or black with shaders (#1921).
- Animations exported from the datapack editor are no longer twice the size (#2321).
- Mobs patched by a datapack keep fighting after using /reload in singleplayer.
- Holding the use key no longer spams item use with guard skills (#2550).
- Fixed a freeze caused by empty looping animations (#2625).
- Unbound Epic Fight keys no longer spam GL errors in the log (#2558).
- Fixed OpenGL error spam on some graphics cards (#2556).
- Fixed a crash when watching replays (#2599).
- Liechtenauer now cancels when you press the skill key again (#2208).
- Berserker's tooltip no longer swaps attack damage and attack speed (#2229).
- Mob health bars no longer show hidden effects (#2607).
- Fixed old players staying in memory after respawning or changing worlds (#2596).
- Fixed a crash when guarding at Create's double sliding doors (#2471).
- Crossbow reload animation now follows Quick Charge (#2606).
- Fixed wrong skin textures on the legs, sleeves and hat (#2221).
- Guard skill works again with two-handed weapons while holding a shield (#2552).
- Fixed a crash with weapons that have no style (#2293).
- Fixed a crash when an enderman gets enraged after its AI was turned on late (#2574).
- Saving a datapack in the editor no longer removes mob combat behaviors and weapon trails (#2344, #2091).
- Fixed a crash with Create blocks in Lost Cities worlds (#2575).
- Fixed a crash when a mob's offhand weapon changes (#2477).
- Weapon stats no longer stay on you after putting some spears away.
- Guard no longer gets stuck when attacking and letting go of guard quickly (#2074).
- Fixed a crash on startup with the Better Lock On mod.
- Fixed a crash with the newest versions of 3D Skin Layers.
- Armor glint now always follows your glint settings, and shows on see-through armor too.
- Fixed garbage pixels on armor with trims.
- Right clicking in the third person camera no longer hits the wrong block with Valkyrien Skies (#2362).
- Fixed a crash when looking at Automobility slopes with a tool in hand (#2090).
- The ender dragon's eyes glow again (#2545).
- Guard and shields now block vex and wither dashes coming from the front (#2057).
- First person attacks are visible again while gliding with an elytra (#1994).
- You can dig with weapons again in vanilla mode (#2062).
- Fixed stamina staying at zero with First Aid (#1759, #2008).
- Weapon trails now match the size of resized players and mobs (#1594, #2473).
- Fixed a crash when turning into a werewolf with the Werewolves mod (#1851).
- Fixed twisted heads and bodies after switching to vanilla mode (#1415).
- The uchigatana sheath now follows the sword's custom model data (#1601).
- The Vengeance sound no longer plays twice (#2566).
- Fixed blocks turning gray when looking at them with shaders (#2126).
- Skill books and uchigatanas no longer show up twice as often as intended in chests.
- The ender dragon's skill books fall on the ground when your inventory is full.

### For Devs
- Removed the unused Blooming effect leftovers and `EpicFightPotions`.
- Removed unused classes: `AssassinationSkill`, `BlastParticle`, `ExtendedRarity`, `GrapplingHitAnimation`, `MultiLineCollider`, `PlaneCollider`, `ShaderParsingException`, `UniversalBlockEntityType` and the empty JEI plugin.

## [20.15.2] - 2026-11-02
### Fixed
- Armor could bind to the wrong body part depending on how many mods were loaded.
- Armor from a model library rendered as plain boxes when a shader mod was installed.

## [20.15.1] - 2026-10-26
### Fixed
- Restored the HumanoidModelBaker API that other mods compile against.

## [20.15.0] - 2026-10-26
### Added
- Armor rebaker.

## [20.14.17] - 2026-04-29
### Removed
- Removed [ExCap](https://www.curseforge.com/minecraft/mc-mods/ex-cap). Delegating the change to be exclusive to 1.21.1

## [20.14.16.1] - 2026-04-16
### Added
- Revelation for ExCap making it complete with 1.21.1.
### Fixed
- Shields not rendering offhand alone.
- Weapon Passive Skill still using the legacy method.
- Mount Attacks still using the legacy method.

## [20.14.16] - 2026-04-13

### Added
- Added [ExCap](https://www.curseforge.com/minecraft/mc-mods/ex-cap) as built-in into Epic Fight
- Added Wildfire's Female Gender mod compatibility

## [20.14.15.1] - 2026-04-09

### Fixed
- [Hotfix] Fixed TPS correction is also triggered in first person too

## [20.14.15] - 2026-04-09
### Added
- Added a Tag system for item capability data pack [#2525](https://github.com/Antikythera-Studios/epicfight/pull/2525)

### Fixed
- Fixed the player head jittering in TPS mode while blocking & looking at a nearby block at the same time [#2524](https://github.com/Antikythera-Studios/epicfight/issues/2524)

## [20.14.14] - 2026-04-05

### Fixed
- Fixed the damage still being applied after cancelling `TAKE_DAMAGE_EVENT_ATTACK` event
- Fixed an issue where shields couldn't block attacks [#2519](https://github.com/Antikythera-Studios/epicfight/issues/2519)
- Fixed Ender Dragon can't be damaged by melee attacks even `allowVanillaMelee` gamerule is set to true [#2458](https://github.com/Antikythera-Studios/epicfight/issues/2458)

### Changed 
- Changed the Phantom Ascent not to play damage overlay when jumping and landing at the same height [#2509](https://github.com/Antikythera-Studios/epicfight/issues/2509)

## [20.14.13] - 2026-03-29
- Added MacOS support to access Patreon capes

## [20.14.12] - 2026-03-21

### Fixed
- Fixed the players can't interact with non attackable entities in TPS mode
- Fixed a crash when datapack item capability has no combo animation [#2496](https://github.com/Epic-Fight/epicfight/issues/2496)

### Changed
- Changed the default key of **Lock-on Free Shift** to mouse middle button

## [20.14.11] - 2026-03-09

### Fixed
- Fixed a crash caused by incompatible hit result type. [#2474](https://github.com/Epic-Fight/epicfight/issues/2474)
- Fixed downed players attacking or casting skills (player revive) [#2464](https://github.com/Epic-Fight/epicfight/issues/2464)
- Fixed the Stun Armor and Weight attributes from armors not applied for players [#2479](https://github.com/Epic-Fight/epicfight/issues/2479)
- Fixed Mixin injection failure when spawning Piglin [#2491](https://github.com/Epic-Fight/epicfight/issues/2491)

## [20.14.10] - 2026-02-16

### Added
- Added Linux support to access Patreon capes [#2462](https://github.com/Epic-Fight/epicfight/pull/2462)
- Added a (loc, rot, sca) based transformation import for joint local transforms [#2465](https://github.com/Epic-Fight/epicfight/pull/2465)

### Fixed
- Fixed a crash when casting Wrathful Lighting to Llama [#2459](https://github.com/Epic-Fight/epicfight/issues/2459)

## [20.14.9] - 2026-02-13

### Added
- Added a config option to disable ground slam effects

### Fixed
- Fixed a crash when a nearby player casts Demolition Leap and Meteor Slam in a dedicated server
- Fixed modded HUDs not rendering

## [20.14.8] - 2026-02-06

### Fixed

- Fixed the player still moves forward even when the 'stiffComboAttack' gamerule is set to false [#2444](https://github.com/Epic-Fight/epicfight/issues/2444)
- Fixed a crash when removing an empty row in weapon attribute screen [#2439](https://github.com/Epic-Fight/epicfight/issues/2439)
- Fixed a crash from wrong animation formatting [#2441](https://github.com/Epic-Fight/epicfight/issues/2441)

## [20.14.7] - 2026-01-31

### Fixed

- Fixed Phantom Ascent being disabled if a player lands without taking damage [#2421](https://github.com/Epic-Fight/epicfight/issues/2421)
- Fixed casting Meteor slam immediately crashes remote players and kicks them from a dedicated server [#2422](https://github.com/Epic-Fight/epicfight/issues/2422)
- Fixed a wither animation crash [#2428](https://github.com/Epic-Fight/epicfight/issues/2428)
- Fixed a crash by null sound object [#2432](https://github.com/Epic-Fight/epicfight/issues/2432)
- Fixed a crash when initializing item renderers [#2430](https://github.com/Epic-Fight/epicfight/issues/2430)
- Fixed the 'stiffComboAttack' game rule breaking player motions and trail effects [#2369](https://github.com/Epic-Fight/epicfight/issues/2369)
- Fixed a crash when loading non-existent animations in datapack editor [#2317](https://github.com/Epic-Fight/epicfight/issues/2317)
- Relieved the crosshair hit entity detection [#2431](https://github.com/Epic-Fight/epicfight/issues/2431)
- Fixed an infinite combo attacks looping for some attack movesets [#2429](https://github.com/Epic-Fight/epicfight/issues/2429)

## [20.14.6] - 2026-01-17

### Fixed
- Fixed Forbidden Strength triggered via basic attacks
- Fixed an issue where you can cast skills with holding TaCZ firearms #2413
- Fixed skills not casting with exact same amount of stamina required (reported by @Reascer)
- Fixed a crash: https://mclo.gs/nehnpG3
- Fixed a crash when hover items to show its tooltips #2406
- Fixed a crash when Fabric Networking API is installed through multi-platform mods #2399

### Added
- A game rule that blocked vanilla melee attacks is now rolled back with a new name, "allowVanillaMelee"
- A maximum damage limitation is applied to Eviscerate(dagger skill, default is 20) #2364

### Changed
- Now Epic Fight's action animations have higher priority than Player Animator's animations

### For Devs
- Now `BuildCameraTransform.Post` is applied to TPS mode too (https://github.com/Epic-Fight/epicfight/commit/e0f3daab8d61b5bc8a4c14e3051b34c3ff599080)

## [20.14.5] - 2026-01-11

### Fixed
- Fixed the player can't play the same attack animation, until it fully ends in the server side

### For Devs
- ComboCounterHandler
    - A more modularized and parameter sensitive way to handle combo counter of `BasicAttack`
    - CapabilityItem.shouldCancelCombo is now deprecated, as more parameter sensitive version introduced

## [20.14.4] - 2025-12-17

### Changed

- Internal changes for better code quality

### For Devs

- Deprecated `EpicFightMod.rl` and added `EpicFightMod.identifier` since
  [Mojang renamed `ResourceLocation` to
  `Identifier` in 1.21.11](https://neoforged.net/news/21.11release/#renaming-of-resourcelocation-to-identifier).

## [20.14.3] - 2025-12-11

### Fixed

- Fixed datapack animations not loading properly

### Changed

- Changed the asset license to All Rights Reserved, whereas the source code license keeps GNU GPLv3.
    - This means, we still allow forks of our project, but they're required to replace assets into custom and
      their original-made ones to redistribute.
    - You're still allowed to use assets via datapack editor or addons. Nevertheless, we can claim copyright
      of our assets if we find some abuse, or your behaviors that don't respect our efforts on it.

## [20.14.2] - 2025-12-10

### Fixed

- Fixed the target indicator invisible for non Epic Fight patched entities
- Fixed the lock-on target not being synced to the server when using mouse snap to change the target

### Changed

- Now Lock-on automatically searches a new target if there is no currently focusing entity
- Now TPS mode applies 8 directional movement to the player

## [20.14.1] - 2025-12-07

### Added

- Added a client config to allow skipping the third-person front perspective when
  toggling the camera perspective (i.e., F5).
  [#2205](https://github.com/Epic-Fight/epicfight/issues/2205)
- Improved arrow key navigation (`↑`, `↓`, `→`, `←`) in the skill editor screen, including proper scrolling support. [#2203](https://github.com/Epic-Fight/epicfight/issues/2203)
- **[Controlify]** Added native controller support for the skill editor screen and disabled virtual mouse behavior.
- An option that you can always activate the TPS perspective, which was only activated when aiming with ranged weapons.
- An option screen where you can set up the camera position in TPS perspective
- An auto-tracking functionality that aligns the player's look to the crosshair when aiming and striking entities.
- A new keybind that moves camera freely while locking on any entity to search another target
- A lock-on snapping feature that cycles lock-on entities in the screen by snapping mouse left or right
- An auto-targeting functionality that searches a next target when the current lock-on entity is dead
- An option to toggle lock-on snapping and auto target
- An option to set the maximum distance that the player can focus entities
- See the devlog [here](https://www.patreon.com/posts/tps-camera-and-141028682)
- Epic Fight's TPS perspective will be automatically disabled when a conflicting mod, such
  as [Shoulder Surfing Reloaded](https://modrinth.com/mod/shoulder-surfing-reloaded)
  or [Better Third Person](https://modrinth.com/mod/better-third-person), is detected to prevent issues.
- Explicit Shoulder Surfing compatibility with the new enhanced lock-on (credit [Exopandora](https://github.com/Exopandora)).

### Fixed

- Fixed a bug that allowed the player to replace the current skill slot even during cooldown.
- Fixed the mining crosshair not to show in vanilla mode
- Fixed the massive memory consume on loading the game caused by animation loads

### For Devs

- New API feature: Events
    - Replaces the mod-loader event system into Epic Fight API, as we planning to support multi-loader developer environment
    - The feautre is still WIP, supporting only events for EpicFightCameraAPI
    - We will eventually replace all Forge/Neoforge events owned by Epic Fight into Events
- Rename the experimental enum `EpicFightInputActions` to `EpicFightInputAction` to follow Java naming
  conventions. [#2194](https://github.com/Epic-Fight/epicfight/issues/2194)
- Removed AirAttack and its related fields (SkillCategory, SkillSlot) to merge air slash and combo attacks as one skill
- Updated the experimental Epic Fight's input API to support using custom input actions that are not a
  `EpicFightInputAction`.
  [#2194](https://github.com/Epic-Fight/epicfight/issues/2194)
- Deprecated `ClientEngine#isBattleMode` and added `ClientEngine#isEpicFightMode` for a smoother migration when porting
  from MC 1.20.1 to 1.21.1
- Added API JAR file, which includes classes under `yesman/epicfight/api/**` only, to allow consumers to compile against
  Epic Fight public API only.
    - **Note:** Keep in mind that Epic Fight public APIs are still being stabilized, and breaking changes may occur.

## [20.13.6] - 2025-11-12

### Fixed

- Fixed a regression where the weapon’s innate skill tooltip did not trigger.
  [#2198](https://github.com/Epic-Fight/epicfight/pull/2198)

## [20.13.5] - 2025-11-11

### Fixed

- Fixed a regression where the Phantom Ascent skill was triggered when
  pressing the jump key while any screen was open (e.g., inventory, chat).
  [#2170](https://github.com/Epic-Fight/epicfight/issues/2170)
- Fixed a crash when right click some blocks from Supplementaries
  [#2187](https://github.com/Epic-Fight/epicfight/issues/2187)
- Fixed patron capes always being default
- Fixed an unintended mechanism where you weren't able to attack in Epic Fight
  mode while Preference Work is set to Switch Mode, so it works in the same way
  as Item Auto Switching option, an old config where automatically sets player
  mode depending on the item that player holds

### Changed

- Refactored the code to eliminate unnecessary native GLFW calls,
  optimizing whether key down checks are performed per tick, by adapting
  Minecraft vanilla `KeyMapping`, which may also potentially fix other compatibility issues with other mods.

### Added

- Built-in Controlify integration for controller support.
  No need to install
  [Epic Fight: Controlify](https://www.curseforge.com/minecraft/mc-mods/epic-fight-controlify) anymore.
  Install only
  [Controlify: Forgified](https://www.curseforge.com/minecraft/mc-mods/controlify-forgified-unofficial) on 1.20.1

### For Devs

- Adjusted `MixinWitherBoss` to follow best practices and prevent potential conflicts with other mods in production
  environments.

## [20.13.4] - 2025-11-04

### Changed
- Updated the default config to disable the mine block highlight guide.

### Fixed
- Fixed a crash when joining a world with BadOptimizations installed. [BadOptimizations#108](https://github.com/imthosea/BadOptimizations/issues/108), [#2160](https://github.com/Epic-Fight/epicfight/issues/2160).
- Fixed a crash when joining a world with [Ecliptic Seasons](https://www.curseforge.com/minecraft/mc-mods/ecliptic-seasons) installed.

## [20.13.3] - 2025-11-01

### Bugfix
- Fixed Dedicated Server Crash
- Fixed Epic Fight potentially breaking other controller mods
- Fixed the player can't take blocking when holding weapons from Simplyswords
- Fixed the player's blocking and digging animations not removing under certain conditions (usually when it's combined with dodge skills)
- Blocked the player editing signs when 'resolve_key_conflicts' is set to 'interaction'
- Optimized texture files so that save 23% of size from the original

### For Devs
- Refactored the input system to be less dependent on vanilla Minecraft, allowing other controller mods to provide Epic Fight integration.

## [20.13.2] - 2025-10-24

### Bugfix
- Fixed the 'resolve_key_conflicts' option not to be applied when the player is vanilla mode
- Fixed the 'resolve_key_conflicts' messing up the door state
- Fixed the Ender dragon can't hurt the player

### Configuration
- Added a new config option that you can disable Minecraft model while in vanilla mode (Same as old 'filter animation' option)
- Added a new config option that determines how 'item_preference' works
> - Adaptive: same as current work
> - Switch mode: like the old Epic Fight's 'auto_switching' items, it switches the player mode when the player changes a main hand item, forcing the next behavior depending on the player mode

### Changes
- Made the stun shield persistent

## [20.13.1] - 2025-10-20

### Bugfix
- Fixed the players unable to turn camera in first-person on ladders when y rotation is 180 (or -180)
- Fixed the Technician not rewarding stamina

### Configuration
- Expanded the mining block guide option to configure both crosshair and block highlight overlay
- The config option 'resolve_key_conflicts' has been changed to `key_conflict_resolve_scope` which can cancel the vanilla actions when guard key conflicts with item use key

### Skill and Skill UI
- Added a replace cooldown for each skill slot (#2021)
- Added scrolling to the skill editor and slot selector to further enhance addon extensibility

### Shoulder surfing compatibility
- Players now follow camera when they're taking specific Epic Fight actions (attacks, blocking)

### Etc
- Now players can suppress movements of combo attacks by pressing the sneak key
- Enhanced the block highlight so that it only stains an opaque part