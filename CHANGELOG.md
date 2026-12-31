# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]
### Added
- Fabric 1.21.1 support (Fabric Loader 0.19.3, Fabric API)
- Native Fabric registration, networking, lifecycle, reload listener, config, and capability wiring
- Trinkets integration as the Fabric equivalent of Curios
- Compatibility modules for AzureLib, Female Gender, GeckoLib, JEI, and playerAnimator on Fabric

### Changed
- Replaced NeoForge side-marker stubs (Dist, OnlyIn, FMLEnvironment) with native Fabric environment APIs
- Replaced NeoForge config stubs with NightConfig-backed config implementation
- Moved internal NeoForge-shaped compatibility types into Epic Fight's own namespace to avoid classpath collisions
- Required initialization now fails fast instead of silently catching errors
- `neoforge_compat` is now a fully optional integration: dropped from `depends`, removed from the build classpath, and all event bridging goes through `NeoForgeCompatBridge` via reflection when the mod is present

### Fixed
- Armor trims drawn as scattered pixels on players in battle mode
- Weapons of other players shrinking to nothing for a moment when they come back into view
- Config class collision with ForgeConfigAPIPort causing `NoSuchMethodError` on startup
- Mouse binding and block breaking not working in Epic Fight combat mode
- Inverted block outline cancellation logic
- Held-item flat shading caused by misread baked lightmap normals
- Baked-light UV offset in patched item rendering
- `/epicfight skill add` crashing system-chat encoding by passing raw `ResourceLocation` into translatable components
- Combo arithmetic crash on movesets containing only two entries
- Skill Book right-click opening a blurred screen without the parchment content; the small-window GUI scaling now rescales the existing projection instead of rebuilding it, preserving vanilla's depth range so the book no longer lands on the far clip edge, and the window scale, projection, and vertex sorting are restored exactly after render
- Skill Book category colors, symbols, and held/inventory/creative-tab rendering; category models now resolve to quads via the Fabric model-loading path
- GLFW error from polling unbound keys (`GLFW_KEY_UNKNOWN`) in combat mode input checks
- Client boot failure caused by stale diagnostic mixins
- `NoClassDefFoundError: net/neoforged/bus/api/Event` on plain Fabric instances without `neoforge_compat`
- Specialized deferred registers returning unbound alias holders instead of their registered entries
- Moveset custom data binding to the weapon-data registry instead of the moveset-data registry
- Client deferred content initialization when connecting directly to a remote server
- Resource reload listener failures being swallowed before the preparation barrier
- Mojang-mapped `InteractionHand` type names failing to resolve from animation JSON in production Fabric
- Third-party looping player animations overriding Epic Fight battle-mode stances
- Addon skill data keys missing for skills bound after the registry bake pass (e.g. EpicFight Nightfall), which made `SkillDataManager.getDataValue` return null and crash "Ticking player" listeners; the class→key map is now derived on first access from the per-add data and invalidated when late keys arrive

### For Devs
- `AnimationManager.AnimationRegistryEvent` is a plain class on Fabric; when `neoforge_compat` is present it is posted on `NeoForgeCompat.MOD_BUS` via `postAny`, so listeners must match the concrete event type rather than `Event` supertypes
- Addons that rely on NeoForge-style events must declare `neoforge_compat` themselves — Epic Fight no longer ships or requires it
- Client deferred registration runs once before initial resource-listener preparation; specialized registration helpers return the same holders that are queued for binding

### Known Limitations
- Controlify and KubeJS are not currently supported on Fabric
- Epic Fight: Skill Tree and ParCool have no Fabric versions
- Several mod integrations (Iris, Sodium, 3D Skin Layers, etc.) have code present but are pending dedicated verification

