======================================================================
PAGE 1: combatutils/wiki
======================================================================

# CombatUtils — Technical Reference

Paper 1.21.x plugin. Java 21+. Soft-depends on `WorldGuard` and `Citizens` (no crash if absent).

## Commands

Base command: `/combatutils` — aliases: `/cu`, `/combat`

| Command | Permission | Description |
|---|---|---|
| `/combatutils` | `combatutils.admin` | Shows current config summary |
| `/combatutils status` | `combatutils.admin` | Shows current config summary |
| `/combatutils status <player>` | `combatutils.admin` | Shows a player's active attacker-slot usage |
| `/combatutils reload` | `combatutils.admin` | Hot-reloads `config.yml` — no restart required |
| `/combatutils simulate <player> [extraBlockedHits]` | `combatutils.admin` | Fills a victim's attacker slots with fake UUIDs and forces blocked hits, to test the block/boss-bar/staff-alert pipeline without needing 3 real accounts |
| `/combatutils bounty set <player> <amount>` | `combatutils.bounty` | Places (or adds to) a bounty on a player |
| `/combatutils bounty list` | `combatutils.bounty` | Lists all active bounties, sorted highest first |
| `/combatutils bounty clear <player>` | `combatutils.admin` | Removes a player's bounty |
| `/combatutils top` | `combatutils.stats` | Shows the top-10 kill leaderboard with K/D/KDR |

## Permission Nodes

| Node | Default | Effect |
|---|---|---|
| `combatutils.admin` | `op` | Access to admin subcommands (reload, status, simulate, bounty clear) |
| `combatutils.notify` | `op` | Receives staff alerts: combat-log events, repeated blocked-hit spam, CPS flags |
| `combatutils.bypass.limit` | `false` | This player's attacks are never blocked by the max-attackers limit |
| `combatutils.exempt` | `false` | This player is never protected/tracked by the max-attackers limit |
| `combatutils.bypass.checks` | `false` | Bypasses all environment checks (creative/spectator, WorldGuard PVP flag, Citizens NPCs) and spawn-protection immunity |
| `combatutils.bypass.items` | `false` | Bypasses item cooldowns, blocked-in-combat items, per-fight item limits, and weapon wind-up delays |
| `combatutils.bypass.commands` | `false` | Bypasses escape-prevention command blocking while combat-tagged |
| `combatutils.bounty` | `true` | Allows placing/listing bounties |
| `combatutils.stats` | `true` | Allows viewing the `/combatutils top` leaderboard |

## Data Files (in `plugins/CombatUtils/`)

| File | Purpose |
|---|---|
| `config.yml` | All settings (see below) |
| `combatlog.yml` | Persisted list of players pending combat-log punishment across restarts |
| `bounties.yml` | Persisted active bounties |
| `combat-stats.yml` | Persisted per-player kill/death counts |

## Default `config.yml`

