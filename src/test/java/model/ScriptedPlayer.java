package model;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

import util.GameData;

/** Test double that plays a fixed sequence of moves, then stands still. */
public class ScriptedPlayer extends HumanPlayer {

	private final Deque<Dir> script;
	private final String name;

	public ScriptedPlayer(String name, Dir... moves) {
		this.name = name;
		this.script = new ArrayDeque<>(Arrays.asList(moves));
	}

	@Override
	public Dir takeTurn(GameData data) {
		return script.isEmpty() ? Dir.NONE : script.poll();
	}

	@Override
	public String getName() {
		return name;
	}
}
