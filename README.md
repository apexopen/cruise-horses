# Horse Cruise Control (Fabric 26.1.2)

Ready-to-build Fabric mod project for Minecraft `26.1.2` (Java `25`).

## Build & Install
1. Open this folder in **IntelliJ IDEA** (using JDK 25) or open **Terminal** inside this folder.
2. Run:
   ```bash
   ./gradlew build
   ```
   *(On Windows, run `gradlew.bat build`.)*
3. Copy the compiled `.jar` from `build/libs/` into your `.minecraft/mods` folder alongside **Fabric API** for `26.1.2`.

## Controls (While Riding a Horse)
- **Up Arrow / Down Arrow:** Adjust speed by `±5` blocks/sec (`5` to `100` b/s)
- **C:** Toggle Auto-Cruise ON/OFF (`S` cancels cruise)

## Chaos Controls (While Riding a Horse)
- **Left Arrow:** Hold to brake (also cancels cruise)
- **Right Arrow:** Toggle Walk on Water
- **O:** Hold to ascend (takes off, horse hovers with no gravity)
- **L:** Hold to descend (lands and ends flight)
- **K / ; (the `:` key):** Turn left / right
- While flying, hold **W** (or use cruise) to fly forward at your set speed
- Ridden horses take no fall damage
- While riding, any other keybind on the same keys as these is temporarily unbound; they are restored when you dismount or open a menu


---

# 🐴 Super Horse Control

Take full control of your horse! Adjust your mount's speed on the fly—all the way up to **100 blocks per second**—walk across water, and even take to the skies.

---

## ✨ Features
* **Custom Speed Control:** Scale your horse's speed dynamically up to **100 b/s**.
* **Flight Mode:** Lift off and fly anywhere while mounted.
* **Water Walking:** Ride smoothly across oceans, rivers, and lakes without sinking.
* **Instant Braking:** Come to a quick stop whenever you're moving too fast.

---

## 🎮 Controls

| Key | Action |
| :--- | :--- |
| **W / A / S / D** | Move *(quite obviously)* |
| **Up Arrow** | Increase speed |
| **Down Arrow** | Decrease speed |
| **O / L / ; / K** | Fly |
| **. / >** | Water Walk |
| **, / <** | Brake |

*(Tip: You can customize or check for conflicts in your Minecraft Controls settings if applicable.)*

---

## 📦 Installation
1. Install your required mod loader (**Fabric** / **NeoForge** / **Forge**).
2. Download the `.jar` file for your Minecraft version.
3. Drop the file into your `mods` folder and launch the game!