```yaml
# =========================================================
#  CombatUtils Configuration
# =========================================================

# =========================================================
#  Attacker Limit (anti-gank)
# =========================================================
# Limits how many distinct players can be simultaneously
# "engaged" in combat against a single victim. Once a victim
# already has max-attackers distinct players actively hitting
# them within combat-window-seconds, any further NEW attacker
# has their damage against that victim cancelled.

# The maximum number of distinct players allowed to deal damage
# to a single victim within the combat window below.
max-attackers: 3

# How long (in seconds) an attacker is considered "actively engaged"
# with a victim after their last successful hit. If an attacker doesn't
# hit the victim again within this window, they free up a slot.
combat-window-seconds: 10

# If true, blocked attacks are cancelled outright (the attacker's hit does
# nothing). If false, the hit still lands but is reduced by 'reduced-damage-multiplier'.
cancel-blocked-damage: true

# Only used when cancel-blocked-damage is false. 0.0 = no damage, 1.0 = full damage.
reduced-damage-multiplier: 0.0

# Send a message to a blocked attacker explaining why their hit didn't count.
notify-attacker: true

# Send a message to the victim when CombatUtils blocks an extra attacker on their behalf.
notify-victim: true

# Send an action bar warning to blocked attackers instead of/in addition to a chat message.
use-actionbar-for-attacker: true

# Worlds where the attacker limit is disabled entirely (exact world names).
disabled-worlds: []

# While a player already has max-attackers distinct attackers engaged on them,
# should they be prevented from hitting anyone who ISN'T already one of those
# attackers? Stops a "protected" player from picking fights with unrelated
# third parties while they're being ganked.
restrict-protected-counterattack: true

# =========================================================
#  Combat Tagging
# =========================================================
# Marks players as "in combat" after a landed hit so combat-logging
# (disconnecting to escape a fight) can be punished.
combat-tag:
  enabled: true
  duration-seconds: 15
  tag-attacker: true
  tag-victim: true
  # If a tagged player disconnects, kill them the next time they join and notify staff.
  punish-combat-log: true
  notify-staff: true
  # A live countdown boss bar shown to a player for as long as they're combat-tagged.
  timer-bossbar:
    enabled: true
    # RED, GREEN, BLUE, YELLOW, PINK, PURPLE, WHITE
    color: YELLOW
    # PROGRESS, NOTCHED_6, NOTCHED_10, NOTCHED_12, NOTCHED_20
    overlay: PROGRESS
    text: '&e&lIN COMBAT &7» &e%time%s remaining'

# =========================================================
#  Boss Bar
# =========================================================
# Shows a temporary boss bar on the victim while CombatUtils is actively
# blocking an extra attacker.
boss-bar:
  enabled: true
  duration-seconds: 4
  # RED, GREEN, BLUE, YELLOW, PINK, PURPLE, WHITE
  color: RED
  # PROGRESS, NOTCHED_6, NOTCHED_10, NOTCHED_12, NOTCHED_20
  overlay: PROGRESS
  text: '&c&lProtected! &7(%count%/%max% attackers)'

# =========================================================
#  Staff Alerts
# =========================================================
# No automatic punishment - just pings online staff (players with the
# permission below) when the same attacker keeps getting blocked from
# hitting the same victim, so staff can step in manually.
staff-alerts:
  enabled: true
  threshold: 5
  window-seconds: 15
  permission: combatutils.notify

# =========================================================
#  Environment Checks
# =========================================================
# Combat is skipped entirely (no tracking, no tagging, no blocking) when
# any of these conditions match, unless a party has combatutils.bypass.checks.
environment-checks:
  # Skip if either the attacker or the victim is in creative or spectator mode.
  creative-or-spectator:
    enabled: true
  # Skip if either party is a Citizens NPC (detected via the "NPC" metadata key).
  citizens-npc:
    enabled: true
  # Skip if WorldGuard's PVP flag denies combat at the victim's location.
  # Only takes effect if WorldGuard is actually installed.
  worldguard:
    enabled: true

# =========================================================
#  Item Restrictions
# =========================================================
item-restrictions:
  enabled: true

  # Per-item cooldowns - applies regardless of combat-tag status.
  cooldowns:
    enabled: true
    items:
      ENDER_PEARL: 15
      ENCHANTED_GOLDEN_APPLE: 60
      CHORUS_FRUIT: 5

  # Items that cannot be used at all while the player is combat-tagged.
  blocked-in-combat:
    enabled: true
    items:
      - CHORUS_FRUIT

  # Caps how many times an item can be used within a single combat session
  # (resets once the player is no longer combat-tagged).
  limited-per-fight:
    enabled: true
    items:
      TOTEM_OF_UNDYING: 1

  # Extra "wind-up"/reload delay after a heavy weapon is used, on top of
  # vanilla attack cooldown. Applies to both melee hits and (for tridents)
  # thrown-projectile hits.
  weapon-wait:
    enabled: true
    weapons:
      MACE: 1.5
      TRIDENT: 1.0

# =========================================================
#  Escape Prevention
# =========================================================
# Blocks configured commands while a player is combat-tagged, so they can't
# teleport away from a fight. Bypass with combatutils.bypass.commands.
escape-prevention:
  enabled: true
  # Command labels (without the leading /), not full syntax - covers aliases too if you list them.
  blocked-commands:
    - home
    - tpa
    - tpaccept
    - tpahere
    - warp
    - spawn
    - tp
    - teleport
    - rtp
    - back

# =========================================================
#  Spawn Protection
# =========================================================
# Temporary damage immunity after respawning. Ends early if the protected
# player chooses to attack someone.
spawn-protection:
  enabled: true
  duration-seconds: 10

# =========================================================
#  Old PvP Mode
# =========================================================
# Removes the 1.9+ attack-cooldown attribute in the listed worlds for
# classic instant-hit combat.
old-pvp:
  enabled: false
  worlds: []
  # High value effectively removes the attack-cooldown penalty.
  attack-speed: 1024.0

# =========================================================
#  Knockback
# =========================================================
# Scales vanilla PvP knockback by this multiplier. 1.0 = vanilla, unchanged.
knockback:
  enabled: false
  multiplier: 1.0

# =========================================================
#  Anti-Cheat (CPS check)
# =========================================================
# Flags (not punishes) players swinging suspiciously fast/consistently while
# in combat - staff get a heads-up, no automated action is taken.
anti-cheat:
  cps:
    enabled: true
    threshold: 20
    sustained-seconds: 3
    alert-cooldown-seconds: 30

# =========================================================
#  Killstreaks
# =========================================================
killstreaks:
  enabled: true
  milestones: [5, 10, 25, 50, 100]

# =========================================================
#  Bounties
# =========================================================
# payout-command/charge-command are run as console commands with %player%
# and %amount% placeholders, so you can wire this into whatever economy
# plugin you use (e.g. Vault-based /eco). Leave blank to skip.
bounty:
  enabled: true
  min-amount: 1
  payout-command: ''
  charge-command: ''

# =========================================================
#  Combat Stats
# =========================================================
combat-stats:
  enabled: true

# Messages support '&' colour codes and the placeholders:
#   %victim%      - the victim's name
#   %attacker%    - the attacker's name
#   %max%         - configured max-attackers
#   %window%      - configured combat-window-seconds
#   %item%        - item/weapon display name (item-restriction messages only)
#   %time%        - remaining seconds (item-restriction messages only)
messages:
  attacker-blocked: '&c&lCOMBAT &7» &c%victim% already has %max% attackers! Wait your turn.'
  protected-cannot-counter: '&c&lCOMBAT &7» &cYou''re being ganked - you can only fight back against players already attacking you!'
  victim-protected: '&a&lCOMBAT &7» &aYou are protected! An extra attacker (%attacker%) was blocked.'
  reload-success: '&a&lCOMBAT &7» &aConfiguration reloaded.'
  no-permission: '&c&lCOMBAT &7» &cYou do not have permission to do that.'
  status-header: '&e&lCOMBAT &7» &eCurrent settings:'
  combat-log-punished: '&c&lCOMBAT &7» &c%victim% combat logged and will be punished on rejoin.'
  combat-log-rejoin-punished: '&c&lCOMBAT &7» &cYou combat logged last session and have been punished.'
  staff-alert-spam: '&e&lCOMBAT &7» &e%attacker% keeps trying to hit %victim% while blocked.'
  item-cooldown: '&c&lCOMBAT &7» &cYou must wait &e%time%s &cbefore using %item% again.'
  item-blocked-combat: '&c&lCOMBAT &7» &cYou can''t use %item% while in combat!'
  item-limit-reached: '&c&lCOMBAT &7» &cYou''ve used the max amount of %item% for this fight!'
  weapon-wait: '&c&lCOMBAT &7» &c%item% is still winding up! (&e%time%s&c)'
  blocked-command: '&c&lCOMBAT &7» &cYou can''t use /%command% while in combat!'
  killstreak-announcement: '&6&l%player% &6is on a &e%streak% &6kill streak!'
  bounty-set: '&e&lBOUNTY &7» &e%player% placed a &6%amount% &ebounty on &6%victim% &e(total: &6%total%&e)!'
  bounty-claimed: '&e&lBOUNTY &7» &e%player% claimed the &6%amount% &ebounty on &6%victim%&e!'
  cps-alert: '&e&lCOMBAT &7» &e%player% is swinging at &6%cps% &eCPS - possible autoclicker/killaura.'
  combat-started: '&e&lCOMBAT &7» &eYou are now in combat for &6%time%s&e!'
  combat-ended: '&a&lCOMBAT &7» &aYou are no longer in combat.'
  spawn-protection-granted: '&a&lCOMBAT &7» &aYou are protected from damage for &e%time%s&a.'
  spawn-protection-ended: '&e&lCOMBAT &7» &eYour spawn protection has ended.'
  spawn-protection-forfeited: '&e&lCOMBAT &7» &eYour spawn protection ended because you attacked someone.'
  fight-start-item-warning: '&e&lCOMBAT &7» &eHeads up: you''re carrying &6%count% %item% &ebut can only use &6%limit% &ethis fight!'
  kill-feedback: '&a&lCOMBAT &7» &aYou killed &f%victim%&a! Current streak: &e%streak%'
  victim-streak-lost: '&c&lCOMBAT &7» &cYou lost your &e%streak% &ckill streak!'
  combat-log-death-broadcast: '&c&lCOMBAT &7» &c%player% died from combat logging!'
```

