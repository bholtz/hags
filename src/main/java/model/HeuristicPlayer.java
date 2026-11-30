package model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map.Entry;
import java.util.Queue;
import java.util.Set;

import util.Direction.Dir;
import util.GameData;
import util.Pos;
import util.State;

/**
 * A reference bot that is meaningfully better than {@link RandomPlayer} or
 * {@link DummyPlayer}, but is deliberately <b>not</b> optimal - see "Known
 * weaknesses" below for concrete ways a stronger bot could beat it.
 *
 * <p><b>Always, regardless of role:</b> touching Ben is an automatic loss no
 * matter who's active, so if Ben is visible and within {@link
 * #BEN_AVOID_DISTANCE}, fleeing him pre-empts everything else below.
 *
 * <p><b>When hiding (inactive):</b> greedily takes the shortest open step
 * toward the switch, unless the opponent is visible and dangerously close
 * (within {@link #FLEE_DISTANCE}), in which case it takes the step that
 * maximizes distance from them instead.
 *
 * <p><b>When seeking (active):</b> if it can currently see the opponent (or
 * their rare one-turn-visible post-switch position), it closes the
 * distance the same way. It is never told where the switch is (thematically,
 * the flashlight holder doesn't know the hiding spot), so with no one in
 * sight it falls back to a biased random walk that commits to a direction
 * for a few turns instead of changing every turn, covering ground faster
 * than pure randomness without actually searching.
 *
 * <p>Both "step toward" and "step away" pick the single best immediate move
 * by running a fresh BFS from each candidate cell - the same algorithm
 * {@code util.GameData} uses internally, including treating an unreachable
 * target as no path rather than crashing (see its history for why that
 * matters).
 *
 * <p><b>Known weaknesses</b> - ideas for how a stronger bot could beat this
 * one, or how to extend it:
 * <ul>
 *   <li><b>No memory.</b> It only reacts to what {@link GameData} reports
 *       <i>this turn</i>. The instant the opponent steps out of visible
 *       range it's forgotten completely, rather than heading toward their
 *       last known position or predicting where they're headed.</li>
 *   <li><b>No search when seeking.</b> With no one in sight it wanders
 *       instead of systematically exploring unvisited rooms, so a patient
 *       hider on a large map can simply never be found before the clock
 *       runs out - which, by the rules, means the seeker wins anyway, but
 *       a hider that understands this bot could exploit it on purpose.</li>
 *   <li><b>Distance-based threat detection ignores walls.</b> {@link
 *       #closestThreatWithin} measures Manhattan distance, not the BFS path
 *       distance used for movement - a threat two rooms away through a
 *       maze of walls can register as "close" even though it would take
 *       many turns to actually reach.</li>
 *   <li><b>No endgame reasoning.</b> As the seeker, winning by the clock
 *       ({@code turnsRemaining} hitting zero) is exactly as good as tagging
 *       the hider - a truly optimal seeker might weigh that tradeoff
 *       instead of always closing distance regardless of risk.</li>
 *   <li><b>Ben-avoidance is pure proximity, not prediction.</b> It reacts
 *       once Ben is already close rather than ever reasoning about where
 *       Ben's random walk is headed, so it can still wander into a path
 *       that's about to cross Ben's, as long as Ben isn't close <i>yet</i>
 *       when the move is chosen.</li>
 *   <li><b>Fleeing degrades badly in tight, compartmentalized maps.</b>
 *       Maximizing BFS distance to Ben's current position is a one-step,
 *       no-lookahead decision - in a wide-open map it reliably finds real
 *       escape routes (e.g. ~90%+ survival as the seeker against a
 *       stationary target on {@code open.map}/{@code huge.map}), but in a
 *       maze of small rooms like {@code apartment.map} it can still "flee"
 *       straight into a dead end, since it never checks whether a
 *       direction leads somewhere with room to keep maneuvering (closer to
 *       a coin flip there, even against a target that never moves at
 *       all).</li>
 * </ul>
 */
public class HeuristicPlayer extends HumanPlayer {

	/** How close a visible opponent has to be before this bot flees instead of seeking the switch. */
	private static final int FLEE_DISTANCE = 3;

	/**
	 * How close Ben has to be before this bot flees him, regardless of role.
	 * Set to 6 - as large as it can usefully be, since GameData never
	 * reports Ben as visible past that distance anyway (see GameData's
	 * active-role visibility check) - rather than something smaller: a
	 * seeker gets only one move for every two of Ben's (see HagsModel's
	 * turn order), so reacting at the last possible moment leaves far too
	 * little lead time to actually out-BFS him before he closes the gap.
	 */
	private static final int BEN_AVOID_DISTANCE = 6;

	/** How many turns a random wander direction is kept before picking a new one. */
	private static final int WANDER_MOMENTUM_TURNS = 4;

