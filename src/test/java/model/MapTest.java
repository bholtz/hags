package model;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;

import org.junit.jupiter.api.Test;

import util.Direction.Dir;

class MapTest {

	private Map loadMap(String resourceName) {
		return new Map(new BufferedReader(new InputStreamReader(
				MapTest.class.getClassLoader().getResourceAsStream(resourceName))));
	}

	@Test
	void parsesDimensionsAndWalls() {
		Map map = loadMap("test_tag.map");
		assertEquals(9, map.getWidth());
		assertEquals(5, map.getHeight());

		// Border is all wall.
		assertTrue(map.isWall(0, 0));
		assertTrue(map.isWall(8, 4));
		assertTrue(map.isWall(4, 0));

		// Interior corridor (row 1, cols 1-7) is open.
		for (int x = 1; x <= 7; x++) {
			assertFalse(map.isWall(x, 1), "expected (" + x + ",1) to be open");
		}
	}

	@Test
	void possibleMovesExcludesWalls() {
		Map map = loadMap("test_timeout.map");
		// (1,1) in test_timeout.map is boxed in on three sides, open to the east only.
		List<Dir> moves = map.possibleMoves(new util.Pos(1, 1));
		assertTrue(moves.contains(Dir.EAST));
		assertTrue(moves.contains(Dir.NONE));
		assertFalse(moves.contains(Dir.NORTH));
		assertFalse(moves.contains(Dir.WEST));
		assertFalse(moves.contains(Dir.SOUTH));
	}
}
