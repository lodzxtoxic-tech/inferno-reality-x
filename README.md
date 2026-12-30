# INFERNO REALITY X 0.3.0 (core build, NOT yet compiled or tested)

## Build without installing anything (best for a 4 GB PC)
1. Create a GitHub repository and upload ALL files in this folder, including the hidden `.github` folder
   (if the web upload skips it, create `.github/workflows/build.yml` with "Add file" and paste its contents).
2. Open the Actions tab, wait for "build", download "Artifacts". The mod jar is inside.

## Build locally
Needs JDK 25. Linux: `chmod +x gradlew && ./gradlew build`. Windows: `gradlew.bat build`.
Jar: `build/libs/`.

## Install
Minecraft 26.3 + Fabric Loader 0.20.1+ + Fabric API 0.170.0+26.3; put both jars in `mods`.

## Keys (change in Options > Controls)
RShift menu, F7 HUD, Insert panic, Y waypoint, J/K pos1/pos2, U fill, V sphere, B walls, N copy, M paste, Z undo.

## Limits
- Trainers only measure your own input. Crystal time is from use press to your next hit within 3 s.
- Right CPS counts presses, not held repeats.
- Custom crosshair draws over the vanilla one. Paste does not rotate.
- Extreme is the lowest view distance; no profile promises an FPS gain. Particles are not changed.
- Building: private singleplayer only, one undo step (lost on restart), chests and other block entities skipped.
  Back up the world first.

## Not included yet
aim trainer, road/schematics, shulker preview,
inventory search, crosshair editor, free HUD dragging, GUI search, profile import/export, replay, automated tests.

## If the build fails
Send the first `error:` lines from the Actions log.
