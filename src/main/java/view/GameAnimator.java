package view;

import java.util.function.LongConsumer;

import model.HagsModel;

/**
 * Drives a paced, per-turn animation loop against any {@link GameView},
 * independent of rendering technology - this is what lets
 * {@code controller.HagsController} stay a thin ACM adapter, and lets a
 * future front end (a browser view, a 3D renderer, ...) reuse the exact same
 * turn-by-turn pacing without duplicating it.
 */
public final class GameAnimator {

	private GameAnimator() {}

	/**
	 * Runs turns against {@code model} until it has a winner, rendering to
	 * {@code view} before and after each turn with a {@code pauseMillis}
	 * pause (via {@code pauser}, so each technology can pause however fits
	 * it - e.g. an ACM {@code Program}'s own {@code pause} method). The
	 * caller must have already called {@code view.init(model)} - this method
	 * only drives the per-turn loop, since initialization may need to happen
	 * before other technology-specific setup (e.g. sizing a window to the
	 * view's reported dimensions).
	 *
	 * @return the winner's name, as reported by {@link HagsModel#getWinner}
	 */
	public static String play(HagsModel model, GameView view, long pauseMillis, LongConsumer pauser) {
		String winner;
		while (true) {
			view.render(model);
			pauser.accept(pauseMillis);
			winner = model.getWinner();
			if (winner != null) break;
			model.nextTurn();
			pauser.accept(pauseMillis);
		}
		view.showWinner(winner);
		return winner;
	}
}
