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

`controller.HagsController` is the original GUI version, built on the Stanford ACM graphics library (vendored at `lib/acm.jar`). It needs a real display:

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

`model.DummyPlayer` (never moves) and `model.RandomPlayer` (moves randomly) are the reference bots to test against. `model.KeyboardPlayer` lets a human play from the console (`w`/`a`/`s`/`d`).
