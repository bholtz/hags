package util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import model.DummyPlayer;
import model.HagsModel;

class GameDataTest {

	@Test
	void computesShortestPathDistanceFromOpponentToSwitch() {
		// On test_tag.map: P2 (inactive) sits at (7,1), the switch at (4,1),
		// and the row between them is a straight, wall-free corridor, so the
		// BFS distance should be exactly 3.
		DummyPlayer p1 = new DummyPlayer();
		DummyPlayer p2 = new DummyPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_tag.map");

		GameData data = new GameData(model, p1);

		assertEquals(3, data.oppDistToSwitch);
	}

	@Test
	void activePlayerCanSeeInactivePlayerWithinRange() {
		DummyPlayer p1 = new DummyPlayer();
		DummyPlayer p2 = new DummyPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_tag.map");

		GameData data = new GameData(model, p1);

		assertTrue(data.visiblePlayers.containsKey(p2.getName()),
				"P2 is only 6 tiles away, within the active player's visibility range");
	}

	@Test
	void doesNotCrashOrFalselyReportVisibilityWhenAnOpponentIsUnreachable() {
		// Regression test: on test_tag.map, Ben sits in a side room walled off
		// from the main corridor, with no path at all to P1/P2. Building
		// GameData for the active player used to throw NoSuchElementException
		// from GameData.dist()'s unbounded BFS, which HagsModel.nextTurn()
		// silently swallowed into Dir.NONE - so a bot could lose all its
		// GameData, every turn, on any map with a disconnected region, with no
		// visible error. dist() must treat "unreachable" as a result, not a
		// crash, and callers must not mistake that sentinel for "very close".
		DummyPlayer p1 = new DummyPlayer();
		DummyPlayer p2 = new DummyPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_tag.map");

		GameData data = assertDoesNotThrow(() -> new GameData(model, p1));

		assertFalse(data.visiblePlayers.containsKey("Ben"),
				"Ben is unreachable, not merely far away, and must not be reported as visible");
	}
}
