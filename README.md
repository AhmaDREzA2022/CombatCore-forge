# Combat Core (Forge 1.8.9)

Lightweight client-side PvP helper for Minecraft Forge 1.8.9.

## What's new in 1.1.1

- Fixed Hit Flick's invisible, same-call rotation change.
- The attack is queued until a later player tick, leaving a render opportunity for the sideways head turn before the attack.
- The flick changes the rendered head and server-facing yaw without snapping the local camera.
- The original head facing and server yaw are restored after the attack.
- A queued flick is cancelled and restored if the module is disabled or a GUI is opened.

## Requirements

- JDK 8
- Git
- Internet access for the first Gradle/Forge dependency setup

## Build

```bash
git clone https://github.com/AhmaDREzA2022/CombatCore-forge.git
cd CombatCore-forge
chmod +x gradlew
./gradlew setupDecompWorkspace
./gradlew build
```

On Windows use `gradlew.bat setupDecompWorkspace` and `gradlew.bat build`.

The jar is written to `build/libs/CombatCore-1.1.1.jar`. Put it in the Minecraft 1.8.9 Forge `mods` folder.

## Modules

| Module | Description |
|---|---|
| W-Tap | Releases and re-presses W after a hit |
| S-Tap | Briefly presses S after a hit |
| Jump Reset | Jumps on knockback |
| Block Hit | Right-clicks with a sword shortly after a hit |
| Hit Flick | Briefly turns the rendered head sideways around an attack, then restores the original facing |

## Controls

- Right Shift: open/close ClickGUI
- Per-module keybindings: toggle modules

Config: `.minecraft/config/combatcore.json`