======================================================================
PAGE 2: combatutils/learn
======================================================================

# CombatUtils — Setup Guide

## Quick-Start Walkthrough (under 2 minutes)

1. Drop `CombatUtils-1.0.0.jar` into your server's `plugins/` folder.
2. Restart the server (a `/reload` is not sufficient for a fresh plugin install — Paper needs a real restart to register the jar).
3. Confirm it loaded — check console for:
   ```
   [CombatUtils] CombatUtils enabled - max 3 attacker(s) per victim within 10s. WorldGuard hook: <active/not present>
   ```
4. Open `plugins/CombatUtils/config.yml`. The defaults are sane for most servers — you only *need* to change:
   - `max-attackers` — how many people can gang up on one victim before it's blocked
   - `combat-window-seconds` — how long an attacker stays "engaged" after their last hit
5. Run `/combatutils reload` in-game or console after any config edit — **no restart needed** for config changes.
6. Test it without needing extra accounts:
   ```
   /combatutils simulate <yourIGN>
   ```
   This fakes enough attackers to trigger a block, so you can see the boss bar, chat messages, and staff alert fire immediately.
7. Done. Combat tagging, spawn protection, and escape-prevention are already active with sane defaults — nothing else to configure unless you want to.

## Turning Off Features You Don't Want