## [21.18.0] - 2026-12-24
### Additions
- Armor rebaker: armor, trinkets and other worn layers from any mod now bend and move with your body in battle mode.
- Capes, scarves and other loose pieces of modded armor now keep moving in battle mode.
- Imported animations can now be trimmed, and the layers of any living animation can be changed in the datapack editor (#2243).
- The datapack editor can now remove imported animations, and warns when the pack still uses them (#2324).
- The datapack editor can now change how fast attack animations play (#1787).
- Weapon innate skills can now be made in the datapack editor, with your own icon (#2243).
- Added an option to dodge backward when no direction is held (#2582).
- Weapon skill icons now show their own colors when charged, with an option to change the color (#2595).
- Parrying now interrupts melee attackers and pushes them away (#2043).
- Added drops for the skill books that couldn't be obtained (#1536).
- Each mob now has its own blood color, which datapacks and the datapack editor can change (#1474).
- Skills can now require other skills to be equipped with `canEquip` (#1886).
- Locking on to a mount now targets its rider first. You can turn this off in the camera options (#2549).
- You can now choose which items keep the TPS camera centered in the camera options (#1562).
- New armor enchantments: Lightweight (less weight) and Unshakable (more stun armor) (#2570).
- New weapon enchantments: Impactful (more impact) and Armor Piercing (more armor negation).
- Weapons now reach further with more entity reach, like from other mods. Datapack weapons can set `reach` (#2186).
### Changes
- The datapack editor has a new look and shows where you can drop files.
- Error messages in the datapack editor now say what is wrong, where it is and how to fix it.
- The red outline on the targeted entity is now off by default. It can be turned on in the settings.
- Attacks aimed at a rider now hit the rider before the mount.
- The Uchigatana sheath now follows the custom model data of the sword (#1601).
### Fixes
- Fixed addons not being able to change the damage of an attack.
- Fixed a crash in the tooltip of addon weapons that have no style.
- Fixed discarding changes in the settings emptying the item categories, and unsaved changes being shown when there were none.
- Fixed drop-downs in the settings not keeping a choice made with the keyboard or a controller.
- Fixed number boxes in the settings not moving along when scrolling.
- Fixed a crash with newer versions of 3D Skin Layers.
- Fixed list titles in the datapack editor showing a raw text.
- Fixed armor that changes its look, like new modules, dyes or decorations, needing a restart or F3+T to show it.
- Fixed armor trims and enchantment glint missing or showing on the wrong parts of modded armor.
- Fixed armor in after-images using the wrong texture for leggings.
- Fixed armor decorations, like in Epic Knights, turning into boxes when first worn on GeckoLib or AzureLib armor.
- Fixed armor materials and detailed (PBR) textures with shader packs (#2617, #2581).
- Fixed glowing and enchanted skin pixels from Entity Texture Features being invisible on animated bodies (#1940).
- Fixed modded swords, axes and other tools getting no Epic Fight moveset.
- Fixed weapons that share a preset changing each other's impact and armor negation.
- Fixed jump attacks costing stamina in creative mode, a raw text in the datapack editor, and the battle crosshair showing for spectators.
- Fixed the wooden sword losing its Epic Fight moveset because of a wrong hit sound and particle.
- Fixed jump attacks costing no stamina, and removed the leftover Air Slash skill settings.
- Fixed dedicated servers not starting.
- Fixed guards showing on the wrong player, or not at all on other players, in multiplayer (#2572).
- Fixed GeckoLib and AzureLib armor that leaves out some faces not showing its own model in battle mode (#2626).
- Fixed layers that mods add later, like Sophisticated Backpacks, disappearing in battle mode (#2628).
- Fixed edited emotes being lost after leaving the world, and no warning for unsaved changes.
- Fixed a crash with datapack emotes that have no animation, and emotes cancelling attacks.
- Fixed weapons that keep their target at a distance with `reach` missing it (#2186).
- Fixed using items stopping when the other hand changes, and arm poses from other mods not showing (#1541).
- Fixed the Vengeance sound playing twice (#2566).
- Fixed holding the use key spamming item use with guard skills that start item use (#2550).
- Fixed the client freezing on zero-length looping animations (#2625).
- Fixed log spam when Epic Fight keys are unbound (#2558).
- Fixed OpenGL error log spam from compute shader rendering (#2556).
- Fixed a crash when the client player has no movement input, like during replay playback (#2599).
- Fixed Liechtenauer not cancelling when the skill key is pressed again (#2208).
- Fixed the Berserker tooltip showing the attack damage and attack speed bonuses swapped (#2229).
- Fixed mob health bars showing icons for hidden effects (#2607).
- Fixed old client players being kept in memory after respawning, changing dimensions and logging out (#2596).
- Fixed a crash when guarding while looking at Create double sliding doors (#2471).
- Fixed the crossbow reload animation ignoring Quick Charge (#2606).
- Fixed rotated and mirrored skin textures on the leg tops, soles, sleeves and hat (#2221).
- Fixed guards not working with a two-handed weapon and a shield in the offhand (#2552).
- Fixed a crash with weapons whose style provider returns no style (#2293).
- Fixed a crash when an enderman gets enraged after joining the world with its AI disabled (#2574).
- Fixed the datapack editor losing mob combat behaviors and weapon trails after saving (#2344, #2091).
- Fixed the fracture block entity type being valid for blocks of other mods (#2575).
- Fixed weapon attribute modifiers staying or stacking on mobs and players (#2477).
- Fixed the guard getting stuck after attacking while holding it (#2074).
- Fixed interacting with the wrong block in the TPS camera with mods that hook block picking (#2362).
- Fixed worlds not loading with mods like Tiny Multiblock Lib (#2613, #2614).
- Fixed the game not starting with addons that add their own passive skill slots, like More Skill Slots.
- Fixed Meteor Slam sending players far away on Create Aeronautics platforms (#2604).
- Fixed vindicators and other mobs with axes using the wrong attack animations (#2621).
- Fixed axes, pickaxes, shovels, bows and crossbows counting as fists.
- Fixed tools and tiered modded weapons getting default impact and armor negation.
- Fixed Cloth Config sliders going past their limit and not saving (#2598).
- Fixed a log spam with enchanted items and mods that merge render layers (#2615).
- Fixed log spam and lag after dying with some weapons and `keepSkills` on (#2608).
- Fixed the crossbow shot animation not playing for players (#2606).
- Fixed the neck bending too far when flying up or down with an elytra (#2633).
- Fixed a crash when highlighting blocks whose model depends on their surroundings (#2090).
- Fixed the ender dragon's eyes not glowing (#2545).
- Fixed guards and shields failing against dash attacks (#2057).
- Fixed guards not blocking attacks while looking straight up or down (#2057).
- Fixed first person attacks being invisible while gliding (#1994).
- Fixed not being able to dig with weapons in vanilla mode (#2062).
- Fixed weapon trails and afterimages ignoring the size of the entity (#1594, #2473).
- Fixed a crash when another mod replaces the player renderer (#1851).
- Fixed blocks turning gray when looking at them with shaders (#2126).
- Fixed legs breaking when stiff combo attacks are off (#2624).
- Fixed attacks not working on saddled mounts like pigs and striders (#2561).
- Fixed entities with the custom renderer being see-through or black with shaders (#1921).
- Fixed skill book drops being rebuilt for every loot table on reload (#2609).
- Fixed exported animations being twice the size in the datapack editor (#2321).
- Fixed datapack mob patches losing their attacks after /reload in singleplayer.
- Fixed datapack weapons with capital letters or broken weapon types stopping the server.
- Fixed a missing sound in a datapack weapon type turning the weapon into fists.
- Fixed tachis and spears in the offhand being held differently than in the main hand.
- Fixed bows and crossbows drawn from the offhand being invisible in first person.
- Fixed weapon stats not updating when a shield is put in the offhand.
- Fixed attacks losing the height they gain while blending in (#2322).
- Fixed the player turning when right clicking while looking down in the TPS camera (#2325).
- Fixed commands and skill books ignoring the `maxPassiveSkills` game rule.
- Fixed skills looking unequipped while they were still on cooldown.
- Fixed the names of the new passive slots and the game rule showing as raw text.

## [21.17.3] - 2026-5-14
### Additions
- Added Item Specific Overrides to Builder to allow any explicit tier configurations.
- Added Simply Tooltips Compatibility with a plethora of Epic Fight's own features.
### Changes
- Used `@WrapOperation` instead of `@Redirect` to improve compatibility with other mods' mixins.
### Deprecations
- Deprecated `setWeaponData()` as `modifyBuilder()` made the formet method redundant.
### Fixes
- More inheritance issues regarding `WeaponCapability`
- Custom Data in Item Presets not working due to logic error.
- Skills not using `isWeaponCategory()`

## [21.17.2] - 2026-05-12
### Additions
- Added builder modifiers to `WeaponModifier` just a small addition that gives more power to addon developers.
### Hotfixes
- Fixed Issue regarding dual wielding not working. Caused by a weapon category match being that just passing the entire weapon cap instead of just the category.
- Fixed weapon category and collider inheritance by setting them to null and only adding the first categories if it stayed null from inheritance.

## [21.17.1] - 2026-04-29
### Changes
**ExCap**

---
 - Introduced the Hybrid Registry System
   - The hybrid Registry system uses the DeferredRegister to register new data statically, while also allowing Datapacks to override it down the line.
     - DeferredRegister registers it upon static compile-time while datapacks then override it upon a world load or running /reload
 - Added Modifiers – A replacement of ExCap's system for Dynamic Overrides
 - Existing ExCap registration for Core Epic Fight content has been turned from event driven into Registry Driven via DeferredRegister.
 - Added the option to register a Weapon Capability monolithically via just the Builder. Modularity is no longer forced.
 - Implemented Inheiritance for `WeaponCapability.Builder` allowing even faster prototyping and building of new weapons.
 - Implemented `CustomData` a new way for addons to extend on weapon data using datapacks and code. All is done in DeferredRegister. Either as weapon data or as moveset data. Java can be used to extend both Weapon and Moveset data. Datapacks and JSON can only be used to extend Weapon data.
 - **Experimental Change:** Introduced `WeaponCategory` inheiritance which uses multiple inheiritance for its weapon categories.
 - Mass deprecation of as many old `WeaponCapabilityPresets` weapons and Old ExCap methods that were deemed extremely difficult to work with and extremely tedious to use.

---

- Added Hand switching item animation
- Added max passive skills gamerule. `/gamerule maxPassiveSkills <value>`
- Added animation mirroring for combo weapons and living animations.
- Made it so roll/dodge skills cannot be performed midair.
- Made it so you cannot spam dash attacks.
- Tweaks to the Skill equipping window GUI. No longer closes when equipping a skill and some other tweaks here and there.

### Fixes
- Fixed biped entities mounted atop horses & other entities rendering all weird. The skeletons on top of spiders (spider jockeys) should be more visually pleasing. Same goes for the Chicken jockey.
- Fixed the tools being misplaced on skeletons when they sit/mount on other entities
- Fixed chicken jockey behavior, now it attacks the player and targets it properly.


## [21.16.4] - 2026-04-21

### Fixed
- Fixed Emote data pack crashes with custom animations in dedicated server [#2534](https://github.com/Antikythera-Studios/epicfight/issues/2534)
- Fixed a crash when opening datapack editor [#2546](https://github.com/Antikythera-Studios/epicfight/issues/2546)

## [21.16.3] - 2026-04-13

### Added
- Added a Tag system for item capability data pack [#2526](https://github.com/Antikythera-Studios/epicfight/pull/2526)
- Added Wildfire's Female Gender mod compatibility

### Fixed
- Fixed the player head jittering in TPS mode while blocking & looking at a nearby block at the same time [#2524](https://github.com/Antikythera-Studios/epicfight/issues/2524)
- Fixed Skill Books not dropped by mobs [#2528](https://github.com/Antikythera-Studios/epicfight/issues/2528)

## [21.16.2] - 2026-04-05

### Fixed
- Fixed the `EventHook` overwriting event listeners with the same priority [#2511](https://github.com/Antikythera-Studios/epicfight/pull/2511)
- Fixed the damage still being applied after cancelling `TAKE_DAMAGE_INCOME` event
- Fixed the EF featured attributes (stamina, impact, armor negation, ...) base values being reset on rejoining a world [#2507](https://github.com/Antikythera-Studios/epicfight/issues/2507)
- Fixed an issue where shields couldn't block attacks [#2519](https://github.com/Antikythera-Studios/epicfight/issues/2519)
- Fixed Ender Dragon can't be damaged by melee attacks even `allowVanillaMelee` gamerule is set to true [#2458](https://github.com/Antikythera-Studios/epicfight/issues/2458)

### Changed
- Changed the Phantom Ascent not to play damage overlay when jumping and landing at the same height [#2509](https://github.com/Antikythera-Studios/epicfight/issues/2509)

## [21.16.1] - 2026-03-29

### Added
- ExCap (an Epic Fight addon for dynamic attack moveset) is now built-in
- Added MacOS support to access Patreon capes

## [21.15.8] - 2026-03-21

### Fixed
- Fixed the players can't interact with non attackable entities in TPS mode [#2504](https://github.com/Epic-Fight/epicfight/issues/2504)
- Fixed a crash when datapack item capability has no combo animation [#2496](https://github.com/Epic-Fight/epicfight/issues/2496)
- Fixed the Netherite weapons not enchantable [#2501](https://github.com/Epic-Fight/epicfight/issues/2501)

### Changed
- Changed the default key of **Lock-on Free Shift** to mouse middle button

## [21.15.7] - 2026-03-09

### Fixed
- Fixed a crash caused by incompatible hit result type. [#2474](https://github.com/Epic-Fight/epicfight/issues/2474)
- Fixed downed players attacking or casting skills (player revive) [#2464](https://github.com/Epic-Fight/epicfight/issues/2464)
- Fixed the Stun Armor and Weight attributes from armors not applied for players [#2479](https://github.com/Epic-Fight/epicfight/issues/2479)
- Fixed the damage modifiers not working [#2488](https://github.com/Epic-Fight/epicfight/issues/2488)

## [21.15.6] - 2026-02-16

### Added
- Added Linux support to access Patreon capes [#2462](https://github.com/Epic-Fight/epicfight/pull/2462)
- Added a (loc, rot, sca) based transformation import for joint local transforms [#2465](https://github.com/Epic-Fight/epicfight/pull/2465)

### Fixed
- Fixed a crash when casting Wrathful Lighting to Llama [#2459](https://github.com/Epic-Fight/epicfight/issues/2459)

## [21.15.5] - 2026-02-13

### Added
- Added a config option to disable ground slam effects

### Fixed
- Fixed a crash when a nearby player casts Demolition Leap and Meteor Slam in a dedicated server
- Fixed modded HUDs not rendering

## [21.15.4] - 2026-02-06

### Fixed

- Fixed a crash when changing hand items from entities by commands [#2437](https://github.com/Epic-Fight/epicfight/issues/2437)
- Fixed a crash when removing an empty row in weapon attribute screen [#2439](https://github.com/Epic-Fight/epicfight/issues/2439)
- Fixed the overlapped tab buttons are created in the datapack editor when resizing the screen [#2443](https://github.com/Epic-Fight/epicfight/issues/2443)
- Fixed the player still moves forward even when the 'stiffComboAttack' gamerule is set to false [#2444](https://github.com/Epic-Fight/epicfight/issues/2444)
- Fixed an error due to Ender Dragon spawning [#2445](https://github.com/Epic-Fight/epicfight/issues/2445)
- Fixed a crash when killing Ender Dragon [#2446](https://github.com/Epic-Fight/epicfight/issues/2446)
- Fixed an issue where you can't type namespace separator ":" for weapon type entries in datapack editor
- Fixed a crash from wrong animation formatting [#2441](https://github.com/Epic-Fight/epicfight/issues/2441)

### Added

- Made the Datapack Editor detect the classname change from 1.20.1 packs
  - BasicAttackAnimation(1.20.1) -> ComboAttackAnimation(1.21.1)

## [21.15.3] - 2026-01-31

### Fixed

- Fixed Phantom Ascent being disabled if a player lands without taking damage [#2421](https://github.com/Epic-Fight/epicfight/issues/2421)
- Fixed casting Meteor slam immediately crashes remote players and kicks them from a dedicated server [#2422](https://github.com/Epic-Fight/epicfight/issues/2422)
- Fixed a wither animation crash [#2428](https://github.com/Epic-Fight/epicfight/issues/2428)
- Fixed a crash by null sound object [#2432](https://github.com/Epic-Fight/epicfight/issues/2432)
- Fixed a crash when initializing item renderers. [#2430](https://github.com/Epic-Fight/epicfight/issues/2430)
- Fixed the 'stiffComboAttack' game rule breaking player motions and trail effects [#2369](https://github.com/Epic-Fight/epicfight/issues/2369)
- Fixed a crash when loading non-existent animations in datapack editor [#2317](https://github.com/Epic-Fight/epicfight/issues/2317)
- Relieved the crosshair hit entity detection [#2431](https://github.com/Epic-Fight/epicfight/issues/2431)
- Fixed an infinite combo attacks looping for some attack movesets [#2429](https://github.com/Epic-Fight/epicfight/issues/2429)
- Fixed a crash when trying to render a preview model's trail particle in Datapack Editor [#2452](https://github.com/Epic-Fight/epicfight/issues/2452)

## [21.15.2] - 2026-01-21

### Fixed

- Fixed players can't switch from vanilla to Epic Fight mode
- Fixed a crash when Geckolib installed

## [21.15.1] - 2026-01-20

### Added

- Emote System added
    - Holding emote wheel key (default 'Y') will open Emote screen, where you can select a emote to play
    - Emote system is data-driven. Meaning that users can add custom emotes
    - Similar to other datapack systems, it requires each client to load emote animation provided as resource pack
- Persistent Mapped Buffer (by @dfdyz)
    - Boosts frame rate by removing the uploading process of buffers to shader
    - Requires OpenGL version over 4.6
- Added "swing_sound", "hit_sound", and "hit_particle" that is configurable in ItemCapability
    - This is not supported by data pack editor, as we're going to refactor the data pack screen

### Changed

- Configuration screen reboot
    - The design of configuration screen is clean and modernized
    - Splitted configurations with more specific categories, Ui, Graphics, Model, Controls, and Camera
    - Some configurations' names have been changed to more standard and in common use terminologies
    - Added a side bar to switch Settings, Data Pack Editor, Cosemtics screen

### Fixed
- Fixed the player can't play the same attack animation, until it fully ends in the server side

### For Devs

- Renamed the JAR file to be consistent with the Modrinth project slug URL, to support automatic sources download.
- Added `EntityPatchRegistryEvent#registerEntityPatch` and `EntityPatchRegistryEvent#registerEntityPatchUnsafe`, which
  are more type-safe and recommended over `EntityPatchRegistryEvent#getTypeEntry`. 
- Deprecated `EpicFight.format` since we added `LangKeys` for words translation
- ComboCounterHandler
    - A more modularized and parameter sensitive way to handle combo counter of `ComboAttacks`
    - CapabilityItem.shouldCancelCombo is now deprecated, as more parameter sensitive version introduced

## [21.14.4] - 2025-12-17

### Fixed

- Fixed broken Epic Fight entity patches due to `Vindicator` being cast to `Spider`.

### For Devs

- Deprecated `EpicFightMod.rl` and added `EpicFightMod.identifier` since
  [Mojang renamed `ResourceLocation` to
  `Identifier` in 1.21.11](https://neoforged.net/news/21.11release/#renaming-of-resourcelocation-to-identifier).
- Removed `MixinControlEngine` to avoid future breaking changes

## [21.14.3] - 2025-12-11

### Fixed

- Fixed datapack animations not loading properly

### Changed

- Changed the asset license to All Rights Reserved, whereas the source code license keeps GNU GPLv3.
    - This means, we still allow forks of our project, but they're required to replace assets into custom and
      their original-made ones to redistribute.
    - You're still allowed to use assets via datapack editor or addons. Nevertheless, we can claim copyright
      of our assets if we find some abuse, or your behaviors that don't respect our efforts on it.

## [21.14.2] - 2025-12-10

### Fixed

- Fixed the target indicator invisible for non Epic Fight patched entities
- Fixed the lock-on target not being synced to the server when using mouse snap to change the target
- Fixed the player being dark in inventory screen
- Fixed the camera jittering in TPS mode

### Changed

- Now Lock-on automatically searches a new target if there is no currently focusing entity
- Now TPS mode applies 8 directional movement to the player

## [21.14.1] - 2025-12-07

### Added

- Added a client config to allow skipping the third-person front perspective when
  toggling the camera perspective (i.e., F5).
  [#2205](https://github.com/Epic-Fight/epicfight/issues/2205)
- Improved arrow key navigation (`↑`, `↓`, `→`, `←`) in the skill editor screen, including proper scrolling support. [#2203](https://github.com/Epic-Fight/epicfight/issues/2203)
- **[Controlify]** Added native controller support for the skill editor screen and disabled virtual mouse behavior.
- An option that you can always activate the TPS perspective, which was only activated when aiming with ranged weapons.
- An option screen where you can set up the camera position in TPS perspective
- An auto-tracking functionality that aligns the player's look to the crosshair when aiming and striking entities.
- A new keybind that moves the camera freely while locking on any entity to search another target
- A lock-on snapping feature that cycles lock-on entities in the screen by snapping mouse left or right
- An auto-targeting functionality that searches a next target when the current lock-on entity is dead
- An option to toggle lock-on snapping and auto target
- An option to set the maximum distance that the player can focus on entities
- See the devlog [here](https://www.patreon.com/posts/tps-camera-and-141028682)
- Epic Fight's TPS perspective will be automatically disabled when a conflicting mod, such
  as [Shoulder Surfing Reloaded](https://modrinth.com/mod/shoulder-surfing-reloaded)
  or [Better Third Person](https://modrinth.com/mod/better-third-person), is detected to prevent issues.
- Explicit Shoulder Surfing compatibility with the new
  enhanced lock-on (credit [Exopandora](https://github.com/Exopandora)).
  [#2258](https://github.com/Epic-Fight/epicfight/issues/2258)

### Fixed

- Fixed a bug that allowed the player to replace the current skill slot even during cooldown.
- **Fixed:** The **Shoulder Surfing compatibility module** was not being registered,
  causing issues with its intended functionality.
- Fixed the mining crosshair not to show in vanilla mode
- Fixed the massive memory consume on loading the game caused by animation loads
- Disabled the `AzureLib` and `AzureLibArmor` compatibility modules for version `3.X.X` and newer as a workaround to
  address breaking changes and prevent crashes.
- Fixed the player kicked from a dedicated server when other players are equipping Adaptive Skin skill

### For Devs

- Rename the experimental enum `EpicFightInputActions` to `EpicFightInputAction` to follow Java naming
  conventions. [#2194](https://github.com/Epic-Fight/epicfight/issues/2194)
- Removed AirSlash and its related fields (SkillCategory, SkillSlot) to merge air slash and combo attacks as one skill
- Updated the experimental Epic Fight's input API to support using custom input actions that are not a
  `EpicFightInputAction`.
- Extracted vanilla input actions from `EpicFightInputAction` into `MinecraftInputAction`.
  [#2194](https://github.com/Epic-Fight/epicfight/issues/2194)
  [#2194](https://github.com/Epic-Fight/epicfight/issues/2194)
- New API feature: Hooks
    - Replace the mod-loader event system into Epic Fight API, as we're planning to support multi-loader developer environment
    - The feature is still WIP, supporting only events for EpicFightCameraAPI
    - We will eventually replace all Forge/NeoForge events owned by Epic Fight into Hooks
- Added API JAR file, which includes classes under `yesman/epicfight/api/**` only, to allow consumers to compile against
  Epic Fight public API only.
    - **Note:** Keep in mind that Epic Fight public APIs are still being stabilized, and breaking changes may occur. 

## [21.13.5] - 2025-11-12

### Fixed

- Fixed a regression where the Phantom Ascent skill was triggered when
  pressing the jump key while any screen was open (e.g., inventory, chat).
  [#2170](https://github.com/Epic-Fight/epicfight/issues/2170)
- Fixed a regression where the weapon's innate skill tooltip did not trigger.
  [#2198](https://github.com/Epic-Fight/epicfight/pull/2197)
- Fixed a crash when right click some blocks from Supplementaries
  [#2187](https://github.com/Epic-Fight/epicfight/issues/2187)
- Fixed a cosmetic configuration button always inactivated
- Fixed an unintended mechanism where you weren't able to attack in Epic Fight
  mode while Preference Work is set to Switch Mode, so it works in the same way
  as Item Auto Switching option, an old config where automatically sets player
  mode depending on the item that player holds

### Changed

- Refactored the code to eliminate unnecessary native GLFW calls,
  optimizing whether key down checks are performed per tick, by adapting
  Minecraft vanilla `KeyMapping`, which may also potentially fix other compatibility issues with other mods.
- Avoid registering mixins for non-existing third-party mods to avoid spamming the console log and prevent unnecessary operations.

### For Devs
- Adopted KeyConflictContext for each keybind as documented by [Neoforge](https://docs.neoforged.net/docs/misc/keymappings/#ikeyconflictcontext) to avoid potential problem from inconsistency
- Made GUARD and DODGE CombatKeyMapping, to activate only in Epic Fight mode
- Adjusted `MixinWitherBoss` to follow best practices and prevent potential conflicts with other mods in production environments.

## [21.13.4] - 2025-11-04

### Changed
- Updated the default config to disable the mine block highlight guide.

### Fixed
- Fixed a crash when joining a world with BadOptimizations installed. [BadOptimizations#108](https://github.com/imthosea/BadOptimizations/issues/108), [#2160](https://github.com/Epic-Fight/epicfight/issues/2160).
- Fixed a crash when joining a world with [Ecliptic Seasons](https://www.curseforge.com/minecraft/mc-mods/ecliptic-seasons) installed.

## [21.13.3] - 2025-11-01

### Added
- Added data-driven button guides for improved flexibility and customization.

### Changed
- All changes from Epic Fight 20.13.3
- Refined the dodge guide and introduced a new guide for weapon innate skill tooltips.

### Fixed
- Fixed the camera not switching when aiming ranged weapons
- Fixed an issue where sneaking movement speed was incorrect when using a controller.
- Resolved a crash that occurred when loading on dedicated servers.

## [21.13.1] - 2025-10-21

### Fixed
- Ported from Epic Fight 20.13.1
- Fixed the crash when equipping Geckolib armors
- Fixed the armor's texture to follow the render property first
- Restored Skin layer 3d compatibility
- Fixed the first-person player model transform broken when using a shaderpack
