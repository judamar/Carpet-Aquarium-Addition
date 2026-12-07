# /etrack: live entity data above the entity

## Intent
Pick entities and watch chosen values drawn above their heads, live.

## Command
- `/etrack <uuid|selector> <field...>`: fields `motion speed accel health pos`, any combination (none = all). Repeating it replaces the fields.
- `/etrack stop [uuid|selector]`: stop one, or all.
- Tab completes the UUID of the entity you look at (as `/entityinfo` does) and the field names.
- `/track` is not used: the ItemTracker client mod captures every message starting with `/track`.

## Approaches
- A (chosen): server formats the text lines, Carpet Client only draws them. New fields need only a server change.
- B: server sends numbers, client formats. Client-side styling, but every field touches both mods.
- Rejected: client computes alone (it does not know the server's real motion).

## Server (AQ_CM)
- Rule `commandEtrack`, default false (like `commandCenter`).
- Requires a registered Carpet Client; otherwise the command says so.
- New carpet:client message `ENTITY_LABELS = 10`, sent every tick to each tracking player: list of {entity id, text lines}. An empty list clears.
- Per player, in memory only; cleared on disconnect. Nothing on the entity is changed or saved.

## Values
- `motion`: the entity's Motion field, blocks/tick.
- `speed`: distance actually moved in the last tick x 20, blocks/s.
- `accel`: change in motion since the previous entity tick, blocks/tick^2. Held while the game is frozen.
- `health`: current/max; omitted for non-living entities.
- `pos`: x y z.

## Client (Carpet Client fork)
Draw the lines as stacked name tags above the entity with that id; drop all labels on disconnect.

## My calls
- At most 16 tracked entities per player.
- A dead or unloaded entity is dropped, with one chat message.
- Players can be tracked, but their `motion`/`accel` are not meaningful server-side.

## Non-goals
History/logging, extra fields (fire, age, fuse), support without Carpet Client, persistence across restarts.
