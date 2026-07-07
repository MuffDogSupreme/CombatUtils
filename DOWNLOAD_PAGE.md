# Download CombatUtils

> ### Current Stable Version: v1.0.2
> *Compatible with Paper 1.21.x (Java 21+)*

To install the plugin, download the compiled binary below and drop it directly into your server's `plugins/` directory. Requires a server restart on first install.

<a href="/files/CombatUtils-1.0.2-Release.jar" class="v-btn v-btn--is-elevated v-btn--has-bg theme--dark v-size--large success" style="text-decoration: none; color: white; display: inline-flex; align-items: center; padding: 0 24px; height: 48px; border-radius: 4px; font-weight: bold; font-size: 15px; box-shadow: 0 3px 1px -2px rgba(0,0,0,.2),0 2px 2px 0 rgba(0,0,0,.14),0 1px 5px 0 rgba(0,0,0,.12);">
    <span class="v-btn__content">📥 Download CombatUtils v1.0.2</span>
</a>

---

### Changelog v1.0.2
* Fixed a crash on player join (`NoSuchFieldError` on `Attribute.ATTACK_SPEED`) on Paper builds where the attack-speed attribute is still named `GENERIC_ATTACK_SPEED` (pre-1.21.3-ish servers). The old-PvP attribute is now resolved at runtime with a legacy-name fallback instead of a hard compile-time reference, so it degrades gracefully instead of crashing on older 1.21.x builds.

### Changelog v1.0.1
* Added a live "IN COMBAT" countdown boss bar, shown separately from the attacker-limit "Protected!" bar, that stops automatically on death.
* Chat feedback now fires on every kill (streak count included), not just at milestone thresholds — victims are also told if they lost a streak.
* Spawn protection is no longer silent: players are told when it's granted, when it naturally expires, and when it's forfeited early from attacking someone.
* New fight-start warning: if a player enters combat carrying more of a per-fight-limited item (e.g. extra totems) than they're allowed to use, they're told immediately instead of finding out mid-fight.
* Item cooldown / blocked-in-combat / per-fight-limit messages are now sent to chat in addition to the action bar.
* Combat-log punishment now broadcasts publicly ("X died from combat logging!") instead of only messaging the punished player privately.
* `/combatutils status` now displays the configured spawn-protection duration.

### Changelog v1.0.0
* Initial release: attacker-limiting anti-gank system with configurable max-attackers and engagement window.
* Combat tagging with combat-log punishment and staff alerts.
* Environment-aware PvP checks: creative/spectator skip, Citizens NPC skip, optional WorldGuard PVP-flag integration.
* Item restriction suite: per-item cooldowns, items blocked entirely in combat, and per-fight use limits.
* Weapon wind-up delays for maces and tridents on top of vanilla attack cooldown.
* Escape-prevention command blocking and spawn-protection immunity.
* Killstreaks, bounty system, and persistent kill/death/KDR leaderboard via `/combatutils top`.
* Optional old-PvP attack-speed mode and configurable knockback multiplier.
* CPS-based autoclicker/killaura flagging for staff (alerts only, no auto-punish).
* `/combatutils reload` for instant config changes with no server restart required.
