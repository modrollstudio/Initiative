# Player guide

Initiative turns a fight into turns. The world runs in real time until you fight a hostile mob. Then everyone
nearby rolls initiative and acts in order, while Critfall rolls every attack.

## What changes when I install Initiative?

- Hitting a hostile mob, or being hit by one, starts a fight, called an encounter.
- Everyone in it takes turns. On your turn you move, attack and use actions; off your turn you wait.
- Mobs freeze between their turns. A creeper's fuse waits for its own turn, and a witch throws one potion a
  turn and drinks nothing on anyone else's.
- In a fight, effects such as poison and regeneration land once a round, as their creature's turn starts,
  and their time passes in rounds.
- Outside a fight nothing changes.

## What do I need to play?

- Minecraft 1.21.1 with NeoForge, or with Fabric and Fabric API.
- [Critfall](https://modroll.studio/mods/critfall/docs) 0.2.16 or newer.
- Initiative on the server and in your own game.
- [Checks](https://modroll.studio/mods/checks/docs) is optional.

## What happens when a fight starts?

- The hit that starts the fight lands as normal. Then every hostile mob within 12 blocks of it that can see
  someone in the fight joins, and so does every player there who can. See [encounters](encounters.md).
- Each one rolls initiative, a d20 plus a bonus from its speed: +2 for a player, +4 for a zombie. The highest
  goes first. See [turns](turns.md).
- A bar at the top of the screen shows everyone in turn order, with whoever is acting highlighted and how
  long their turn has left.
- The fight ends when no players or no hostile mobs are left in it. Anyone more than 20 blocks from where it
  started leaves it.

## What can I do on my turn?

Each turn gives you 10 blocks of movement, one action, one bonus action and one reaction. See
[actions](actions.md).

- **Attack:** hit an enemy within 4 blocks, or shoot it with a bow, crossbow or trident. Critfall rolls it.
- **Other actions:** Dash, Disengage, Dodge, Help, Hide, Shove, Blink with an ender pearl, Reel with a fishing
  rod, and Grapple. Escape appears when something has grappled you.
- **Opportunity attacks:** move more than 3 blocks away from an enemy and it may attack you with its reaction,
  as you may when an enemy leaves you. Disengage first to slip away.
- **Off your turn** you can't walk, break or place blocks, or use items, though you can load a crossbow.

## How do I use the action bar and end my turn?

- On your turn a row of buttons above the hotbar shows every action you can take. Your action, bonus action,
  reaction and movement left show under the turn order bar at the top. See [the turn UI](ui.md).
- Press R to free the cursor and click a button. Hover a button to see what it costs, or why it's greyed. An
  action that needs a target asks you to look at one: left click to confirm, right click to cancel.
- End your turn with the End Turn button or Enter. A spent turn stays yours until you end it.
- If you do nothing, your turn ends after 30 seconds.

## What does the roll animation show?

Every roll in a fight, attacks, contests such as Shove and the initiative roll, shows as a d20 on screen before
its result. Advantage and disadvantage show two dice, the lower or higher one greyed. A crit or a fumble
gets a coloured border. See [rolls](rolls.md).

## How do I play with friends?

- Every player in the fight sees every roll. Players outside it see nothing.
- A friend within 12 blocks who can see the fight joins it. One farther away joins by attacking a mob in it,
  or by being attacked.
- Turns stay one at a time, and each player has their own action bar.
- A player who logs out leaves the fight at once, and the fight goes on for the rest.

See [multiplayer](multiplayer.md).

## Which keys and commands do I use?

- **R** opens the action panel. **Enter** ends your turn. Both are under Controls, Critfall: Initiative.
- Every action is also a command: `/initiative dash`, `/initiative shove <target>`, `/initiative endturn`.

## How does Initiative work with the other Modroll mods?

- [Critfall](https://modroll.studio/mods/critfall/docs) rolls every attack, save, crit and fumble. Initiative
  needs it.
- [Checks](https://modroll.studio/mods/checks/docs): your Dexterity sets your initiative bonus, and Shove,
  Grapple, Escape and Hide roll your skills. Fighters and some other classes attack more than once a turn from
  level 5.
- [Headless Horseman](https://modroll.studio/mods/headless-horseman/docs): the Horseman stays out of
  encounters and fights in real time.

## Can I change the rules?

The server's owner sets them in `config/initiative.json`. Every part, from the action bar to the roll animation
and effects in rounds, has its own switch, and the numbers here are defaults. See [config](config.md).

## Where can I read more?

- [Actions](actions.md): what each action does, cover, and opportunity attacks.
- [Turns](turns.md): initiative, surprise, mounts and frozen mobs.
- [The turn UI](ui.md): the action bar and targeting.
