package controller;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;

import com.google.gson.GsonBuilder;

import model.HagsModel;
import model.HumanPlayer;
import model.Map;
import model.Player;
import util.Pos;
import util.State;

/**
 * Headless (no-GUI) entry point for running HAGS games. Use this instead of
 * {@link HagsController} for automated grading, bot-vs-bot tournaments, or
 * any environment without a display.
 *
 * Usage:
 *   mvn exec:java -Dexec.mainClass=controller.HagsSimulator -Dexec.args="[options]"
 *
 * Options:
 *   --map NAME      classpath resource name of the map to play on (default: apartment.map)
 *   --p1 CLASS      fully-qualified class name of a HumanPlayer subclass (default: model.RandomPlayer)
 *   --p2 CLASS      fully-qualified class name of a HumanPlayer subclass (default: model.DummyPlayer)
 *   --games N       number of games to simulate (default: 1)
 *   --log FILE      write a JSON replay log for the first game to this file (default: none)
 */
public class HagsSimulator {

	public static void main(String[] args) throws Exception {
		String mapName = "apartment.map";
		String p1Class = "model.RandomPlayer";
		String p2Class = "model.DummyPlayer";
		int games = 1;
		String logFile = null;

		for (int i = 0; i < args.length; i++) {
			switch (args[i]) {
				case "--map": mapName = args[++i]; break;
				case "--p1": p1Class = args[++i]; break;
				case "--p2": p2Class = args[++i]; break;
				case "--games": games = Integer.parseInt(args[++i]); break;
				case "--log": logFile = args[++i]; break;
				default: throw new IllegalArgumentException("Unknown option: " + args[i]);
			}
		}

		LinkedHashMap<String, Integer> wins = new LinkedHashMap<>();
		for (int g = 0; g < games; g++) {
			HumanPlayer p1 = newPlayer(p1Class);
			HumanPlayer p2 = newPlayer(p2Class);
			HagsModel model = new HagsModel(p1, p2, mapName);

			ReplayLog log = (g == 0 && logFile != null) ? new ReplayLog(model) : null;
			String winner;
			while (true) {
				if (log != null) log.recordTurn(model);
				winner = model.getWinner();
				if (winner != null) break;
				model.nextTurn();
			}
			wins.merge(winner, 1, Integer::sum);
			if (log != null) {
				log.finish(winner);
				writeLog(log, logFile);
				System.out.println("Replay log written to " + logFile);
			}
		}

		System.out.println("Played " + games + " game(s). Results:");
		for (Entry<String, Integer> entry : wins.entrySet()) {
			System.out.println("  " + entry.getKey() + ": " + entry.getValue() + " win(s)");
		}
	}

	private static HumanPlayer newPlayer(String className) throws ReflectiveOperationException {
		return (HumanPlayer) Class.forName(className).getDeclaredConstructor().newInstance();
	}

	private static void writeLog(ReplayLog log, String path) throws IOException {
		String json = new GsonBuilder().create().toJson(log);
		try (Writer w = Files.newBufferedWriter(Path.of(path))) {
			w.write(json);
		}
	}

	/** Plain-data container serialized to JSON for the replay viewer (see viewer/replay.html). */
	private static class ReplayLog {
		final MapSnapshot map;
		final List<String> players = new ArrayList<>();
		final List<TurnSnapshot> turns = new ArrayList<>();
		String winner;

		ReplayLog(HagsModel model) {
			Map map = model.getMap();
			this.map = new MapSnapshot(map);
			for (Player p : model.getPlayerStates().keySet()) {
				players.add(p.getName());
			}
		}

		void recordTurn(HagsModel model) {
			turns.add(new TurnSnapshot(model));
		}

		void finish(String winner) {
			this.winner = winner;
		}
	}

	private static class MapSnapshot {
		final int width, height;
		final boolean[][] walls;

		MapSnapshot(Map map) {
			width = map.getWidth();
			height = map.getHeight();
			walls = new boolean[width][height];
			for (int x = 0; x < width; x++) {
				for (int y = 0; y < height; y++) {
					walls[x][y] = map.isWall(x, y);
				}
			}
		}
	}

	private static class TurnSnapshot {
		final Pos switchPos;
		final LinkedHashMap<String, PlayerSnapshot> states = new LinkedHashMap<>();

		TurnSnapshot(HagsModel model) {
			this.switchPos = model.getSwitchPos();
			for (Entry<Player, State> entry : model.getPlayerStates().entrySet()) {
				states.put(entry.getKey().getName(), new PlayerSnapshot(entry.getValue()));
			}
		}
	}

	private static class PlayerSnapshot {
		final int x, y;
		final String facing;
		final boolean active;

		PlayerSnapshot(State state) {
			x = state.pos.x;
			y = state.pos.y;
			facing = state.facing.name();
			active = state.isActive;
		}
	}
}
