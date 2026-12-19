[![VelocityNavigator](https://raw.githubusercontent.com/DemonZ-Development/VelocityNavigator/main/assets/banner.webp)](https://demonz.org)
# VelocityNavigator

VelocityNavigator is a lobby routing and load balancing plugin for Velocity proxies. It checks backend health, capacity, drain state, and maintenance flags before transferring players, with no required dependencies and an optional backend bridge inside the same JAR.

It is:

* **health-aware** - pings backends, runs per-server circuit breakers (`CLOSED`, `OPEN`, `HALF-OPEN`), retries failures, and caps offline cache at 5 seconds so recovered lobbies return fast.
* **multi-strategy** - supports 9 routing modes (`least_players` by default, `power_of_two`, `weighted_round_robin`, `consistent_hash`, `latency`, `least_connections`, `geo_distance`, `round_robin`, `random`), sticky sessions, and contextual lobby pools.
* **single universal JAR** - runs on Velocity `3.4.x` (Java 17+), `3.5.x` (Java 21+), and `4.0.0-4.4.1` (Java 25), and drops straight onto Paper and Purpur `1.16.5-26.4.1`, Spigot `1.16.5-26.4.1`, and Folia `1.20.x-26.3` (Java 17 bytecode; 26.4/26.4.1 backends run on Java 25).
* **proxy-only friendly** - `/lobby menu` falls back to a clickable chat selector with a one-time hint when a backend lacks the bridge JAR, and opening a menu does not consume the `/lobby` cooldown.
* **customizable** - native Java dialogs (clients 1.21.6+ on capable Paper/Purpur/Folia backends), chest inventories, Bedrock forms, backend YAML menus, packet/mannequin NPCs, and 15 built-in language packs.
* **free and open source** - released under the Apache License 2.0 with full source code on GitHub.

### Also Included

* **Diagnostics & safe operations** - `/vn doctor`, `/vn debug player <name>`, `/vn drain`, `/vn maintenance`, `/vn servers`, and `/vn config validate`.
* **Built-in features (on by default)** - parties (`/party`), capacity queues (`/queue`), player affinity, backend state filtering, server management, MOTD rotation, bStats, and dual-source update checking (DemonZ + Modrinth, `release` channel).
* **Optional features (off by default)** - proxy authentication (`argon2id`), Redis multi-proxy sync, geo-location routing, local web dashboard (port `9226`), Prometheus exporter (port `9225`), Bedrock forms (auto-enables with Floodgate), and verbose debug logging.
* **Storage options** - JSON files by default, with optional SQLite, MySQL, MariaDB, and PostgreSQL (HikariCP pooling).
* **Optional integrations** - GeyserMC/Floodgate, GeoRestrict, PlaceholderAPI, SkinsRestorer, ViaVersion, and MaxMind GeoLite2.

For full command tables, permissions, and configuration details, see the [Commands Wiki](https://github.com/DemonZ-Development/VelocityNavigator/wiki/Commands-and-Permissions) and [Configuration Wiki](https://github.com/DemonZ-Development/VelocityNavigator/wiki/Configuration-Guide).

### Quick Start
1. Drop `VelocityNavigator-4.6.1.jar` into your Velocity `plugins/` folder (Java 17 for Velocity 3.4.x, Java 21 for 3.5.x, Java 25 for 4.x).
2. Start and stop the proxy once to generate configs in `plugins/velocitynavigator/`, then list your lobbies in `navigator.toml` matching `velocity.toml`.
3. Optionally copy the same JAR to Paper, Purpur, Spigot, or Folia backends for native dialogs, chest menus, NPCs, YAML menus, and PlaceholderAPI values.
4. Run `/vn config validate`, `/vn doctor`, and `/lobby` to verify routing. Use `/vn reload` after config edits.

### Useful Links
For the latest jars and quick updates, head to [demonz.org](https://demonz.org).

Full setup guides, commands, permissions, and API docs live on the [wiki](https://github.com/DemonZ-Development/VelocityNavigator/wiki). Check there first when configuring optional features.

Support is available on [Discord](https://discord.com/invite/GYsTt96ypf). If something is unclear or you need help with setup, that is the fastest place to ask.

If you run into a bug, please [open an issue on GitHub](https://github.com/DemonZ-Development/VelocityNavigator/issues).
