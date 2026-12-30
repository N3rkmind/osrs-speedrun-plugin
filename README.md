# Speedrun Splits

**Race yourself in Old School RuneScape.** A RuneLite plugin that times your activities by itself and shows your splits live, in the style of LiveSplit. No keys to press: the timer starts, splits and stops when the game does.

![The timer over the game, the list of speedruns, and the page of a run](docs/images/overview.png)

## What it does

- **Times by itself.** Pick a speedrun in the side panel and play. The run starts, splits and ends on what happens in the game.
- **Shows where you stand.** Every split is compared with your personal best, your last run or your average. Green is ahead, red is behind, gold is your fastest ever.
- **Times what you want.** Do any activity once, tick the events that matter, and it is a speedrun of your own.
- **Looks the way you like.** From one small clock to every graph, for each speedrun.
- **Stays with you.** Your times are saved on your computer, for each account. The plugin sends nothing over the network.

## Ready to run

These come with the plugin. The gold badge means that everyone has the same splits.

| Speedrun | Starts | Splits | Ends |
|---|---|---|---|
| **Moons of Peril** | You enter the first boss room | Each Moon, in any order | You open the Lunar Chest |
| **Tombs of Amascut** (normal mode) | You enter the first path | Each puzzle and boss, in any order of paths, then the Wardens | Your completion count shows |
| **x25 Tithe Farm** | You plant the first Logavano seed | Planting, watering and harvesting 25 plants | The last harvest |
| **Herbiboar** | You inspect the start of a trail | The whole trail | Your harvest count shows |

## Make your own

<img align="right" width="240" src="docs/images/recording.png" alt="A new speedrun made of the events of an Agility course">

1. Click **+ New speedrun** and do your run once.
2. Everything the plugin notices is listed as it happens: what you use, boss fights, kill counts, Agility laps and more.
3. Click **Stop recording** and tick the events you want. The first one starts the timer, the last one stops it, and those between are your splits.
4. Give it a name and click **Save**.

The run you just did is your first time to beat.

With the pencil you can rename a split, or add another way to start. A speedrun can be edited later without losing its times.

<br clear="right">

## Show only what you want

![The timer with only the time, with a graph, with a ghost, and with everything](docs/images/looks.png)

<img align="right" width="240" src="docs/images/settings.png" alt="The settings of a speedrun, opened with the eye">

Click the eye on the page of a speedrun to change how it is shown:

- **Count in** minutes and seconds, or game ticks.
- **Split times** since the start, or each split alone.
- **Compare to** your best, your last run or your average.
- **Runs to keep** in the history and the average, from 1 to 25.
- **What the timer shows:** tick each part, such as the splits, the green and red graph or the ghost.

The picture below the choices shows the result at once. The first time you open the plugin, a few questions help you choose.

<br clear="right">

## Every finish counts

![The end of a slower run, of one better than average, and of a new personal best](docs/images/finish.gif)

A slower run gets a small bump and a soft white light that sweeps down, one better than your average a brighter blue light, and a new personal best turns gold. You choose the animation for each, or none.

## Share your speedrun

Made one that others would like to run? [Suggest it](CONTRIBUTING.md#suggest-a-speedrun), and it can come with the plugin for everyone. No code needed.

## Install

1. In RuneLite, open the configuration panel and click **Plugin Hub**.
2. Search for **Speedrun Splits** and click **Install**.
3. Click the stopwatch in the sidebar and choose a speedrun.

Only install it from the Plugin Hub.

## More

- **[The guide](docs/GUIDE.md)** explains every speedrun, graph and setting.
- **Something wrong?** [Tell us](https://github.com/N3rkmind/osrs-speedrun-plugin/issues/new/choose) which speedrun it is about and what happened.
- **Working on the code?** Start with [Contributing](CONTRIBUTING.md#work-on-the-code).
- **Want to become a maintainer?** [Let us know](CONTRIBUTING.md#become-a-maintainer).

The pictures on this page are drawn by the plugin itself, with example times.

Speedrun Splits is made by players. It is not affiliated with Jagex or LiveSplit. Its license is [BSD 2-Clause](LICENSE).
