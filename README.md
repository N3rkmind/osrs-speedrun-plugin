# Speedrun Splits

A RuneLite plugin that times activities automatically and shows the splits live, in the style of LiveSplit.

Click the stopwatch icon in the RuneLite sidebar and choose a speedrun. Only the chosen one is timed. When a run ends, the side panel goes back to the speedruns while the result stays over the game. A bar under it shows how long it will stay. **Stop run** ends a run early without recording a time. It is also shown over the game, which can be turned off in the settings.

Everything stays on your computer: the plugin sends nothing over the network.

## Installing

In RuneLite, open the configuration panel, click **Plugin Hub**, search for **Speedrun Splits** and click **Install**. Only install it from there.

## Looks

Click one of the small pictures at the top of the side panel's first page. The gear leads to them too, with a preview of the timer:

- **Simple:** the time, your personal best and the current split.
- **Classic:** the splits, and a graph of how far ahead or behind you are. This is the look you start with.
- **Ghost:** the splits, and each one against the ghost of the run you compare with.
- **Full:** everything.
- **Custom:** your own choice. Change any part under **What the timer shows** in the settings. It is kept while you try the other looks.

## Moons of Peril

- **Start:** when you enter the first boss room (the room with the statue), with none of the three Moons defeated yet. Gathering supplies before that does not count.
- **Splits:** one per Moon, in whatever order you defeat them, then the Lunar Chest. Each Moon is compared with the same Moon of your other runs. The first Moon of a run has no walk from another room in its time, so the gap is only exact once the Moons done so far are the same in both runs.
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

In the side panel, each split has its own line with how long it took on its own, and how far that is from the same split of your personal best. A split you have not reached shows the time to beat. In the Tombs of Amascut, splits are named after what you do during them, such as "Scabaras puzzle", "Kephri fight" or "Wardens phase 2". A boss fight ends when the game announces its death, and the way to the next room counts for the puzzle there, or for the first phase of the Wardens. Point at a split to see what ends it. Outside a run, a graph of the total times of your last runs comes first, and clicking a split opens it below the list.

During a run, one split is shown in large: how long it has taken, what is left to match your personal best, and a bar with your personal best (gold) and average (blue). It is the split you are on, which can be turned off in the settings. Click another split in the list to see that one.

The graph below it shows how long that split took in your last 5 finished runs. Higher is faster, and the dashed lines are your personal best (gold), which is always kept, and your average (blue). The number of runs can be changed in the settings, for this and for the average.

When a run ends, a short animation plays over the game, with gold and confetti for a personal best, and the timer stays for 20 seconds. The settings can turn the animation off or change how long the timer stays.

To cancel a run by hand, click **Stop run** in the side panel.

## Your own speedruns

Click the **New speedrun** tile in the side panel and do your run once. Every event below appears in a list as it happens, with an icon of the game when one fits. Click **Stop recording** when you are done, tick the events you want, give the run a name and click **Save**. A flag marks the event that ends the run. To make one without playing, click **+ Add an event** and choose among the Moons of Peril events and those you have seen before. The first event starts the timer, the last one ends it, and those between are splits, in that order. Only the Tombs of Amascut are different: if your speedrun has at least two of its paths, you can do them in any order. The timer starts at the path you enter first, the splits follow the order you play, and each path is compared with the same path of your other runs. All orders share one personal best. The two Wardens can come in either order too, because the raid decides it. When the game announces the room that a use leads to, such as "Challenge started: Path of Crondis", that also counts as the use if it went unnoticed. A run that starts by entering a room is timed from the moment you enter. If a use of something goes unnoticed, the run goes on at the next split that the game announces, such as a fight or a kill count. The missed split shows "-", and the total still counts. If a run ends with a kill count while any other split is missing, the timer stops and says which one, and the time is not saved.

Using an object, a character or an item on the ground is an event too. It counts when it gives you XP, or when your character has done it if it gives none. A click that leads to nothing does not count. They are only listed while making a speedrun. Walking, the inventory and the other menus are left out.

Attacks on the same kind of monster share one line, such as "Baboon Mage x6", until you do something else. They start unticked, unless an attack is the first event. If you keep such a line, the first attack is the one that counts. A list holds up to 1000 lines, and says so when it is full.

For an Agility course, click **New speedrun** before its first obstacle and do one lap. The XP of the first obstacle starts the timer, the XP of each next one is a split, and the end of the lap stops it. A lap that misses an obstacle is not saved, and a minute without a click cancels it.

While making a new speedrun, **Undo last** takes the last event off the list, and **Reset** empties it so that you can begin again.

**Speedrun settings** are for one speedrun only, and are what it is shown with each time: count in time or game ticks, show each split alone or since the start, and choose what to compare with. **Plugin setting** follows the settings of the plugin. They are on the page of each speedrun too, and can be changed at any time without affecting its records.

**Remove last time** takes back a time that is wrong.

Your speedrun then has its own tile, with the icon of its boss or skill when there is one. Other events during a run are ignored, and the same start again before the first split starts the timer over. The run used to make the list becomes your first time, unless you added an event by hand or logged out during it. Logging out or hopping worlds cancels a run, as in the Moons of Peril, but not the making of a new one.

**Edit speedrun** opens its name, its settings and the whole list of events again, also the events you did not keep, so that a wrong choice does not mean doing the run again. A speedrun made before this was added only has the events it was saved with. Once a speedrun has times of its own, choosing other events makes a new version of it, such as "Raid v2", and the old one stays with its times. Changing only names or settings never does.

Each split has a box under the event that ends it, to give it a name of your own. Left empty, it keeps the usual name, which the box shows. A name stays with its split when the paths of the Tombs of Amascut are done in another order.

If two speedruns have the same start, the timer shows the name of the one being timed. For the Tombs of Amascut, a speedrun that ends with the completion count belongs to the mode of that count. For any other, choose the **Raid mode** under **Speedrun settings**. If you enter a raid in another mode than the chosen speedrun is for, the run goes on in the speedrun with the same start for that mode. If there is none, or more than one, a warning appears under the timer. An entry mode raid at level 0 is not recognized.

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
