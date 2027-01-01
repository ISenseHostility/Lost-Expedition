# Branding

Everything you see on the README and the CurseForge page is drawn here, in code, one pixel at a time. The pages in [`src`](src) are HTML canvases, and [`render.js`](render.js) turns them into images.

![Lost Expedition](banner.gif)

## Files

| File | Used for |
|---|---|
| `icon.gif`, `icon.png` | The project's avatar. The mod list in the game shows a 256 px copy of it |
| `logo.gif`, `logo.png` | The name on its own, on a transparent background |
| `banner.gif`, `banner.png` | The top of the README and the CurseForge page |
| `trip.gif`, `trip.png` | The five steps of a trip |
| `expeditions.gif`, `expeditions.png` | The five expeditions, their relics and where they were going |
| `headers/` | Section headings, one per section |
| `badges/` | Loaders, links and Minecraft versions |
| `items/` | Item icons for tables, enlarged from the in-game textures |
| `footer.gif`, `footer.png` | The bottom of both pages |

Everything that moves is a GIF that loops, with a PNG of its first frame beside it for places that don't take GIFs.

## Rendering

You need Node.js 18 or newer.

```bash
npm install
```

```bash
npx playwright install chromium
```

```bash
node render.js
```

To render only some of the images, name a part of their path:

```bash
node render.js header
```

`node render.js sprites` makes a preview sheet of every sprite in `build/`.

## Changing things

- **Sprites, palette and movement** are in [`src/lib/pixel.js`](src/lib/pixel.js). Sprites are drawn as text, with one character per pixel.
- **Headings and badges** are lists at the top of [`render.js`](render.js). Add a line there for a new one.
- **Item icons** come from the textures in `26.x`, so render them again after changing a texture.

## Credits

- The fonts [Pixelify Sans](https://github.com/eifetx/Pixelify-Sans), [Silkscreen](https://github.com/googlefonts/silkscreen) and [Jersey 10](https://github.com/scfried/soft-type-jersey) are under the [SIL Open Font License](src/fonts/OFL.txt).
- The logos of GitHub and CurseForge on the badges come from [Simple Icons](https://simpleicons.org) (CC0). They belong to their owners.
- Everything else is under the [MIT License](../LICENSE), like the mod.