Every system in this plugin has its own `enabled: true/false` toggle — you don't need to remove config sections, just flip the flag and `/combatutils reload`:

- `combat-tag.enabled: false` — disables tagging, combat-log punishment, and the timer boss bar entirely
- `item-restrictions.enabled: false` — disables cooldowns, blocked items, and per-fight limits as a whole (or toggle the three sub-sections independently)
- `old-pvp.enabled: false` — leave off unless you specifically want pre-1.9 instant-hit combat
- `knockback.enabled: false` — leave off unless you want a custom knockback multiplier

## Permission Setup for Staff

Give your staff team `combatutils.notify` (default `op`, so console/ops already have it). This is what gates:
- Combat-log alerts
- Repeated blocked-hit spam alerts
- CPS/autoclicker flags

Give trusted testers `combatutils.bypass.limit` + `combatutils.bypass.checks` if they need to test combat mechanics without being gank-limited or environment-restricted.

## Critical Pitfalls & Performance Notes

> **CPS checking runs a scheduled task every second, but only evaluates players who are currently combat-tagged.** Idle/non-PvP players cost zero overhead from this system. If you have a very high-population PvP-heavy server and want to reduce tick overhead further, set `anti-cheat.cps.enabled: false`.

> **The attacker-limit math requires `max-attackers + 1` distinct real players to ever trigger a block.** If you're testing with only 2-3 staff accounts, you will not see the block behavior organically — use `/combatutils simulate <player>` instead of assuming it's broken.

> **`escape-prevention.blocked-commands` matches on the command *label only* (the word right after `/`), not full command syntax, and it strips any plugin-namespace prefix (`plugin:command`).** If your teleport plugin uses an unusual command name, add that exact label to the list — aliases you don't list will NOT be blocked.

> **Old-PvP mode directly overwrites the `ATTACK_SPEED` attribute base value** for every player each time they join or change into a listed world. If another plugin (e.g. a custom combat plugin) also modifies this attribute, expect a conflict — last write wins, and there's no attribute-modifier stacking safety here. Don't run two plugins that touch attack speed in the same world.

> **`bounties.yml` and `combat-stats.yml` persist indefinitely and are never pruned automatically.** On a server with thousands of unique players over time, expect these files to grow. There's currently no automatic trim/rotation — manually clear old entries if file size becomes a concern.

> **The knockback multiplier hooks a Paper-deprecated event (`EntityKnockbackByEntityEvent`).** It still functions correctly and is the only event that exposes the actual attacking entity for PvP-only filtering, but expect a one-line deprecation warning in your console on startup. This is expected and not a bug.

