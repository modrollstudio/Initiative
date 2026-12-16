# The turn UI

On your turn Initiative shows a row of buttons above the hotbar, one per action you can take, with an
End Turn button in it. What is left of your turn shows at the top of the screen. The bar is built from the
[action registry](api.md): whatever is registered and enabled appears, whoever registered it, and a
mod's action is clicked exactly like Attack is.

Behind the flag `action_ui.enabled` (default on). Off leaves only the commands: no bar, no
clicks accepted, `/initiative <action>` only.

## What is on screen

- **The buttons.** One row, one per registered action that exists in this world, in registration order.
  Reactions are never shown — they are triggered, not clicked. If the row is too wide for the screen,
  the longest labels are cut short.
- **Tooltips.** Hover a button with the panel open to see its full name and what it costs.
- **Greyed buttons.** A greyed button's tooltip gives, in red, the reason the server would refuse it: your
  action is spent, nothing is in reach, the item is missing. The greyed reason is literally the status
  `ActionRegistry.invoke` would return, so what the bar says and what a click does can never
  disagree.
- **Absent buttons.** An action turned off in config or by a datapack is not greyed, it is gone: it
  does not exist in this world. So is one that does not apply to you at all — Escape is only ever on
  the bar of a participant that is actually grappled, because the action declares that with
  `availableTo`.
- **The budget line.** Under the turn order strip at the top of the screen. Action / Bonus / Reaction in
  green while unspent, grey once spent, plus movement left over the turn's budget.
- **The clock.** The `turns.turn_timeout_ticks` timeout counting down in seconds. It is a safety net
  so an away player cannot stall the table — not how a turn is meant to end.
- **End Turn.** `initiative:end_turn` is an ordinary registered action, so it sits in the bar like
  the rest, in its own colour.

## Clicking

Press the action-panel key (default **R**) to free the cursor and click a button. The panel does not
pause the game or dim the world — combat behind it carries on.

What a click does next is read from the action's declared `targeting()`, never from a list of known
actions:

| Targeting | What happens |
|---|---|
| `none`, `self` | Runs immediately. |
| `entity` | The panel closes and you enter targeting: look at a target, **left click** to confirm, **right click** to cancel. Only the targets the server offered are pickable, so anything you can aim at is one the gate accepts. |
| `position` | The panel closes and you aim at a block; **left click** confirms, **right click** cancels. |

A mob hidden from the players (see [mob turns](api.md#hidden-mobs-joinshidden-ambush-hidden)) is
never offered; you can still swing at where it stands, with disadvantage.

While targeting, the attack and use clicks belong to the UI and never swing or place a block. The
prompt in the action bar line, where Critfall's roll readout goes, names the target you are on, in green,
or tells you to keep looking. A roll readout or any other message there goes first, and the prompt
comes back once it fades.

Every click goes to the server as an invocation request and runs through the same
`ActionRegistry.invoke` the command does. The client decides nothing: it can only ask.

## Where it sits

Each mod keeps to its own part of the screen, so nothing overlaps at any GUI scale:

- **Top, centred:** boss bars, then the turn order strip, then your budget line, then the dice.
- **Above the hotbar:** vanilla's health and hunger, the held item's name, the action bar line
  (Critfall's readout, Checks' roll lines, the targeting prompt), then the buttons.
- **Right of the hotbar:** left free for other mods.

All of Initiative's HUD hides while another screen, such as the inventory, is open. Chat and the action
panel leave it up.

At 426x240, the GUI size auto scale picks on 1440p, 4K and 720p, a boss bar plus a second row of the
turn order strip push the dice down onto the crosshair.

## Turn end and auto-end

With an explicit End Turn button, ending a turn is a decision, not something that happens to you.
So `actions.end_turn_when_spent` — which used to end a player's turn the moment its action and
movement were gone — now **defaults off**, and a turn you have spent stays yours until you end it.
Turn it back on if you prefer the old convenience.

The **End Turn** key (default **Enter**, rebindable under Controls → Critfall: Initiative) does
exactly what the End Turn button does, and nothing while the button is greyed. Pressing it also
drops a target you were aiming.

Mobs have no bar to click, so `actions.mob_end_turn_when_spent` (default **on**) keeps ending their
turn once their action and its attacks are spent. Turning it off leaves mobs sitting out the timeout, which is
rarely what you want.

## Naming an action in the UI

The label on a button is the translation key `action.<namespace>.<path>` — so `initiative:shove` is
`action.initiative.shove`, and a pack's `examplemod:taunt` is `action.examplemod.taunt`:

```json
{
  "action.examplemod.taunt": "Taunt"
}
```

Without a lang entry the button falls back to the id's path with underscores as spaces, so an
unlabelled action is still usable — just plain.

## Multiplayer

Each player's bar is built and sent for that player alone; a player who is not acting is sent an
empty one and their bar clears, so one player's spent action never shows on another's readout. The
click path is server-authoritative, and a waiting player's click is refused as `NOT_YOUR_TURN`.

Only the acting player's bar carries the turn clock — everyone else reads it off the turn-order
strip. The rest of the multiplayer rules (shared rolls, disconnects, sides) are in
[multiplayer](multiplayer.md).

## Config

```json
"action_ui": {
  "enabled": true
}
```

| Field | Type | Meaning |
|---|---|---|
| `enabled` | boolean | Feature toggle for the turn UI. Off = no snapshots are sent, clicks are refused, and `/initiative <action>` is the only front end. |

The UI also stands down whenever `turns.enabled` or `actions.enabled` is off — there is no turn to
show actions for.
