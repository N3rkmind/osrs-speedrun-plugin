# Contributing

Speedruns, fixes and new maintainers are all welcome. Anyone can open a pull request, and the maintainers approve each one before it goes in.

- [Become a maintainer](#become-a-maintainer)
- [Suggest a speedrun](#suggest-a-speedrun)
- [Report something wrong](#report-something-wrong)
- [Work on the code](#work-on-the-code)

## Become a maintainer

Do you want to help run this project? [Fill in the form](https://github.com/N3rkmind/osrs-speedrun-plugin/issues/new?template=maintainer.yml) and let us know. Say what you like to run in the game and what you would like to take care of, such as the speedruns of one activity, the code or the answers to issues.

## Suggest a speedrun

You do not need to write code for this.

A speedrun you make in the plugin is yours alone. One that is accepted here comes with the plugin, with a gold badge, and everyone races on the same splits.

### How it works

1. **Make it.** Click **+ New speedrun**, do your run and tick the events that matter.
2. **Try it.** Do at least two runs. The timer has to start, split and stop at the right moment each time.
3. **Send it.** [Fill in the form](https://github.com/N3rkmind/osrs-speedrun-plugin/issues/new?template=speedrun.yml) with the events in order. A screenshot of the list in **Edit speedrun** helps the most.
4. **A maintainer looks at it.** We may ask you about what differs from one run to the next.
5. **It ships.** Once a maintainer approves it, it comes with a later update of the plugin.

Hide your name and the chat in your screenshots: everyone can see them.

### What makes a good one

- **It is the same for everyone.** The splits do not depend on your gear, your level or your luck.
- **The game marks its start and its end.** Something you use, a fight, a kill count or a lap, and not "when I feel ready".
- **Its splits mean something.** A few that tell you where you lost time are better than one for every click.
- **People run it more than once.** It is fun to beat your own time at it.
- **It is not there yet.** Another mode, or another number of plants, can be a speedrun of its own.

Until then, and even if it is not approved, yours works in your own plugin.

### When it has to change

A shared speedrun has a version, such as v1. If its splits need fixing, tell us in an issue. The fixed one comes with an update as v2. Everyone starts over with it, and their best time of v1 stays on the page, marked **Outdated**.

## Report something wrong

[Fill in the form](https://github.com/N3rkmind/osrs-speedrun-plugin/issues/new?template=bug.yml) and say which speedrun it is about, what happened, and what should have happened.

## Work on the code

For anything larger than a small fix, open an issue first, so that nobody does the work for nothing.

1. Run the test client with `./gradlew run`. You need Java 11 or newer.
2. Make your change, with a test when it can have one, and run `./gradlew test`.
3. Try it in the game. Tests cannot tell whether the timer stops at the right moment.
4. Open a pull request that says what changes for the player, and what you tried in the game. A maintainer has to approve it before it is merged.

Please keep to these rules:

- **The rules of the Plugin Hub apply**, and those of Jagex. [AGENTS.md](AGENTS.md) sums them up. The plugin only watches and times: it never plays for anyone, and never says what a boss does next.
- **Nothing goes over the network**, and no new libraries.
- **Never rename a setting or a saved field.** Players would lose their times.

### Adding a speedrun in code

- `Route.java` has the shared speedruns. Add yours next to the others with an id of its own and its events in order, then add it to `VERIFIED`.
- The id and the order of the events are part of the saved times. Once it is published, they can only change with a new version in `VERSIONS`.
- `RoutePictures.java` has the pictures of the tiles: a real PNG of 76 by 76 pixels.
- Add it to the table in the [README](README.md) and to the [guide](docs/GUIDE.md).

What you send is published under the [license](LICENSE) of the project.
