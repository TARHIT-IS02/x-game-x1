# Sightline — Native Android 3D Puzzle Game (Kotlin + OpenGL ES 3.0)

An offline-first, first-person 3D forced-perspective and instant-photo puzzle game inspired by the reference video, written in **Kotlin** using **OpenGL ES 3.0** (`GLSurfaceView`), **Gradle (Kotlin DSL)**, `minSdk 24`, and `targetSdk 34`.

## Why OpenGL ES 3.0 (Instead of LibGDX)?
- Zero third-party game engine downloads (builds cleanly completely offline after Gradle/AndroidX sync).
- Direct GLSL ES 3.00 shaders (`pbr_lit`, `sky_dome`) for custom pastel sunset sky, warm/cool hemisphere fill lighting, roughness specular highlights, and horizon fog.
- Tiny APK footprint, direct `Display.supportedModes` 90/120 Hz refresh-rate negotiation, and full control over chunk streaming, LOD, frustum culling, and object pooling.

## Reference Analysis & Assumptions
The attached video shows a dreamy **Viewfinder-style first-person forced-perspective & instant-photo puzzle game** (not a driving/shooter open-world game):
1. **00:00–00:10**: Slatted cedar wood wall framing sliced fragments of a slate-teal shrine with falling rain. Lining up the perspective materializes the 3D shrine.
2. **00:12–00:24**: Bamboo slats looking across a void toward a fragmented cherry-blossom bridge.
3. **00:27–00:39**: Fragmented salmon-pink teleporter booth aligned from an elevated terrace staircase.
4. **00:40–01:24**: Monochrome mountain photo picked up from a desk to carve away a dividing wall and wrought-iron filigree gate, revealing staggered easel perspective puzzles.
5. **01:25–02:24**: Red-orange vintage tripod camera with digital shot counter, perched striped tabby cat, monochrome chasm bridge photo, and **battery duplication** to power a glowing cyan circuit pad requiring 2 batteries.
6. **01:02–01:05**: Glitchy VHS rewind mechanic.

Assumptions:
- Because the video shows a first-person puzzle adventure, the player controller uses virtual thumbstick + right-half touch-drag look + `USE`, `STAMP`, `JUMP`, `RUN`, and `REWIND` controls.
- Exact commercial game art/voiceovers cannot be duplicated 1:1, so all geometry, textures, photo cards, and AudioTrack PCM sound effects are procedurally generated (zero external copyrighted assets).

## Features Included
- **3 Playable Stages**: `01 COURTYARD`, `02 REVEAL`, `03 DUPLICATE`.
- **100% Offline**: No `INTERNET` permission, no ads, no analytics.
- **Performance Systems**: Clamped delta-time physics loop, `ObjectPool` particle ring buffer, `LODManager` distance LOD + forward frustum culling, `ChunkManager` 16m streaming grid, `Display` 90/120 Hz refresh-rate request, graphics quality toggle (`HIGH`/`BALANCED`), and FPS cap selector (`60`/`90`/`120`).
- **Procedural Audio**: Offline `AudioTrack` PCM synthesis (`SoundSynthesizer.kt`) for footsteps, jumps, alignment chords, camera shutter, photo stamp, circuit power-up, teleport, VHS rewind, and cat meow.
- **Local Save System**: `SaveSystem.kt` stores unlocked stage, player position, totals, graphics quality, FPS cap, and mute preference locally via `SharedPreferences`.

## Project Structure
```text
android-project/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── assets/shaders/        (pbr_lit.vert/frag, sky_dome.vert/frag)
        ├── res/values/            (strings.xml, themes.xml)
        └── java/com/sightline/game/
            ├── MainActivity.kt
            ├── core/              (Math3D, GameState, GameLogic, RewindBuffer, SaveSystem, ObjectPool)
            ├── render/            (ShaderProgram, Mesh, ProceduralTextures, LightingRig, LODManager, SceneRenderer)
            ├── world/             (ChunkManager, SkyDome, DayNightWeather, LevelBuilder)
            ├── entities/          (Player, TeleporterEntity, TripodCameraEntity, BatteryEntity, TabbyCatEntity)
            ├── input/             (VirtualJoystick, ActionButtons, CameraController)
            ├── ui/                (HudOverlayView, MenuController)
            └── audio/             (SoundSynthesizer)
```

## Controls
- **Left Virtual Joystick**: Move forward/back/strafe.
- **Right Screen Touch-Drag**: Look around.
- **USE**: Pick up photo/battery, drop battery, enter tripod camera, capture photo, pet cat, or enter teleporter.
- **STAMP**: Aim and stamp held photo (carve iron gate, materialize bridge, or duplicate battery).
- **JUMP / RUN**: Jump (with coyote time & buffering) / Sprint.
- **◄◄ (Top-Right)**: VHS Rewind.
- **♪ / ❚❚**: Mute / Pause & Settings (Quality, FPS cap, Stage select).

## Build Instructions (APK)

### Option 1: Android Studio
1. Copy the `android-project/` folder to your machine.
2. Open **Android Studio** -> **File > Open** -> select `android-project/`.
3. Let Gradle sync (ensure **JDK 17** and **Android SDK Platform 34** are installed).
4. Click **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

### Option 2: Command Line
```bash
cd android-project
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
```

## Placeholder Assets (Easy to Replace)
All textures and sounds are generated in code (`ProceduralTextures.kt` and `SoundSynthesizer.kt`). Replace any `uploadBitmap(...)` call with `BitmapFactory.decodeStream(assets.open("textures/..."))` or load `.obj`/`.glb` meshes in `Mesh.kt` to swap in custom artwork.

## Known Simplifications vs. the Reference Video
- **Real-time Stencil Portal Rendering**: Perspective slices use positioned/cropped textured quads rather than multi-pass arbitrary-angle portal stencil clipping.
- **Shadow Maps**: Uses directional warm/cool hemisphere shading + rim contrast rather than dynamic cascaded shadow maps to keep mobile frame rates locked at 60–120 FPS.
- **Voice Acting & Full Physics Ragdolls**: Replaced with procedural synth chimes and on-screen cat dialog captions.
