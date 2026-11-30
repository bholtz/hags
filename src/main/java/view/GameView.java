package view;

import model.HagsModel;

/**
 * The contract a HAGS front end implements to watch a game as it's played,
 * independent of any particular rendering technology. {@code model.HagsModel}
 * never references this package or any implementation of it - a view is
 * purely an observer, driven from the outside (see {@link GameAnimator} for
 * the reusable paced loop that {@code controller.HagsController} uses).
 *
 * <p>To add a new front end (a browser-based view, a 3D renderer, a terminal
 * ASCII view, ...), implement this interface - nothing in {@code model} or
 * {@code util} needs to change. A rendering technology that can't fit this
 * exact lifecycle (for instance, a browser view that pushes state to a
 * long-lived page over a socket instead of drawing synchronously) can still
 * reuse the plain data already defined for the JSON replay log in
 * {@code controller.HagsSimulator} as its wire format, as {@code
 * viewer/replay.html} does for recorded games.
 */
public interface GameView {

	/**
	 * Called exactly once, after the view's underlying surface (a window, a
	 * canvas, a socket, ...) exists but before any {@link #render} call, so
	 * the view can read the model's static layout (map size, starting
	 * positions) to finish setting itself up - e.g. sizing a window to fit
	 * the map. Constructing that surface itself is deliberately outside this
	 * interface, since it's inherently technology-specific (an ACM
	 * {@code GCanvas}, an HTML page, a 3D scene graph, ...); see
	 * {@code graphics.HagsGraphics} for how the ACM view handles it.
	 */
	void init(HagsModel model);

	/** Called once per turn to reflect the model's current state. */
	void render(HagsModel model);

	/** Called exactly once, after the game has ended. */
	void showWinner(String winner);
}
