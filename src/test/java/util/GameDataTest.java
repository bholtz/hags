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
}
