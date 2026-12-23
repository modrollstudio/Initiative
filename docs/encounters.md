# Encounters

All values come from [config](config.md).

## Lifecycle

- **Trigger** — a player attacks a hostile (`Enemy`) or a hostile attacks a player (each
  direction is a config flag). The encounter's center is fixed at the victim's position at
  trigger time. PvP does not trigger an encounter.
  Detection subscribes to Critfall's `CritfallEvents.onCombatInteraction`, which fires before
  all of Critfall's own gating — a swing Critfall resolves as a miss, fumble, or cancelled hit
  still starts an encounter. It never fires for `RollService.performAttack` damage, so attacks
  Initiative itself drives through the API cannot re-trigger detection.
- **Provoked neutrals** — a mob that is not an `Enemy` starts an encounter the moment it turns
  hostile toward a player. See [the rule](#when-a-neutral-mob-counts-as-hostile) below.
- **Initial pull** — every living `Enemy` within `trigger_radius` of the center that can
  [see a participant](#who-gets-pulled-in) joins, and so does every player there who can: the whole
  party rolls initiative, not just whoever struck first.
- **Late join** — each tick, living `Enemy` entities inside `trigger_radius` that are not in an
  encounter and can see a participant join, as do neutral mobs inside it that are hostile toward a
  player participant — an already-angry wolf that walks into the bubble joins, the sheep beside it
  does not. A player who walks into the bubble joins the same way once they can see a participant,
  rolling initiative into the running order. Spectator and creative players are never pulled in by
  the radius; attacking or being attacked still brings a player in from anywhere. With
  `pull_nearby_players` off, that is the only way a player joins. An entity belongs to **exactly
  one** encounter: one already fighting elsewhere is never pulled into a second, and encounters
  never merge.
- **Leave** — each tick a participant is dropped when it is dead, gone from the level
  (unloaded, dimension change), or farther than `leave_radius` from the center — except an
  [attacker that fought its way in](#attacking-into-a-fight-from-outside) and is still at it. A former neutral is
  dropped as well once it is no longer hostile toward any player in the encounter — anger that runs
  out is a leave path like fleeing the bubble, and it takes the same exit. That one exit stands down
  while a player is **hidden**: concealment is what took the mob's target away, not the mob
  calming down (see [Hide](actions.md#hidden-also-hides-you-from-mob-ai)). A player who
  disconnects is dropped at once rather than a tick later; see [multiplayer](multiplayer.md). So is a
  player who changes dimension, by any route — a command, a portal, another mod's travel — through the
  same exit: their turn passes on and their client's turn strip and bar clear at once. A mob that
  changes dimension, or a player who dies and respawns elsewhere, is dropped by the next tick's sweep.
- **Joining a fight from outside** — a player who attacks a participant, or is attacked by one,
  joins that participant's fight from anywhere, even when the participant would not start a fight
  on its own: a neutral iron golem another player provoked is frozen off its turn and can never turn
  on a newcomer, so the newcomer's own hit is what brings them in. Any attacker from outside — mob
  or player, melee or ranged — joins on its first hit, and that hit is its turn's attack: rolled
  through Critfall, so it can miss. See [below](#attacking-into-a-fight-from-outside). The hit that
  starts a fight is different: it lands as plain vanilla damage.
- **End** — an encounter ends when it no longer has both a player participant and a hostile
  participant, or when every player in it is [hidden](actions.md#hidden-also-hides-you-from-mob-ai)
  (`end_when_all_hidden`): its mobs lose track of the hiders. Level unload and server stop end all
  affected encounters immediately.

## Allies

A tamed animal, such as a wolf, fights on its owner's side. Once it is after a hostile in its owner's fight and inside
`trigger_radius`, it joins without a roll: its turn comes right after its owner's, several allies one after the other.
Like any mob it is frozen off its turn, and a hit it lands before it has joined is dropped and brings it in. On its
turn it goes for its target, or the nearest hostile it can see. An animal that is after nobody, such as a cat or a
sitting wolf, stays out.

An ally leaves when it dies or is gone, when it is past `leave_radius`, or when its owner leaves. It never keeps a
fight going: with no player left the fight ends. Creatures vanilla can't tame join the same way once
[a mod names their owner](api.md#since-037). `allies_join` turns all of it off.

## Who gets pulled in

Standing inside `trigger_radius` is not enough on its own: a hostile mob, or a player
[`pull_nearby_players`](config.md#encounters) would bring in, is pulled in only while it has line of
sight to a participant — any participant, player or mob. The check is vanilla's own, the eye-to-eye
raycast mobs use to see you (`LivingEntity.hasLineOfSight`): any block with a collision shape stops
it, glass included, while blocks you walk through — grass, flowers, water — do not, and nothing past
128 blocks counts. It runs at the initial pull and again every tick for late joins, so a mob or a
friend in the next room stays out until a door opens or they come round the corner, and joins on
the tick they do. Initiative calls the raycast directly rather than through a mob's cached
`Sensing`, which refreshes only on an AI step that frozen and no-AI mobs never take.

Sight gates the radius pull only. A mob that **attacks** a participant, melee or ranged, joins
whatever stands between them, and so does a neutral mob that
[turns hostile](#when-a-neutral-mob-counts-as-hostile) toward one — whether it starts the fight or
walks into the bubble already angry. A player who attacks or is attacked by a participant joins
from anywhere, as before.

Set `require_line_of_sight` to `false` to go back to the radius-only pull, walls and all.

### Keeping a mob out of encounters

A mob that has no AI and is invulnerable, such as one another mod poses in a scene, never joins. It can once either ends.

### Keeping an entity type out of encounters

Entity types in the `#initiative:never_joins` tag never join an encounter by any path — not by
being pulled in, not by attacking a participant, not by turning hostile. The attack itself still
lands in real time; the mob simply stays outside the turn order. Initiative ships the tag empty for
datapacks and other mods to fill (see [examples/never_joins.json](examples/never_joins.json)):

```json
{
  "replace": false,
  "values": ["minecraft:silverfish", "somemod:dungeon_wisp"]
}
```

Place it at `data/initiative/tags/entity_type/never_joins.json` in a datapack. A player that
attacks a tagged mob starts no encounter either, since that mob is the only hostile in the
exchange.

## When a neutral mob counts as hostile

`Enemy` marks the mobs that are always hostile. Everything else — pandas, wolves, bees, iron
golems, llamas, cows — is neutral until something makes it fight, so Initiative reads that
transition rather than the hit that caused it. Hitting a mob is not the trigger; the mob deciding
to fight back is. Farming a cow therefore stays real-time forever: a cow has no target selector and
no anger, so it never becomes hostile toward anybody.

A neutral mob is hostile toward a player when **either** holds:

| Signal | Read from | Covers |
|---|---|---|
| Its attack target is that player | `Mob.getTarget()` | Every target-acquisition mob: a panda or llama fighting back, an iron golem defending its village, a provoked wolf, anything with a hurt-by-target goal — modded mobs included, since they all end up in `Mob.setTarget`. |
| It is angry at that player | `NeutralMob.isAngryAt(player)` | Persistent anger, which outlives the target field: wolves, bees, polar bears. Also the `universalAnger` game rule. |

The target alone would be enough to start a fight but not to stay in one: goals drop and re-pick
their target, and a mob that left the encounter on one of those ticks would flip in and out every
round. Reading anger as well holds an angry mob in place until the anger itself ends.
`isAngryAt` is vanilla's own answer, so a mob that cannot attack you (peaceful difficulty, an owner
its pet will not turn on) does not count as hostile toward you.

The transition is reported from `Mob.setTarget` — NeoForge's `LivingChangeTargetEvent`
(`MOB_TARGET` only) and, since Fabric has no such event, a `HEAD` inject with the same reach. The
report only queues the mob; the encounter forms on the next encounter tick, which reads the target
that was actually set. As with an always-hostile mob, the provoking hit itself resolves in real
time before any of this — what turns turn-based is everything after it.

Once in, a former neutral is an ordinary hostile participant: initiative roll, AI freeze off-turn,
driven d20 on its turn, `CombatSuppression`. There is no special case for it anywhere else.

Inside an encounter the attack gate has to make room for this: a swing at a neutral mob that no
encounter owns is left to vanilla rather than refused, because the swing is what provokes it. See
[the Attack action](actions.md#the-attack-action).

Set `trigger_on_provoked_neutral` to `false` to switch the whole path off — encounters then form
from `Enemy` mobs alone, exactly as they did before, within a tick of the flag changing.

## Attacking into a fight from outside

The attack is what makes an outsider a participant, not where it stands: a melee hit, an arrow, a
trident or any other attack that reaches a participant pulls its attacker into that participant's
encounter, however far outside `trigger_radius` it was standing — a mob or a player, by the same
path. That follows from triggering on Critfall's combat interaction (an arrow's owner is the attacker
it reports), and the join happens inside that very hit, so a second real-time hit never comes.

**The attack is its turn.** Joining by attacking someone already in the fight spends the attacker's
turn for the current round, and the hit is rolled as that turn's attack instead of landing as plain
damage: a swing as the [Attack action](actions.md#the-attack-action) rolls one, an arrow or trident as a
turn's [ranged attack](actions.md#ranged-attacks) lands — an attack roll against the target's AC with
the usual advantage, disadvantage and cover, Critfall's damage dice on a hit, nothing on a miss, and
the dice shown to the table. The roll replaces the vanilla hit, so the hit can miss. Initiative only
rolls a swing or an arrow: any other way into a fight (a creeper's blast, a spell, a snowball, or an
arrow while `actions.ranged_attacks` is off) still joins and costs the turn, and lands as it is. If its place in the initiative order is still to come this round, the
order passes over it once and every player in the fight is told on the action bar that it already
acted; if its place has already gone by, there is nothing to skip. From the next round on it takes
its turns like anyone else. A hit in the very tick a fight forms — two players focusing the same mob —
is part of the fight starting, not an attack from outside it: it costs no turn and lands as plain
damage, like the hit that formed the fight.

**It stays in.** An attacker used to be dropped by the leave sweep on the very tick its hit joined it
whenever it stood past `leave_radius` — a skeleton plinking from thirty blocks, or a zombie that came
at a player near the edge of the bubble — so its next hit landed in real time and joined it all over
again. So the fight remembers who attacked their way in, and a participant marked that way is exempt
from the distance leave path while it is still in the fight: a mob while it is still hostile toward a
player in the encounter, read exactly the way the
[neutral leave path](#when-a-neutral-mob-counts-as-hostile) reads it, concealment stand-down
included; a player while a hostile participant is within `actions.ranged_long_range_blocks` of them.
A hostile that shoots in from outside the bubble is marked the same way, and so are both ends of an attack that
starts a fight from past `leave_radius`: the fight is centred on the victim, so a player who shot from thirty
blocks would be swept out the tick it formed, and the mob it hit partway through coming at them. Losing its target (or, for a
player, every hostile moving out of range) hands it straight back to the leave radius, as does turning
`hold_ranged_attackers` off, within a tick either way. Death, unloading and dimension change are
untouched exits.

Both ends of the attack have to be in the same fight: a shot into somebody else's encounter, or one
the one-encounter guard turned away, marks nobody. An arrow with no living shooter behind it — a
dispenser's, or one whose owner died in flight — has no attacker for Critfall to report and so
changes nothing. PvP is excluded here as everywhere else: a player's arrow into another
player forms no hostile participant.

Once in, a shooter is an ordinary participant: initiative roll, freeze off-turn, suppression,
and its shots off its turn refused like every other out-of-turn act. On its own turn it fires one
[ranged attack](actions.md#ranged-attacks), rolled by Critfall, as soon as its target is within long
range and in sight.

## Critfall handoff

Every participant gets Critfall's `CombatSuppression` flag on join (`RollService.suppress`), so
Critfall's automatic real-time d20 pipeline stands down for it. The flag is released on every
exit path listed above. Membership is tracked by UUID, so flags are released even when the
entity object is already gone — no leaked flags.

## Combat behavior inside the bubble

Critfall stands down for suppressed entities. With the [action economy](actions.md) on, attacks
happen on turns and Initiative drives their rolls through Critfall; vanilla damage between
participants is canceled. With `turns.enabled` or `actions.enabled` off, attacks between them
resolve as plain vanilla damage.
