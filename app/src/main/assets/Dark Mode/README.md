# Dark Mode theme

`theme-palette.png` is a visual editing sheet for the non-image colors. Recolor only the solid boxes, keep the image dimensions and labels intact, and use the edited sheet to update `theme.json`.

When dark mode is enabled, the app resolves its images from the logical `theme3/` paths in this folder. Pixel-identical images may be physically shared with the light theme; `../theme_asset_aliases.tsv` maps removed duplicate paths to their shared image. Edit a shared image only when both themes should change; to customize it independently, add a separate image and update the alias map. The app does not automatically tint dark-mode artwork.

The app reads `theme.json` only when dark mode is enabled; it does not read `theme-palette.png` directly. The palette controls text and fallback UI colors, including the info circle, buttons, and in-app calendar. PNG colors and details come from the corresponding files in `theme3/`.

Calendar and clock picker artwork is stored in `theme3/`. Pixel-identical images share a file through the alias map; create separate image files and update that map before editing one theme independently.

In dark mode, `theme3/palace-background.png` is used on the dashboard, login/welcome, and about pages. `theme3/normal-background.png` is used on all other pages. Light mode keeps its original page backgrounds.

## Dashboard backgrounds

Edit `theme3/Under-Background.png` for the top photo and `theme3/background.png` for the bottom layer. The dashboard combines these two images. Keep their dimensions unchanged. The older `Dashboard Background/` files are retained as copies; the app reads the files in `theme3/`.
