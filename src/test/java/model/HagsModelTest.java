package model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import util.Direction.Dir;

class HagsModelTest {

	@Test
	void benCatchingAPlayerEndsTheGameForTheOther() {
		// On test_bencatch.map, Ben starts on top of P1.
		DummyPlayer p1 = new DummyPlayer();
		DummyPlayer p2 = new DummyPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_bencatch.map");

		assertEquals(p2.getName(), model.getWinner());
	}

	@Test
	void activePlayerWinsByCatchingInactiveInLineOfSight() {
		// On test_tag.map, P1 and P2 share an unobstructed row; once P1 faces
		// east toward P2 it should be able to "tag" them without ever moving
		// adjacent.
		ScriptedPlayer p1 = new ScriptedPlayer("Seeker", Dir.EAST);
		DummyPlayer p2 = new DummyPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_tag.map");

		assertNull(model.getWinner(), "game should not be over before anyone moves");

		model.nextTurn(); // Ben's turn
		model.nextTurn(); // P1 (active) turns east, now sees P2 down the corridor

		assertEquals(p1.getName(), model.getWinner());
	}

	@Test
	void gameEndsInActivePlayerWinningWhenTimeRunsOut() {
		// On test_timeout.map, P1 and P2 are walled off from each other and
		// from Ben, and neither player ever moves, so nothing can happen
		// except the clock running out.
		DummyPlayer p1 = new DummyPlayer();
		DummyPlayer p2 = new DummyPlayer();
		HagsModel model = new HagsModel(p1, p2, "test_timeout.map");

		String winner = null;
		int turns = 0;
		int safetyCap = HagsModel.MAX_TURNS * (HagsModel.NUM_PLAYERS + 2);
		while (winner == null && turns < safetyCap) {
			winner = model.getWinner();
			if (winner != null) break;
			model.nextTurn();
			turns++;
		}

		assertEquals(p1.getName(), winner, "active player (P1) should win once MAX_TURNS elapses");
		assertEquals(0, model.getTurnsRemaining());
	}
}
