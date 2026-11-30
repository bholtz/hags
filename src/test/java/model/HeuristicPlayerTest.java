package model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import util.Direction.Dir;
import util.GameData;

class HeuristicPlayerTest {

	@Test
	void headsTowardTheSwitchWhenNothingIsNearby() {
		// On test_tag.map, P1 sits at (1,1) - 6 tiles from P2 at (7,1), outside
		// the hider's visibility range - so with no threat in sight, the only
		// sensible move is the shortest step toward the switch at (4,1): west.
		DummyPlayer p1 = new DummyPlayer();
		HeuristicPlayer p2 = new HeuristicPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_tag.map");

		GameData data = new GameData(model, p2);
		assertEquals(Dir.WEST, p2.takeTurn(data));
	}

	@Test
	void fleesAVisibleThreatEvenWhenThatMeansMovingAwayFromTheSwitch() {
		// On test_flee.map: P2 (hider) is at (7,1), P1 (a stationary "threat")
		// is 2 tiles away at (5,1), and the switch is at (1,1) - beyond P1, so
		// heading toward the switch and fleeing P1 point in opposite
		// directions. A good-but-not-optimal hider should flee first.
		DummyPlayer p1 = new DummyPlayer();
		HeuristicPlayer p2 = new HeuristicPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_flee.map");

		GameData data = new GameData(model, p2);
		assertTrue(data.visiblePlayers.containsKey(p1.getName()), "test assumption: P1 must be visible to P2");
		assertEquals(Dir.EAST, p2.takeTurn(data));
	}

	@Test
	void chasesAVisibleOpponentWhenSeeking() {
		// On test_tag.map, P1 is active/seeking. P2 (inactive) starts at
		// (7,1), 6 tiles away - out of the seeker's un-aided sight - so move
		// it to seed visiblePlayers with a reachable target to chase.
		HeuristicPlayer p1 = new HeuristicPlayer();
		ScriptedPlayer p2 = new ScriptedPlayer("Target", Dir.NONE);
		HagsModel model = new HagsModel(p1, p2, "test_tag.map");

		GameData data = new GameData(model, p1);
		assertTrue(data.visiblePlayers.containsKey(p2.getName()), "test assumption: P2 must be visible to P1");
		assertEquals(Dir.EAST, p1.takeTurn(data));
	}

	@Test
	void wandersWithMomentumWhenSeekingBlind() {
		// On test_timeout.map, P1 (seeking) and P2 are walled off from each
		// other entirely, so P1 never sees anyone and must wander. The wander
		// direction should stick for WANDER_MOMENTUM_TURNS calls in a row
		// rather than changing every turn.
		HeuristicPlayer p1 = new HeuristicPlayer();
		DummyPlayer p2 = new DummyPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_timeout.map");
		GameData data = new GameData(model, p1);

		Dir first = p1.takeTurn(data);
		assertNotEquals(Dir.NONE, first);
		for (int i = 0; i < 3; i++) {
			assertEquals(first, p1.takeTurn(data), "expected the wander direction to persist with momentum");
		}
	}

	@Test
	void playsACompleteGameOnEveryShippedMapWithoutCrashing() {
		// Robustness sweep: HeuristicPlayer vs. itself on every map that
		// ships with the project, run to completion through the real engine
		// loop. Its BFS-based decisions are the riskiest part of this bot -
		// this just confirms they hold up on every actual map shape, not
		// only the small hand-built test maps the other tests use.
		for (String mapName : new String[] { "apartment.map", "basic.map", "huge.map", "open.map",
				"maze1.map", "maze2.map", "maze3.map", "maze4.map", "maze5.map" }) {
			HeuristicPlayer p1 = new HeuristicPlayer();
			HeuristicPlayer p2 = new HeuristicPlayer();
			HagsModel model = new HagsModel(p1, p2, mapName);

			String winner = null;
			for (int turn = 0; turn < HagsModel.MAX_TURNS * (HagsModel.NUM_PLAYERS + 2) && winner == null; turn++) {
				winner = model.getWinner();
				if (winner == null) {
					model.nextTurn();
				}
			}
			assertNotNull(winner, mapName + " should have reached a winner");
			assertTrue(winner.equals(p1.getName()) || winner.equals(p2.getName()), mapName);
		}
	}
}
