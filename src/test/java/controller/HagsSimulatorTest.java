package controller;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import controller.HagsSimulator.TournamentResult;

class HagsSimulatorTest {

	@Test
	void tallysWinsBySideNotByInstanceName() throws Exception {
		// On test_timeout.map, P1 and P2 are walled off from each other and
		// from Ben, and DummyPlayer never moves, so P1 (active) wins every
		// single game purely on the clock. Since DummyPlayer gives every
		// instance a distinct auto-incrementing name, this also guards
		// against regressing to a per-instance-name tally that can never
		// aggregate wins across more than one game.
		TournamentResult result = HagsSimulator.playGames(
				"test_timeout.map", "model.DummyPlayer", "model.DummyPlayer", 5, null);

		assertEquals(5, result.p1Wins);
		assertEquals(0, result.p2Wins);
	}

	@Test
	void writesAReplayLogMatchingTheViewersExpectedSchema(@TempDir Path tempDir) throws Exception {
		Path logFile = tempDir.resolve("replay.json");

		HagsSimulator.playGames("test_tag.map", "model.DummyPlayer", "model.DummyPlayer", 1, logFile.toString());

		assertTrue(Files.exists(logFile), "simulator should have written a replay log");
		JsonObject root = JsonParser.parseString(Files.readString(logFile)).getAsJsonObject();

		JsonObject map = root.getAsJsonObject("map");
		assertEquals(9, map.get("width").getAsInt());
		assertEquals(5, map.get("height").getAsInt());
		assertTrue(map.has("walls"));

		JsonArray players = root.getAsJsonArray("players");
		assertEquals(3, players.size(), "Ben + two human players");

		JsonArray turns = root.getAsJsonArray("turns");
		assertFalse(turns.isEmpty());
		JsonObject firstTurn = turns.get(0).getAsJsonObject();
		assertTrue(firstTurn.has("switchPos"));
		JsonObject states = firstTurn.getAsJsonObject("states");
		assertTrue(states.has("Ben"));
		JsonObject benState = states.getAsJsonObject("Ben");
		assertTrue(benState.has("x"));
		assertTrue(benState.has("y"));
		assertTrue(benState.has("facing"));
		assertTrue(benState.has("active"));

		assertTrue(root.has("winner"));
		assertFalse(root.get("winner").getAsString().isEmpty());
	}

	@Test
	void rejectsUnknownFlags() {
		assertThrows(IllegalArgumentException.class,
				() -> HagsSimulator.main(new String[] { "--not-a-real-flag", "x" }));
	}

	@Test
	void rejectsUnknownPlayerClass() {
		assertThrows(ReflectiveOperationException.class,
				() -> HagsSimulator.playGames("test_timeout.map", "model.NoSuchPlayer", "model.DummyPlayer", 1, null));
	}
}
