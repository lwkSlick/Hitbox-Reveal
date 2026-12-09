# Hitbox Reveal

A client-side Fabric mod for Minecraft 1.21.11 that reveals a player's hitbox when your hit lands.

- Timed reveal with fade, pulse, gradients and corner-only outlines
- Reveal-all and solo auto-reveal modes
- Friends list
- Hitboxes for projectiles and other entities (pearls, arrows, wind charges, TNT, end crystals and more), plus optional mob boxes
- PvP cues on revealed boxes: hit flash, combos, reach, cooldown, crit and knockback ready, shields, totems and more (all off by default)
- Themes, line styles, distance fade, reveal animations, colorblind-safe and high-contrast presets, streamer mode

Players hidden by invisibility or spectator mode are never revealed.

Requires Fabric API. Mod Menu is optional: it adds a settings button to the mod list. Two keys: G turns the mod on and off, H opens the quick menu (with a link to all settings). Works with Sodium, Iris and VulkanMod.

## For server owners

A server can turn features off for its players. Send one custom payload on the channel `hitboxreveal:limits` after the player joins. The payload is a VarInt of flags. Values under 128 are one plain byte.

| Bit | Turns off |
| --- | --- |
| 1 | Reveal all |
| 2 | Solo auto-reveal |
| 4 | PvP cues |
| 8 | Entity and mob boxes |
| 16 | The whole mod |

For example, send byte `3` to allow only reveals on hit. Limits last until the player leaves, and the settings screen shows "Limited by this server" next to each limited option.

[Modrinth](https://modrinth.com/mod/hitbox-reveal) · MIT License
