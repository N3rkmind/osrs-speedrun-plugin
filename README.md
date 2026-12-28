# Speedrun Splits

A RuneLite plugin that times activities automatically and shows the splits live, in the style of LiveSplit.

The timer is in the RuneLite sidebar: click the stopwatch icon. It can also be shown over the game, which can be turned off in the plugin's settings.

## Moons of Peril

- **Start:** when you enter the first boss room (the room with the statue), with none of the three Moons defeated yet. Gathering supplies before that does not count.
- **Splits:** one per Moon, in whatever order you defeat them, then the Lunar Chest.
- **End:** when you open the Lunar Chest.
- **Next run:** enter a boss room again.
- **Cancelled runs:** logging out, hopping worlds, losing the connection, or opening the chest before all three Moons are defeated. Dying does not stop the timer.

Each split is compared with the same split of your personal best, or of your last run if you choose that in the settings: green is ahead, red is behind, and gold is your fastest segment so far. Records are saved separately for each account.

Times are counted in game ticks (0.6 seconds each), and the settings let you show them as ticks instead of minutes and seconds.

The graph shows how the gap changes during the run. The middle line is the run you compare with: above it you are ahead, below it you are behind. The side panel also shows the time gained or lost in the previous segment, and the best time still possible with your fastest segments.

Click a split in the side panel to see how long it took in your last 5 finished runs. Higher is faster, and the dashed line is your personal best, which is always kept. The number of runs can be changed in the settings.

To cancel a run by hand, click **Reset run** in the side panel.

## Event messages

Short messages rise on the screen, like XP drops. Click **Settings** in the side panel to choose the color of each kind or turn it off:

- **Starts** (orange): entering a Moon's room, or your first hit on a boss. Bosses are recognized by the game's boss health bar.
- **Steps** (blue): part of an activity, such as one Moon defeated.
- **Kill counts** (gold): a boss or activity whose count went up. The Moons of Peril count when you open the Lunar Chest.
- **Agility laps** (green).
- **Collection log** (purple): needs the game's own chat notification for new additions to be turned on.

## Development

Run the test client with `./gradlew run`, and the unit tests with `./gradlew test`.
