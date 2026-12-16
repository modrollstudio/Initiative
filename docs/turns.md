# Initiative & turn order

All values come from [config](config.md); the whole system is behind the `turns.enabled` flag — off leaves
plain encounter bubbles.

## Initiative roll

When a participant joins an encounter (at formation or as a late joiner) it rolls initiative
through Critfall's `RollService`:

```
initiative = 1d20 + bonus
bonus      = floor(movementSpeed × initiative_bonus_per_speed), clamped to [0, initiative_max_bonus]
```

`movementSpeed` is the entity's movement-speed attribute, mirroring Critfall's derivation
philosophy (plausible tabletop stats from vanilla attributes). At the default scale of 20 a
player (speed 0.1) gets +2 and a zombie (speed 0.23) gets +4. With
[Checks installed](actions.md#with-checks-installed) and `checks.enabled` on, the bonus is the
participant's Dexterity modifier instead, which can be negative. The result is stored on the
encounter as an initiative entry (participant, total, bonus).

### Surprise

A mob a mod lets spring an ambush ([`MobTurns.ambush`](api.md#mob-turns)) starts the fight hidden,
and everyone on the other side who joins as the fight forms is surprised: they roll initiative as
`2d20kl1`, keeping the lower die, and the roll shows both dice. As in SRD 5.2 that is all surprise
does; nobody loses a turn. With [Checks](actions.md#with-checks-installed), a participant whose
passive Perception meets the ambusher's Stealth total saw it coming and rolls normally. Anyone who
joins later rolls normally too. `encounters.surprise` off: everyone rolls one d20.

## Turn order and tie-breaking

Participants are sorted by initiative total, descending. Ties break by:

1. higher bonus first (the faster combatant wins the tie),
2. then join order — the earlier joiner acts first.

A late joiner is inserted at its sorted position. While the order is still forming (participants
joining in the trigger tick, before the machine has advanced), the first turn simply belongs to
the highest roll so far. Once turns are running, the acting participant keeps its turn; a late
joiner whose slot in the current round has already passed first acts next round.

## Turn state machine

Each encounter runs one state machine: round 1 starts with the highest initiative, `endTurn`
advances to the next participant, and a full pass over the order starts the next round. Turns also
end on their own after a timeout, and **the timeout depends on who is acting**:

- a **player** gets `turn_timeout_ticks` (default 600 = 30 seconds). The turn ends by
  clicking End Turn, so the clock only ever catches somebody who is not deciding at all: a decisive
  player never sees it run out, and an indecisive one gets room to think;
- a **mob** gets `mob_turn_timeout_ticks` (default 120 = 6 seconds). A mob that has an action to take
  spends it and ends its turn immediately (`mob_end_turn_when_spent`), so this timeout only ever
  covers a mob that *cannot* act — nothing in reach, no path — and there is no reason to make the
  table wait a player's length for that.

While another mod holds the fight for a hit on its way (`Turns.holdUntil`, such as a spell's bolt),
the clock stops and the turn can't end, so the hit lands on the turn that made it; see
[the API](api.md#holding-the-fight-for-a-hit).

The countdown the clients display is read off the same rule, so the timer that fires and the timer
on screen are always the same number. Removing a participant (death, fleeing, unload — the encounter's exit
paths):

- before the acting participant: the order shrinks, the turn is unaffected;
- the acting participant itself: its turn ends immediately and the next participant acts,
  wrapping into the next round when it was last in the order;
- after the acting participant: the order shrinks, the turn is unaffected.

A **player who disconnects** is removed by the same path, immediately rather than a tick later, so
their turn passes on and nothing of theirs is left behind — see [multiplayer](multiplayer.md).

Encounter end tears the turn state down with the encounter.

## Rider and mount

A mob rider steers through its mount: its navigation and move control are the mount's, and they only
move while both are awake. So a mounted pair, such as a spider jockey, acts as one: the mount's entry
moves to just after its rider's, at the rider's initiative, and is passed over without a word. On the
rider's turn both are thawed and move once, at the mount's speed, measured against the mount's
movement budget. Each takes its own action: the rider attacks, and the mount bites if it can. Moving
away from someone is provoked by the mount. The turn ends when both are done; a mount on
Initiative's own turn is done once its rider is, since it can't move by itself.

When the pair splits (one dies, the rider dismounts), the mount takes its own turns again from the
next round. This applies to any mount steered by a mob rider in the same fight, from any mod.
`turns.mounts_act_with_riders` off gives the pair separate turns, on which neither can move, as
before 0.3.0.

## AI freeze

While `freeze_enabled` is on, every mob participant that is not the acting one is **frozen**: its
AI step (`Mob.serverAiStep` — goal selectors, brains, navigation, move/look/jump controls) is
cancelled and its movement inputs cleared, so it makes no decisions and does not move under its
own power. It uses no item either: a witch drinks nothing, and a potion or crossbow a mob was
already using waits, unfinished, for its turn. A creeper's fuse stops where it is and burns on from
there on the creeper's turn. Everything else in its tick runs normally — gravity,
age and despawn timers, damage, and status effects, which keep to the turns while
[effects in rounds](#effects-in-rounds) is on. A frozen mob is fully targetable and damageable; it
just doesn't act (and won't retaliate until its turn).

When the turn state makes it an entity's turn, it thaws (with its mount, for a
[mounted pair](#rider-and-mount)) — and what that turn allows is governed by the
[action economy](actions.md): the acting mob attacks through Critfall's API, moves under a
budget, and freezes in place once the budget is gone. Players are never frozen: you cannot freeze
player input like mob AI, so a player off its turn is held by the separate rule below.

Freeze state lives in a transient server-side set keyed by UUID — never on the entity — so no
crash or restart can leave a mob permanently frozen. Every encounter exit path (death, fleeing,
unload, dimension change, encounter end, level unload, server stop) thaws, and the per-tick
reconciliation against the turn state self-heals within one tick if anything slips.

### Excluding entity types

The escape hatch for any entity that misbehaves when its AI is suppressed — no code change
needed, mirroring Critfall's exempt tags:

- datapack: add the type to the `#initiative:no_freeze` entity type tag
  (see [examples/no_freeze.json](examples/no_freeze.json)), or
- config: list the id in `turns.no_freeze_types`.

An excluded entity still rolls initiative and holds a slot in the turn order, but it is never
frozen — it keeps acting in real time on everyone else's turns.

### Acting-entity marker

`acting_marker_enabled` shows a small green particle above whichever entity's turn it is, so
freeze/thaw can be eyeballed in playtests. It is deliberately cheap and debug-grade; the
turn-order HUD below is the real presentation.

## Effects in rounds

While `effects_in_rounds` is on, a participant's status effects keep to the turns instead of the
clock. Between its turns they stand still: a poison does not hurt it, and no time comes off any
effect. As each of its turns starts, its effects pass one round at once. Every effect lands once,
however often it would in real time, so a poison deals its damage once a round and regeneration
heals once. Then `effect_round_ticks` (default 120, six seconds) come off each duration, and an
effect with less than that left ends there. A mount that acts on its rider's turn passes its round
with the rider.

Vanilla's stronger poison, wither and regeneration differ only in landing more often, so in a fight
every level lands the same. Outside a fight, and for anyone not in it, effects run in real time as
always, and a participant that leaves the fight goes back to real time with what it had left.

## Holding players off-turn

While `restrict_players_off_turn` is on, a player who is a participant in a running encounter but
whose turn it is **not** cannot act on the world: it may not walk, teleport, break or place a
block, use an item, or interact with a block or an entity. One use is allowed: loading a
crossbow. Loading is readying, not acting, so a crossbow loaded during someone else's turn is ready
to fire on yours; firing it still waits. A bow or trident still drawn when your turn passes is
lowered, so it can't be released off turn. A player thrown by a mob's action
(`ActionContext.launch`, see the [API](api.md#actioncontext)) flies where it was thrown and is held
where it lands. A refused use resends your inventory, so your client does
not keep showing a crossbow as fired or loaded when the server refused it. Attacking was already refused by the action economy.
This is what the action UI already shows — the bar greys out off-turn — made true of the world
as well. On the player's own turn everything works normally, movement inside the budget included.

A player is not an AI to switch off, so the hold is two halves:

- a **root**: a transient `-100%` movement-speed modifier. The client obeys the attribute itself,
  so the player simply cannot accelerate — nothing has to fight the movement packets it sends, and
  there is no rubberbanding. Vanilla also scales the field of view by movement speed, which would
  zoom a held player's camera all the way in, so while the root is on, both loaders pin the
  field-of-view modifier to its neutral value: you keep the view of a player standing still
  (NeoForge through `ComputeFovModifierEvent`, Fabric through a client mixin, since it has no such
  event);
- a **pull-back**: the server remembers where the hold started and undoes any horizontal drift on
  the next tick, which catches jump momentum, ice, knockback from a mod, creative flight and
  anything else the attribute alone does not cover. Vertical movement stays free, so a held player
  still falls — except in a fluid, where "free" would mean sinking or bobbing for as long as the
  hold lasts, so a player standing in water or lava is held at its height as well. The anchor
  follows a falling player down, so one that drops into water is held at the surface it entered
  rather than pulled back up to where the hold began.

Two rules are deliberately narrow. **Only participants** are held: a player who is not in the
encounter walks past a fight untouched. And **only the world** is refused — the turn UI, chat and
the action bar keep working, because waiting for your turn should not mean waiting in silence.

Like the freeze, the hold is transient server state: an anchor in a UUID-keyed map and a modifier
that is never written to the player's saved data, so no crash or restart can leave anyone rooted.
The anchor is the single record of a held player, so a release can never drop one half and keep the
other. Every exit path releases — the turn arriving, the encounter ending, death, disconnect,
leaving the bubble, level unload, server stop — and the per-tick reconciliation against the turn
state heals within one tick if anything slips, including the toggle being switched off mid-fight.

## Turn-order HUD

While `hud.enabled` is on, every player participant sees an initiative bar at the top of the
screen, under any boss bars: one cell per participant (type icon + name) in turn order, with the current actor
highlighted. A big encounter wraps onto further rows rather than running off the screen edges, and
a name too long for its cell is cut short — the bar stays readable and centered at any party size. Players show their skin face, mobs their spawn-egg icon, and anything unresolved
falls back to name only. Dead or fled participants disappear from the bar; survivors keep their
relative order and the highlight follows the turn. A mob hidden from the players (one that
[joined hidden or sprang an ambush](api.md#hidden-mobs-joinshidden-ambush-hidden)) is left off the
bar until it is found, and on its turn nobody is highlighted. Its acting marker isn't shown either.

The acting participant's cell also carries the **turn countdown**, so a player waiting for
their slot reads both whose turn it is and how long is left.

The bar hides while another screen, such as the inventory, is open. See [where the HUD sits](ui.md#where-it-sits).

The bar is a read-only reflection of server state. Snapshots are built and diffed at the same
per-tick reconcile point that drives the freeze, and are only sent when something changed —
encounter start, turn advance, join, leave, encounter end (which clears the bar), and the countdown
ticking over a second. A player who leaves the encounter has their own bar cleared; disconnecting
clears it client-side.

## Scope

Every encounter uses one simple initiative order, players and mobs interleaved; side-based
simultaneous player turns are not built. What changes with several humans in one encounter — the
shared clock, disconnects, sides — is in [multiplayer](multiplayer.md). The action economy (movement
budgets, the Attack action, turn-end rules) is documented in [actions](actions.md).
