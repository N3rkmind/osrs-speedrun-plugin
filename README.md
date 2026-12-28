# Speedrun Splits

A RuneLite plugin that times activities automatically and shows the splits live, in the style of LiveSplit.

Click the stopwatch icon in the RuneLite sidebar and choose a speedrun. Only the chosen one is timed. When a run ends, the side panel goes back to the speedruns while the result stays over the game. A bar under it shows how long it will stay. **Stop run** ends a run early without recording a time. It is also shown over the game, which can be turned off in the settings.

## Looks

Click the gear in the side panel, then one of the small pictures:

- **Simple:** the time, your personal best and the current split.
- **Classic:** the splits, and a graph of how far ahead or behind you are. This is the look you start with.
- **Ghost:** the splits, and each one against the ghost of the run you compare with.
- **Full:** everything.
- **Custom:** your own choice. Change any part under **What the timer shows** in the settings. It is kept while you try the other looks.

## Moons of Peril

- **Start:** when you enter the first boss room (the room with the statue), with none of the three Moons defeated yet. Gathering supplies before that does not count.
- **Splits:** one per Moon, in whatever order you defeat them, then the Lunar Chest.
- **End:** when you open the Lunar Chest.
- **Next run:** enter a boss room again.
- **Cancelled runs:** logging out, hopping worlds, losing the connection, or opening the chest before all three Moons are defeated. Dying does not stop the timer.

Each split is compared with the same split of your personal best, or of your last run or the average of your last 5 runs if you choose that in the settings: green is ahead, red is behind, and gold is your fastest segment so far. Records are saved separately for each account.

Under the time, a second timer shows how long the current split has taken on its own, next to its time in the run you compare with. The list shows the time since the start, or how long each split took on its own if you choose that in the settings.

Times are counted in game ticks (0.6 seconds each), and the settings let you show them as ticks instead of minutes and seconds.

There are two graphs, which can be shown together or one at a time, both drawn against the run you compare with (personal best, last run or average):

- **Ghost curve:** how long each split took on its own, higher is faster. The faint curve is the run you compare with, shown in full from the start. The white dot is the current split: it sinks as time passes, and once it is below the ghost that split is late.
- **Ahead or behind:** how the total gap changes during the run. The middle line is the run you compare with: above it you are ahead, below it you are behind.

The timer over the game can also show the time gained or lost in the previous segment, the best time still possible with your fastest segments, and the sum of best: the time of a run made only of your fastest segments. The side panel shows the last two.

In the side panel, one split is shown in large: how long it has taken, what is left to match your personal best, and a bar with your personal best (gold) and average (blue). During a run it is the split you are on, which can be turned off in the settings. Click another split in the strip above to see that one.

The graph below shows how long that split took in your last 5 finished runs. Higher is faster, and the dashed lines are your personal best (gold), which is always kept, and your average (blue). The number of runs can be changed in the settings, for this and for the average.

When a run ends, a short animation plays over the game, with gold and confetti for a personal best, and the timer stays for 20 seconds. The settings can turn the animation off or change how long the timer stays.

To cancel a run by hand, click **Stop run** in the side panel.

## Your own speedruns

Click the **New speedrun** tile in the side panel and do your run once. Every event below appears in a list as it happens. Give the run a name, keep the events you want and click **Save**. To make one without playing, click **+ Add an event** and choose among the Moons of Peril events and those you have seen before. The first event starts the timer, the last one ends it, and those between are splits, in that order.

Using an object, a character or an item on the ground is an event too. It counts when it gives you XP, or when your character has done it if it gives none. A click that leads to nothing does not count. They are only listed while making a speedrun. Walking, the inventory and the other menus are left out.

For an Agility course, click **New speedrun** before its first obstacle and do one lap. The XP of the first obstacle starts the timer, the XP of each next one is a split, and the end of the lap stops it. A lap that misses an obstacle is not saved, and a minute without a click cancels it.

**Undo last** takes the last event off the list, and **Reset** empties it so that you can begin again.

**Options** are for one speedrun only: count in time or game ticks, show each split alone or since the start, and choose what to compare with. **Default** follows the plugin settings. They are on the page of each speedrun too, and can be changed at any time without affecting its records.

**Remove last time** takes back a time that is wrong.

Your speedrun then has its own tile, with the icon of its boss or skill when there is one. Other events during a run are ignored, and the same start again before the first split starts the timer over. The run used to make the list is not saved as a time. Logging out or hopping worlds cancels a run, as in the Moons of Peril, but not the making of a new one.

Your speedruns are shared by your accounts, and each account has its own records.

## Event messages

Short messages rise under the timer, like XP drops. Click the gear in the side panel, then **All settings**, to turn them all off with **Show event messages**, or to choose the color of each kind or turn it off. Hidden events still count for your splits.

- **Starts** (orange): entering a Moon's room or your first hit on a boss. Bosses are recognized by the game's boss health bar.
- **Steps** (blue): part of an activity, such as one Moon defeated.
- **Kill counts** (gold): a boss or activity whose count went up. The Moons of Peril count when you open the Lunar Chest.
- **Agility laps** (green).
- **Collection log** (purple): needs the game's own chat notification for new additions to be turned on.

## Development

Run the test client with `./gradlew run`, and the unit tests with `./gradlew test`.

While the test client is open, `./gradlew reload` compiles the plugin and swaps it in without closing the client or logging out. The swap waits for the end of a run being timed or a speedrun being made. It does not wait for a lap of a course. This tool is only in the test sources.
