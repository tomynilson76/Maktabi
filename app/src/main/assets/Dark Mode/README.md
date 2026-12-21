# Dark Mode theme

`theme-palette.png` is a visual editing sheet for the non-image colors. Recolor only the solid boxes, keep the image dimensions and labels intact, and use the edited sheet to update `theme.json`.

When dark mode is enabled, the app loads its images from `theme3/` in this folder. This directory is a separate copy of the complete light theme asset set. Edit its PNGs directly; the app does not automatically tint dark-mode artwork. Light mode continues to load images from the top-level app `assets/theme3/` folder.

The app reads `theme.json` only when dark mode is enabled; it does not read `theme-palette.png` directly. The palette controls text and fallback UI colors, including the info circle, buttons, and in-app calendar. PNG colors and details come from the corresponding files in `theme3/`.

In dark mode, `theme3/palace-background.png` is used on the dashboard, login/welcome, and about pages. `theme3/normal-background.png` is used on all other pages. Light mode keeps its original page backgrounds.

## Dashboard backgrounds

Edit `theme3/Under-Background.png` for the top photo and `theme3/background.png` for the bottom layer. The dashboard combines these two images. Keep their dimensions unchanged. The older `Dashboard Background/` files are retained as copies; the app reads the files in `theme3/`.
