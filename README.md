# PlayerInsight v2.4.2 — Detailed Player Activity Logging Plugin

[English](README.md) | [中文](README.zh-CN.md)

Records what every player does on your server and turns those records into reports that are
**readable by humans and directly consumable by AI**.

The same feature set is built as several artifacts. **`universal/` is the current build: one jar that loads on Paper 26.3 and 26.4.1** (26.4 also works); `26.3/`, `26.4/` and `26.4.1/` are per-version historical builds that still compile and run:

| Build | Target platform | Bytecode | Artifact |
| --- | --- | --- | --- |
| `1.12.2/` | Paper / Spigot 1.12.2 | Java 8 | `dist/PlayerInsight-2.3.0-1.12.2.jar` |
| `1.21.11/` | Paper 1.21.x | Java 21 | `dist/PlayerInsight-2.3.0-1.21.11.jar` |
| `26.3/` | Paper 26.3 (Java 25 minimum) | Java 25 | `dist/PlayerInsight-2.3.0-26.3.jar` |
| `26.4/` | Paper 26.4 (Java 25 minimum) | Java 25 | `dist/PlayerInsight-2.4.0-26.4.jar` |
| `26.4.1/` | Paper 26.4.1 (Java 25 minimum) | Java 25 | `dist/PlayerInsight-2.4.1-26.4.1.jar` |
| `universal/` | **Paper 26.3 / 26.4 / 26.4.1 (one jar)** | Java 25 | `dist/PlayerInsight-2.4.2-universal.jar` |

Reports are Markdown only; a day or month in which no player left any record produces no file at all
(see section 4). Chain-mining plugins such as Veinminer are recorded block by block (see section 3.1).

All three builds share identical events, data structures and report formats (the same `PlayerStats` /
`ReportGenerator` code). Only version-specific parts differ: the chat event (1.12.2 uses
`AsyncPlayerChatEvent`, 1.21.11 and 26.3 use `AsyncChatEvent` + Adventure), block state strings (data values
vs. block states), player ping / client brand, the server's native statistic names, and swimming / riptide state.

The 26.3 and 1.21.11 sources are byte-for-byte identical apart from `Compat.java`, `plugin.yml`
(`api-version: '26.3'`) and the build script; the difference is that 26.3 targets the Paper 26.3 API
(Adventure 5.x) with Java 25 bytecode. The 26.3 jar therefore loads only on 26.3 or newer servers, and
the 1.21.11 jar will not load on 26.3.

---

## 1. Installation

1. Put the jar for your version into the server's `plugins/` directory (**only one** of the two per server).
2. Start the server; the plugin generates `plugins/PlayerInsight/config.yml`.
3. Edit the configuration, then run `/pi reload` or restart the server.

Upgrading from v1 does not require deleting data: the raw log format is backward compatible, v2 keeps
reading old files and includes the old format in its reports.

## 2. Commands

