# SAO Quality of Life Tool

A standalone companion tool for **Sword Art Offline** (NeoForge 26.2) that adds QoL upgrades for **Painting**, **Blacksmithing**, **Fishing**, and **3D Item Inspection**—without putting anything in your `mods/` folder.

## Features

- **Painting**
  - Cursor-anchored **Zoom** (`Scroll` / `+` `-`), **Right-Drag Pan**, **Eyedropper**, **Pixel Grid**, and **Hide Easel**.
  - **Image Overlay, Color Check & Glow:** Paste JSON from [sao.trashwiki.com/painting](https://sao.trashwiki.com/painting/) to project reference pixel art with dye-mix recipe labels, filter color-by-color, check painted accuracy (SAO dye/mix/opacity matching with close-yellow vs wrong-red highlights and an in-game hover recipe banner), toggle **Glow** for a crisp single-line blue glow outline around all remaining unpainted squares, and toggle **Auto Next** to automatically advance to the next unfinished color when you finish painting the current one.
- **Blacksmithing**
  - **Deep Zoom** (`Scroll` / `+` `-`), **360° Right-Drag Orbit** (`Shift + Right-Drag` to pan), and **3D Anvil Weapon Inspect** (`F` for CS:GO showcase).
  - **Blade Overlay *(Work in Progress)*:** Paste JSON from [sao.trashwiki.com/blade-designer](https://sao.trashwiki.com/blade-designer/) for an anvil blueprint guide and step checklist.
- **Fishing**
  - **A / S / D Minigame HUD:** Interactive Aincrad fish battle lane above the hotbar with live reel distance and directional counter-key prompts (`Fish Left -> Hold D`, `Fish Right -> Hold A`, `Away / Tired -> Hold S`), plus customizable HUD scale and vertical offset.
  - **Bite & Approach Radar:** Holographic bobber radar showing approaching fish, nibble pips, and an instant **HOOK NOW!** alert when a fish bites.
- **Misc**
  - **Inventory 3D Inspect:** Adds an **Inspect** button above **Give** in the SAO Items menu for full-screen CS:GO-style 3D item inspection.
  - **Weapon 3D Preview:** Paste a `.blade.json` blueprint and click **Show Weapon In-Game** to preview custom weapons in 3D before forging.

## Requirements

- **[Java 25 JDK](https://adoptium.net/temurin/releases/?version=25)** (must be a **JDK**, not a JRE)
- **Minecraft (NeoForge 26.2)** running **Sword Art Offline**

## How to Use

### Windows
1. Extract the ZIP folder and launch **Sword Art Offline**.
2. Double-click **`SAO-QoL-Tool.jar`** or **`Inject-SAO-QoL-Tool.bat`**.
3. On the **Home** tab, select your Minecraft process and click **Inject**.
4. Click **Uninject** (or close the tool) anytime to cleanly remove all hooks.

### macOS & Linux
1. Launch **Sword Art Offline**.
2. Open a terminal in the folder containing `SAO-QoL-Tool.jar` and run with **Java 25 JDK**:
   ```bash
   java -jar SAO-QoL-Tool.jar
   ```
3. On the **Home** tab, select your Minecraft process and click **Inject** (if your process isn't listed automatically, pass its PID directly: `java -jar SAO-QoL-Tool.jar <pid>`).
4. Click **Uninject** (or close the tool) anytime to cleanly remove all hooks.

## Links

- **Painting Converter:** https://sao.trashwiki.com/painting/
- **Blade Designer *(WIP)*:** https://sao.trashwiki.com/blade-designer/
- **Community Discord:** https://discord.gg/vg96GHMRev
- **Releases & Updates:** https://github.com/fembexx/SAO-QoL/releases
- **YT Vid:** https://youtu.be/BaKE_51nEX4

## Build from Source

Run **`Build.bat`** on Windows (with Java 25 JDK installed) to compile `src/` and build `SAO-QoL-Tool.jar`.