	private static int index = 1;
	private final String name;

	private Dir wanderDir = Dir.NONE;
	private int wanderTurnsLeft = 0;

	public HeuristicPlayer() {
		super();
		name = "Heuristic" + index;
		index++;
	}

	@Override
	public Dir takeTurn(GameData data) {
		// Touching Ben is a loss no matter which role you're in, so this
		// check comes before anything role-specific.
		State ben = data.visiblePlayers.get("Ben");
		if (ben != null && manhattan(data.pos, ben.pos) <= BEN_AVOID_DISTANCE) {
			return stepAwayFrom(data.pos, ben.pos);
		}
		if (data.sw != null) {
			return takeHidingTurn(data);
		}
		return takeSeekingTurn(data);
	}

	private Dir takeHidingTurn(GameData data) {
		State opponent = otherVisiblePlayer(data);
		if (opponent != null && manhattan(data.pos, opponent.pos) <= FLEE_DISTANCE) {
			return stepAwayFrom(data.pos, opponent.pos);
		}
		return stepToward(data.pos, data.sw);
	}

	private Dir takeSeekingTurn(GameData data) {
		Pos target = data.inactivePlayer;
		if (target == null) {
			State opponent = otherVisiblePlayer(data);
			if (opponent != null) {
				target = opponent.pos;
			}
		}
		if (target != null) {
			wanderTurnsLeft = 0;
			return stepToward(data.pos, target);
		}
		return wander(data.pos);
	}

	/** The other human player in {@code visiblePlayers}, if any - i.e. not Ben. */
	private State otherVisiblePlayer(GameData data) {
		for (Entry<String, State> entry : data.visiblePlayers.entrySet()) {
			if (!entry.getKey().equals("Ben")) {
				return entry.getValue();
			}
		}
		return null;
	}

	private static int manhattan(Pos a, Pos b) {
		return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
	}

	private Dir wander(Pos pos) {
		List<Dir> moves = new ArrayList<Dir>(map.possibleMoves(pos));
		moves.remove(Dir.NONE);
		if (moves.isEmpty()) {
			return Dir.NONE;
		}
		if (wanderTurnsLeft > 0 && moves.contains(wanderDir)) {
			wanderTurnsLeft--;
			return wanderDir;
		}
		wanderDir = moves.get((int) (Math.random() * moves.size()));
		wanderTurnsLeft = WANDER_MOMENTUM_TURNS;
		return wanderDir;
	}

	/** The single immediate move that most shortens the BFS path to {@code target}. */
	private Dir stepToward(Pos from, Pos target) {
		return bestStep(from, target, true);
	}

	/** The single immediate move that most lengthens the BFS path to {@code threat}. */
	private Dir stepAwayFrom(Pos from, Pos threat) {
		return bestStep(from, threat, false);
	}

	private Dir bestStep(Pos from, Pos target, boolean towards) {
		if (from.equals(target)) {
			return Dir.NONE;
		}
		// Collect every direction tied for best, then pick randomly among
		// them - picking the first one found would otherwise always favor
		// whichever direction Dir happens to declare first (SOUTH, then
		// WEST, then NORTH, then EAST), systematically hugging one side of
		// the map instead of using all the open space actually available.
		List<Dir> best = new ArrayList<Dir>();
		int bestDist = towards ? Integer.MAX_VALUE : -1;
		for (Dir dir : map.possibleMoves(from)) {
			if (dir == Dir.NONE) continue;
			int dist = bfsDistance(from.move(dir), target);
			if (dist < 0) continue;
			if ((towards && dist < bestDist) || (!towards && dist > bestDist)) {
				bestDist = dist;
				best.clear();
				best.add(dir);
			} else if (dist == bestDist) {
				best.add(dir);
			}
		}
		if (best.isEmpty()) {
			return Dir.NONE;
		}
		return best.get((int) (Math.random() * best.size()));
	}

	/** BFS shortest-path distance, or -1 if {@code end} is unreachable from {@code start}. */
	private int bfsDistance(Pos start, Pos end) {
		if (start.equals(end)) {
			return 0;
		}
		Queue<Pos> frontier = new LinkedList<Pos>();
		Set<Pos> visited = new HashSet<Pos>();
		frontier.add(start);
		visited.add(start);
		int dist = 0;
		while (!frontier.isEmpty()) {
			dist++;
			int levelSize = frontier.size();
			for (int i = 0; i < levelSize; i++) {
				Pos cur = frontier.remove();
				for (Dir dir : map.possibleMoves(cur)) {
					if (dir == Dir.NONE) continue;
					Pos next = cur.move(dir);
					if (next.equals(end)) {
						return dist;
					}
					if (visited.add(next)) {
						frontier.add(next);
					}
				}
			}
		}
		return -1;
	}

	@Override
	public String getName() {
		return name;
	}
}
