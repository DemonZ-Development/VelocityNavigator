# Accessibility

DemonZ Development aims to keep VelocityNavigator usable across different Minecraft clients, languages, and server setups.

## Built-in Accessibility Options

- **Multiple selector formats**: Players can switch between native Java dialogs (1.21.6+ clients on capable Paper/Purpur/Folia backends), chest inventories, native Bedrock forms (Geyser/Floodgate), and plain clickable chat menus (`java_menu.type = "chat"`).
- **Keyboard and screen-friendly text**: Chat selectors and console commands work without mouse-driven inventory slots. Console logging omits ANSI escape codes on Spigot/CraftBukkit so plain log readers stay clean.
- **Localization**: 15 language packs ship out of the box, and every player-facing message can be customized through `.properties` files using MiniMessage or legacy colour codes.
- **Readable defaults**: Menu items include clear text names, lore status indicators (open, full, draining, maintenance, offline), and explicit fallback messages when a backend bridge is unavailable.

## Reporting Barriers

If you encounter a readability, localization, keyboard-navigation, or Bedrock/screen-reader barrier in VelocityNavigator or its documentation, please open an issue on GitHub or email **demonzdevelopment@gmail.com**.
