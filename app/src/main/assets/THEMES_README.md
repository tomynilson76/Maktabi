## App assets

The original Maktabi theme artwork and bundled language fonts were created by Mekki Mohamed. They are reserved under the terms in the repository's [copyright and license notice](../../../../LICENSE.md). Third-party materials, including legal texts, are excluded and retain their applicable terms.

The app uses the Premium theme assets in `theme3` and the fixed language fonts `fonts/arabic_1.ttf` and `fonts/french_1.ttf`. Pixel-identical theme images are stored once; `theme_asset_aliases.tsv` preserves their logical names for both themes. Keep that alias file and the shared image targets when updating theme assets.

Dark-mode colors are editable in `Dark Mode/theme.json`, and dark-mode-specific images are in `Dark Mode/theme3/`. Pixel-identical images can be shared between themes through `theme_asset_aliases.tsv`; light and dark mode still resolve their own logical asset names. See `Dark Mode/README.md` for details.

Theme3 images use shared names for page backgrounds, buttons, inputs, popups, and cards. Page-specific controls can use a page suffix, such as `button_dashboard.png` or `popup_profile.png`; the app checks the page-specific image before the generic image.

The dashboard notification bell uses `theme3/icon_notification_bell.png`; replace that PNG to customize the bell.

The notifications page background uses `theme3/notifications.png`; it starts as a copy of `dashboard.png` and can be edited independently.

Dashboard quick access uses `button_half_access_rapide.png` for its six half-width shortcuts and `button_dashboard.png` for its full-width shortcut.

The Save and Add actions in all three employment schedule edit tabs use `button_save.png`.

Countdown text and behavior remain code-driven; their editable backgrounds are transparent rounded PNGs in `theme3` sized 1080x320 px. The views keep their existing layout size and pulse animation.

- `countdown_button_reminder.png`: `تنبيه` and open/undefined reminder states.
- `countdown_button_soon.png`: `قريبا`.
- `countdown_button_very_soon.png`: `قريبا جدا`.
- `countdown_button_expired.png`: `انتهت` (Takdimati deadline).
- `countdown_button_deadline_expired.png`: `انتهى الأجل` (complaint deadline).
- `countdown_button_followup_expired.png`: `انتهى الأجل` (follow-up recours deadline; this state is red).
- `countdown_button_recours_expired.png`: `منتهية` (recours deadline).

Dark-mode calendar and clock pickers use independently editable copies in `Dark Mode/theme3/`: selected day/time, header, confirm, and cancel PNGs. The app keeps using the original `res/drawable` files in light mode.

Client and case detail assets:

- `input_note_clients_page.png`: client-details note field.
- `card_client_clients_page.png`: client list cards.
- `card_case_clients_page.png`: case cards inside client details.
- `complaint_details.png`: editable wallpaper for the complaint details page; the page content remains dynamically rendered by the app.
- `button_status_detained_case_page.png`: detained status button (red).
- `button_status_not_detained_case_page.png`: not-detained status button (green).

Status labels are drawn by the app over the status images in black.