| Command | Effect |
| --- | --- |
| `/pi report <player>` | Generate this month's report (Markdown) |
| `/pi month <player> <yyyy-MM>` | Generate a report for a specific month |
| `/pi day <player> [yyyy-MM-dd]` | Generate a per-day detail report for a player |
| `/pi blocks <player> [today\|month\|yyyy-MM]` | View a "blocks mined" leaderboard directly in game |
| `/pi top [month\|day]` | Server leaderboards: online time / mining / deaths, Top 10 |
| `/pi last <player> [count]` | The player's most recent events (10 by default, 50 max) |
| `/pi where <player>` | The player's last position (current position if online) |
| `/pi trace <player> [page]` | Paged trail log lookup (10 rows per page, newest first) |
| `/pi status` | Runtime status: switches, TPS, online count, trail/data directory sizes, heartbeats and skips |
| `/pi stats [player]` | List of tracked players / this month's summary for one player |
| `/pi pd [player]` | Plugin data pulled through PlaceholderAPI (Paper's Delight cooking stats and effects, Slimefun research progress) |
| `/pi gen <daily\|monthly\|records> [date]` | Manually re-run an automatic report |
| `/pi cleanup` | Delete historical aggregate reports that have no player records |
| `/pi reload` | Reload the configuration |

Alias `/playerinsight`; permission node `playerinsight.use` (OP by default).
Offline players can also be queried by name (through the `players.yml` index and log parsing).

## 3. What is recorded

Raw events are written to `plugins/PlayerInsight/data/<uuid>/<yyyy-MM>.jsonl`, one event per line.
Reports are re-aggregations of those raw logs, so **any report can be regenerated with `/pi gen` and
will always match the logs**.

| Event | Contents |
| --- | --- |
| `SESSION` | Join/quit, IP, client brand, ping, game mode, world, coordinates; quit includes the session duration |
| `MOVE` | World/dimension, coordinates, facing, distance moved, **movement mode** (walk/sprint/sneak/swim/fly/elytra/boat/minecart/horse), biome, block below, light level |
| `BLOCK` | **Break/place**: material, world, exact coordinates, Y level, **held tool**, block state, light level, whether it is an ore; breaking also includes the **drop list** (e.g. `DIAMOND x1`) |
| `ITEM` | Pickup/drop/eat/craft/smelt/enchant/anvil/brew/shear/breed/tame/fill and empty bucket/tool wear and break (with counts and coordinates); **fishing results** (CAUGHT_FISH / FAILED_ATTEMPT…); **villager trades** (what was traded and how many); **projectile launches** (arrow/trident/ender pearl/snowball/potion) |
| `COMBAT` | **Combat summary**: every N seconds writes hits, damage dealt, weapon and target distribution as a single event (no hundreds of log lines per fight) |
| `SNAPSHOT` | **Quit snapshot**: level/experience/health/food/position/held item/equipment + inventory statistics (how many kinds, how many items, main items) |
| `CONTAINER` | Container opened: type (chest/furnace/ender chest/barrel…), custom title, coordinates |
| `CHAT` / `COMMAND` | Raw chat text, raw command text and command name, position |
| `DEATH` | Cause, killer, coordinates, **drop list**, experience lost, level, equipment at the time |
| `KILL` / `PVP` | Player kills and PvP exchanges (damage, weapon, remaining health, coordinates) |
| `MOBKILL` | Mob type killed, weapon, coordinates, experience dropped |
| `DAMAGE_TAKEN` | Damage from non-player sources (cause, source entity, amount, coordinates) |
| `ADVANCEMENT` | Advancement earned (recipe advancements filtered out) |
| `WORLD` / `TELEPORT` / `PORTAL` | World changes, teleports (with cause and from/to coordinates), portals |
| `SLEEP` / `GAMEMODE` / `LEVEL` | Sleeping, game mode changes, level-ups |
| `IGNITE` / `SIGN` | Igniting blocks, sign contents |
| `STATS` | **Server-native cumulative statistics snapshot** (captured on join/quit): total play time, deaths, kills, fish caught, enchantments, distance per movement mode, ores mined, and other lifetime totals |
| `TRAIL` | **Periodic heartbeat**: records position + held item every N minutes (for report statistics; also appended to a human-readable trail log) |

There is also a `players.yml` player index (uuid ↔ name, first/last seen; historical logs are backfilled automatically).

### 3.1 Chain-mining plugins (Veinminer)

[Veinminer](https://github.com/MiraculixxT/Veinminer) (2.x, Paper/Folia plugin) mines a whole vein from one
block. It breaks the vein block by block and, on the Paper build, fires a `VeinminerEvent extends
BlockBreakEvent` for every block **before** the block is set to air — so PlayerInsight records each vein
block as a normal break, with its real material, tool, coordinates and drops.

To stay correct even when a plugin clears the block before dispatching the event, PlayerInsight keeps a
`LOWEST`-priority snapshot of the block's material and falls back to it if the `MONITOR` handler already
sees `AIR`. Events that arrive as a `BlockBreakEvent` subclass are tagged in the raw log:

```json
{"type":"BLOCK","action":"BREAK","material":"DIAMOND_ORE","ore":true,"via":"VeinminerEvent","vein":true}
```

Those breaks are counted as ordinary mined blocks (`vein` is only an extra attribute), the monthly report
adds a “chain-mined” line under section 4, and the daily overview adds a “chain-mined” row. `/pi status`
reports whether Veinminer is installed and how many vein blocks the current session has recorded — the
quickest way to confirm the integration actually works on your server.

Note: only distribution that **fires Bukkit events** can be seen this way (the 2.x plugin). The 1.x
datapack variant breaks blocks through vanilla functions and fires no events, so no listener-based
plugin — PlayerInsight included — can attribute that mining to a player.

## 4. What reports are produced

```
plugins/PlayerInsight/
├── data/<uuid>/<yyyy-MM>.jsonl      # raw events (append-only, never rewritten)
├── players.yml                      # player index
├── state.properties                 # automatic report progress
├── reports/
│   ├── daily/<date>-all-players.md   # server daily report (summary table, block leaderboard, per-player detail)
│   ├── monthly/<player>-<month>-report.md  # player monthly report (19 sections)
│   └── monthly/<month>-all-players.md      # server-wide monthly summary
├── trail/                                   # trail text log (human-readable, rolled by period)
│   └── 2026-09-21-20.log                    # time | player | world:X:Y:Z | held item | note
└── records/<player>/<player>-<from>_to_<to>.md    # per-N-day player records (day-by-day + detail)
```

Only Markdown is produced. A day/month in which no player left any record produces **no file at all**.
On startup the plugin also deletes legacy empty aggregate reports (reports that only say “0 active players”);
run `/pi cleanup` to repeat it.

Monthly report sections: key metrics → session timeline → movement and activity range →
**mining detail (by material + ores + Y-level distribution + tools + coordinates/state/light of every break + first/last time each ore was obtained)**
→ placement detail → items and production → container access → combat (deaths include drops and equipment) → progress and life activities → chat and commands
→ worlds/dimensions/teleports → admin command audit → **risk reference signals** (mining speed, ore output rate, deep-ore share, late-night mining share, container access frequency, …)
→ server-native cumulative statistics → **active hours and activity areas** (24-hour histogram + Top 15 activity chunks)
→ **output, combat and interaction detail** (total drops, hits/damage/targets/weapons, projectiles, villager trades, fishing results)
→ **state at the most recent logout** (level/health/position/equipment + inventory statistics)
→ **day-by-day detail** (online/mining/placing/deaths/chat… for each day of the month) → appendix (raw event counts).

See the `示例报告/` directory for examples (samples generated in the real event format).

## 5. Configuration highlights

Every entry in `config.yml` is commented. Common switches:

- `record.*`: per-category switches (blocks, items, containers, production, farming/breeding, advancements, combat, damage, teleports, **villager trades**, **projectiles**, **quit snapshots**, …).
- `trail-log.*`: trail text log (directory, interval, rolling hours, retention days, Excel BOM, JSONL heartbeat interval, TPS threshold, event-driven writes).
- `filter.*`: bot filtering, world blacklist, player blacklist, permission exemption.
- `block-detail.*`: block detail granularity (coordinates, Y-level distribution, tools, block state, light level). Turning these off only makes logs smaller; counts are unaffected.
- `combat-summary.interval-seconds`: combat summary interval (60 s by default).
- `report.per-day-detail`: whether the monthly report includes the day-by-day table (on by default).
- `move-log.interval-seconds` / `only-when-moved`: movement sampling interval and whether to record only while moving (5 s and moving-only by default).
- `cleanup-empty-reports`: on startup, delete legacy aggregate reports that contain no player records (on by default).
- `integrations.placeholderapi.*`: plugin integrations through PlaceholderAPI (see section 10).
- `player-record.interval-days`: generate a player record every N days.

Write strategy: raw logs are buffered per player and per month and flushed every 40 lines or every
5 seconds; everything is flushed on shutdown. Events are written synchronously so async threads cannot interfere with them.

## 6. Verifying the server really loaded the new version

Report files are **generated only once**: if a day's report already exists, the plugin does not rewrite
it automatically (to avoid overwriting archived records). So "I swapped in a new jar but the report is
still old" usually has one of these two causes:

1. **The old jar is still in the server**: the old 1.21.11 file was named `PlayerInsight-1.21.11.jar` (v1),
   while the new one is `PlayerInsight-1.21.11-5.jar` (v5). A different name does not mean a different version —
   the startup log is the reliable signal:

   ```text
   [PlayerInsight] Loading server plugin PlayerInsight v1.21.11-5
   [PlayerInsight] Enabling PlayerInsight v1.21.11-5
   ```

   If the log says v1 or `1.21.11-1`, the old jar is still being loaded.
2. **The old report was not rewritten**: regenerate it with a command (daily reports by day, monthly reports by month):

   ```text
   /pi gen daily 2026-09-20
   /pi gen monthly 2026-09
   ```

   You can also delete the corresponding old files under `plugins/PlayerInsight/reports/daily/` so the plugin rebuilds them automatically next time.

Also note: the third section of `reports/daily/<date>-all-players.md` is the "block leaderboard (all players merged)".
If it shows "_当日没有挖掘记录。_", there genuinely were no mining events captured that day (nobody broke
blocks, or that day's data came from an older version).

## 7. Building from source

Each version directory contains a `build.ps1` (uses only `javac` + `jar`; no Maven/Gradle needed):

```powershell
cd 1.12.2 ; .\build.ps1      # requires JDK 11 (--release 8)
cd 1.21.11 ; .\build.ps1     # requires JDK 21 (--release 21)
cd 26.3 ; .\build.ps1        # requires JDK 25 (--release 25); set PI_JDK if jdk-25 is not under Program Files\Java
cd 26.4.1 ; .\build.ps1      # requires JDK 25 (--release 25)
cd universal ; .\build.ps1   # universal jar (one for 26.3 / 26.4 / 26.4.1)
```

Dependencies (shipped with the project, under each version's `lib/`):

- 1.12.2: `paper-api-1.12.2.jar`, `bungeecord-chat.jar`
- 1.21.11: `paper-api-1.21.11.jar`, `adventure-api/key/text-serializer-plain`, `examination-api`, `bungeecord-chat-1.21.jar`
- 26.3: `paper-api-26.3.jar` (Paper switched the 26.x API to build-numbered versions such as
  `26.3.build.241-stable`), `adventure-api/key/text-serializer-plain` 5.2.0, `annotations-26.0.2`,
  `guava-33.6.0-jre`, `bungeecord-chat-1.21.jar`
- 26.4 / 26.4.1: same dependencies as 26.3, with the `paper-api` jar matching the server version (`paper-api-26.4.jar` / `paper-api-26.4.1.jar`, i.e. `26.4.build.58-alpha` / `26.4.1.build.85-alpha`).
- `universal/`: same dependencies as 26.3 (`paper-api-26.3.jar`; compiled against the 26.3 API).
- `shaded/`: relocated Gson (`com.playerinsight.lib.gson`), packaged into the jar so it cannot conflict with other plugins.

`tests\build-all.ps1` rebuilds all three artifacts and runs the consistency replay: it syncs the shared
sources, enforces per-version guards, then replays one log file through all three builds and compares
the generated reports line by line.

## 8. Offline replay tests

`tests/ReplayHarness.java` can feed a JSONL event file into the aggregation model and produce every
report without a server, which is how report quality and old-data compatibility are verified:

```powershell
$cp = "1.12.2\build\classes;1.12.2\shaded;1.12.2\lib\paper-api-1.12.2.jar;1.12.2\lib\bungeecord-chat.jar"
& "C:\Program Files\Java\jdk-11\bin\javac.exe" -encoding UTF-8 -classpath $cp -d tests tests\ReplayHarness.java
& "C:\Program Files\Java\jdk-11\bin\java.exe" -classpath "tests;$cp" ReplayHarness <events.jsonl> <output dir> <player name> <uuid> <yyyy-MM>
```

`tests/smoke-test.ps1` actually starts a Paper server in an isolated directory and checks plugin
loading, event registration, `/pi` commands and report generation (the 1.12.2 and 1.21.11 builds were
verified against a real server; the 26.3 build has only been compile- and replay-verified so far).

## 9. What changed from v1 to v2

1. Block logging went from "totals only" to "**every block carries material, coordinates, tool, state, light level and Y level**", aggregated by material with shares.
2. New ore-specific analysis: ore types, Y<16 / Y<0 counts, late-night mining share, number of chunks involved.
3. New full item and production chain (craft/smelt/enchant/anvil/brew/fishing output/shear/breed/tame/bucket/tool wear).
4. New container access, mob kills, damage sources, teleport/portal, sleep, level-up, ignite, sign and advancement events.
5. Death records carry the drop list, experience lost, level and equipment.
6. Reports grew from 11 coarse sections to 19 detailed ones.
7. Online time is now computed precisely by pairing JOIN/LEAVE (the old version counted a month's accumulation as a day's time).
8. Chinese chat gained two-character bigram tokenisation; the frequent-word tables only make sense on Chinese servers.
9. New `players.yml` player index with historical backfill, so offline players can be queried and read.
10. Compatible with v1 logs (including the old version writing pickups/drops/eating as `BLOCK` events).

## 10. Plugin integrations (PlaceholderAPI)

PlayerInsight can show data owned by *other* plugins by reading their
[PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) placeholders. It is a **soft dependency**:
with no PlaceholderAPI installed the whole integration layer stays off and the reports are unaffected.

Built-in profile — **Paper's Delight** (the plugin version of *Farmer's Delight*):

| Group | Data | Placeholder (as documented by Paper's Delight) |
| --- | --- | --- |
| Cooking pot | total dishes taken out | `%papersdelight_cooking_pot_cook_of_<player>%` |
| Skillet | total items cooked | `%papersdelight_skillet_cook_of_<player>%` |
| Cutting board | total cuts | `%papersdelight_cutting_board_cut_of_<player>%` |
| Nourishment / Comfort / Garlic | active?, remaining time (M:SS), total applications | `%papersdelight_<player>_effect_<id>[_time_remaining_formatted\|_times]%` |

The three cooking totals also resolve for **offline** players; the effect rows only resolve while the
player is online.

Built-in profile — **Slimefun** (placeholders per the
[Chinese wiki PlaceholderAPI page](https://slimefun-wiki.guizhanss.cn/PlaceholderAPI/)):

| Group | Data | Placeholder |
| --- | --- | --- |
| Research | total amount of researches (**server-wide**) | `%slimefun_researches_total_researches%` |
| Research | amount of unlocked researches | `%slimefun_researches_total_researches_unlocked%` |
| Research | percentage of unlocked researches | `%slimefun_researches_percentage_researches_unlocked%` |
| Research | total XP levels spent on unlocks | `%slimefun_researches_total_xp_levels_spent%` |
| Research | research title | `%slimefun_researches_title%` |
| Misc | GPS network complexity | `%slimefun_gps_complexity%` |
| Misc | Slimefun language (online only) | `%slimefun_language%` |
| Misc | accumulated activity time (**server-wide**) | `%slimefun_timings_lag%` |

Unlike Paper's Delight these placeholders take **no player-name argument**: PlaceholderAPI passes the
player being resolved, so the templates carry no `{player}` — the player queried is still the one named
by `/pi pd` or the report.

Three behaviours are easy to get wrong, so the plugin handles them explicitly:

- `%slimefun_researches_total_researches%` and `%slimefun_timings_lag%` are **server-wide** values,
  identical in every player's report. Their labels say so, so they are not read as personal data.
- Unlocked researches / percentage / XP levels spent / research title come from the player's
  Slimefun **profile**. While that profile is not loaded (common for offline players) Slimefun returns
  a "profile loading" notice instead of a number. Those rows therefore require a numeric value;
  anything non-numeric is dropped as unresolved, so the row is missing rather than wrong.
- `%slimefun_language%` only resolves for online players, so it is flagged online-only.

Where the data shows up:

- `/pi pd [player]` prints the resolved values in game (no argument = yourself).
- Monthly player reports get an extra section `## 附：插件数据（PlaceholderAPI，实时）` right before the
  closing footer. It is omitted entirely when nothing resolves (no `…-integrations.json` sidecar is written).

These numbers are the plugin's own **lifetime counters**, so they are *not* a replay of the monthly
JSONL and do not change when you run `/pi gen`. They are only resolved for players the server still has
cached and are never fetched with a blocking web lookup.

Adding other plugins:

```yaml
integrations:
  placeholderapi:
    enabled: true
    report-section: true
    papersdelight:
      enabled: true
    slimefun:
      enabled: true
    custom:
      - group: "SomePlugin"
        label: "Balance"
        placeholder: "%someplugin_balance_{player}%"
      - group: "SomePlugin"
        label: "Daily streak"
        placeholder: "%someplugin_streak_{player}%"
        online-only: true
      - group: "SomePlugin"
        label: "Ores mined"
        placeholder: "%someplugin_ores_{player}%"
        numeric: true
```

`{player}` is replaced with the player name (placeholders such as Slimefun's that receive the player
from PlaceholderAPI are written as-is); `online-only: true` resolves only while the player is online;
`numeric: true` requires a number, so notices and other text are dropped as unresolved; rows whose
placeholder is returned unchanged by PlaceholderAPI (plugin missing, or the placeholder does not
exist) are silently dropped.

## 11. License

MIT License, see `LICENSE`.

---

本插件由ai编写-deepseek-V4.1-flash留言