> **WorldGuard and Citizens are soft-dependencies.** If they're not installed, those specific checks silently do nothing — the plugin will not error or fail to start. You'll see `WorldGuard hook: not present` in the enable log line if it's not detected.

======================================================================
PAGE 3: combatutils/license
======================================================================

# CombatUtils — End-User License Agreement (EULA)

**Effective for all versions of "CombatUtils" ("the Plugin") distributed under the MuffDev brand ("MuffDev", "we", "us").**

By downloading, installing, or using the Plugin, you ("the Licensee") agree to the terms below. If you do not agree, do not install or use the Plugin.

## 1. Grant of License

MuffDev grants the Licensee a non-exclusive, non-transferable license to install and run the Plugin on server infrastructure owned or operated by the Licensee, including commercial and monetized Minecraft servers, subject to the restrictions in this Agreement.

## 2. Commercial Server Use

The Licensee may use the Plugin on any server, including servers that:
- Accept donations or sell in-game perks, ranks, or cosmetics
- Operate as part of a monetized network
- Are used for paid consulting, hosting, or managed-service offerings to third parties

Commercial *use* of the Plugin on your own server(s) is permitted. Commercial *redistribution* of the Plugin itself is not (see Section 4).

## 3. Permitted Internal Decompilation

The Licensee may decompile, disassemble, or otherwise inspect the compiled Plugin **solely for personal, internal, and educational purposes**, including:
- Understanding how a feature works to configure it correctly
- Security auditing on infrastructure the Licensee controls
- Personal learning and study

Decompiled or disassembled code, in whole or in part, **may not** be:
- Repackaged, republished, or redistributed in any form
- Used as the basis for a competing or derivative plugin offered to any third party, free or paid
- Used to remove, bypass, or circumvent any licensing, update, or attribution mechanism

## 4. Prohibited Redistribution & Resale

The Licensee may **not**, under any circumstance:
- Redistribute the Plugin's compiled `.jar`, source code, or any derivative of either, whether modified or unmodified, to any third party
- Resell, sublicense, rent, lease, or otherwise transfer the Plugin or access to it for consideration
- Upload the Plugin to any other marketplace, storefront, repository, or distribution platform without prior written consent from MuffDev
- Claim authorship or ownership of the Plugin or any substantial portion of its code

All rights not expressly granted in this Agreement are reserved by MuffDev.

## 5. No Warranty

The Plugin is provided **"AS IS"**, without warranty of any kind, express or implied, including but not limited to warranties of merchantability, fitness for a particular purpose, and non-infringement.

## 6. Limitation of Liability & Data Corruption Waiver

To the maximum extent permitted by law, MuffDev shall not be liable for any direct, indirect, incidental, special, consequential, or exemplary damages arising from the use or inability to use the Plugin, including but not limited to:
- Loss or corruption of world data, player data, or server configuration files
- Server downtime, crashes, or performance degradation
- Loss of revenue, players, or business arising from Plugin behavior or misconfiguration
- Data loss resulting from conflicts with other plugins, corrupted YAML files, or improper server shutdown

The Licensee assumes full responsibility for maintaining regular backups of their server prior to installing, updating, or configuring the Plugin.

## 7. Termination

This license terminates automatically if the Licensee breaches any term of this Agreement. Upon termination, the Licensee must cease all use of the Plugin and destroy all copies in their possession.

## 8. Enforcement

If MuffDev becomes aware of a breach of this Agreement, MuffDev will make a reasonable attempt to contact the Licensee through any available means (including but not limited to email, Discord, in-game contact, or any other identifiable point of contact) to request voluntary compliance before pursuing further action.

If the Licensee does not respond or refuses to comply, MuffDev reserves the right to, without further notice:
- Contact the Licensee's server host, hosting provider, or platform operator to report the violation and request removal of the Plugin
- File a DMCA takedown or equivalent notice with any platform, host, or service distributing or running the infringing copy
- Pursue any other remedy available under this Agreement or applicable law

Attempting to contact the Licensee is a courtesy, not an obligation, and does not waive any of MuffDev's rights under this Agreement.

## 9. Changes to This Agreement

MuffDev reserves the right to update this Agreement at any time. Continued use of the Plugin after changes are published constitutes acceptance of the revised terms.

---

*Questions about this license? Contact MuffDev through the official support channels listed on the plugin's storefront page.*
