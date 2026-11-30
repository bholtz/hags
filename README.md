hags
====

A simple two-player game for building AIs. HAGS, short for Hide And Go Seek, is a game of flashlight tag where two players compete to first get the flashlight, then shine it on the other player. By extending the `HumanPlayer` class, you can create an AI to play for you.

To see the full rulebook, see the HAGS [Google Doc](https://docs.google.com/document/d/14NR-Dluez_QUtO1ore0HOECqkKVwrAi2c2KDI7utido/edit?usp=sharing). HAGS was built for my EPGY class studying artificial intelligence.

Building
--------

This is a Maven project.

```
mvn compile   # build everything
mvn test      # run the engine's unit tests
```

Playing with graphics
----------------------

`controller.HagsController` is the original GUI version, built on the Stanford ACM graphics library (vendored as a project-local Maven repository at `lib-repo/`). It needs a real display:

```
mvn exec:java -Dexec.mainClass=controller.HagsController
```

Edit the two `new ...Player()` lines in `HagsController.init()` to swap in your own `HumanPlayer` subclass.

Playing headless
-----------------

`controller.HagsSimulator` runs games with no GUI - useful for automated grading, bot-vs-bot tournaments, or any environment without a display (like a CI server or this repo's own test setup):

```
mvn exec:java -Dexec.mainClass=controller.HagsSimulator -Dexec.args="--p1 model.RandomPlayer --p2 model.DummyPlayer --games 100"
```

Options:

| Flag | Meaning | Default |
|---|---|---|
| `--map` | classpath resource name of the map to play on | `apartment.map` |
| `--p1` / `--p2` | fully-qualified class name of a `HumanPlayer` subclass | `model.RandomPlayer` / `model.DummyPlayer` |
| `--games` | number of games to simulate | `1` |
| `--log` | write a JSON replay of the first game to this file | none |

Watching a replay
-------------------

Open `viewer/replay.html` in a browser and drop in a JSON file produced by `--log`. It renders the map, both players, Ben, and the switch, with play/pause and a turn scrubber - no build step or server needed.

Sample AIs
----------

`model.DummyPlayer` (never moves) and `model.RandomPlayer` (moves randomly) are weak baseline bots to test against. `model.KeyboardPlayer` lets a human play from the console (`w`/`a`/`s`/`d`).

`model.HeuristicPlayer` is a reference bot that's meaningfully good (≈75% win rate against `RandomPlayer` across every shipped map, run it yourself with `HagsSimulator` to see) but deliberately **not** optimal - its class-level Javadoc spells out exactly where it falls short (no memory of the opponent, no active search when it can't see anyone, no prediction of Ben's path, degrades in tight/compartmentalized maps), as a concrete target for a stronger bot to beat.

Architecture: adding a new front end
--------------------------------------

The game engine (`model`, `util`) has no idea a GUI exists. The only thing a front end implements is `view.GameView`:

```java
public interface GameView {
    void init(HagsModel model);      // one-time setup, e.g. sizing a window to the map
    void render(HagsModel model);    // called once per turn
    void showWinner(String winner);  // called once, when the game ends
}
```

`graphics.HagsGraphics` is the only implementation today (ACM/Swing). `view.GameAnimator` drives the paced per-turn loop against any `GameView`, so `controller.HagsController` itself is just a few lines gluing an ACM window to `HagsGraphics` and `GameAnimator` - see its source for the whole adapter.

To add a browser-based view or a 3D renderer, you don't touch `model` or `util` at all:

1. Implement `GameView`, building whatever surface you need (an HTML page over a WebSocket, a 3D scene, ...) however fits that technology - `init` is where you'd read the map layout to size things once you have a model to look at.
2. Either reuse `GameAnimator.play(model, yourView, pauseMillis, pauser)` for the same paced loop `HagsController` uses, or drive it yourself if your technology needs a different rhythm (e.g. a server pushing frames to multiple connected browsers).

If you don't need a live, interactive view at all - just something to watch after the fact - `controller.HagsSimulator`'s `--log` flag and `viewer/replay.html` already show that pattern end to end: record each turn's state as plain data (no `GameView` needed), ship it as JSON, and render it in a separate, totally decoupled page.
