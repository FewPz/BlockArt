
# BlockArt

Render images into Minecraft using terracotta blocks.  
Players with permission can **download images** into the plugin’s data folder, then **render them in the world** as pixel art.

---

## ✨ Features
- `/blockpic download <url> <name>` – Download an image from the internet into the plugin’s `images` folder  
- `/blockpic create <file> <width> <height>` – Render an image at your current location & facing direction  
- `/blockpic list` – List available images in the `images` folder  
- `/blockpic undo` – Undo the last image you rendered  

✔️ Supports PNG, JPG, JPEG, and WEBP  
✔️ Uses **OKLab color distance** for high-quality block matching  
✔️ Optional **Floyd–Steinberg dithering** for smoother gradients  
✔️ Async image processing + **safe batched block placement** on the main thread  

---

## 📦 Installation
1. Download or build the plugin JAR  
2. Place it in your server’s `plugins/` folder  
3. Restart the server  
4. A folder `plugins/BlockArt/images/` will be created automatically  

---

## 🔧 Configuration
No config file is required. Images are stored inside:

```
plugins/BlockArt/images/

````

Place any `.png`, `.jpg`, `.jpeg`, or `.webp` files here to use with `/blockpic create`.

---

## 🛠 Commands
| Command | Description | Permission |
|---------|-------------|------------|
| `/blockpic download <url> <name>` | Download an image from a URL | `blockpic.admin` |
| `/blockpic create <file> <w> <h>` | Render an image in the world | `blockpic.admin` |
| `/blockpic list` | Show available images | `blockpic.admin` |
| `/blockpic undo` | Remove your last rendered image | `blockpic.admin` |

---

## 🔑 Permissions
```yaml
blockpic.admin:
  description: Allows use of all /blockpic commands
  default: op
````

---

## 📋 Requirements

* Minecraft server `1.21+` (Paper/Spigot compatible)
* Java 21