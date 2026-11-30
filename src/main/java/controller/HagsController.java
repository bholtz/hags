package controller;

import java.awt.Dimension;

import model.*;
import graphics.*;
import view.GameAnimator;

import acm.program.GraphicsProgram;

/**
 * The GUI entry point. Requires a display (Swing/ACM) - for headless
 * bot-vs-bot runs or automated grading, use {@link HagsSimulator} instead.
 *
 * <p>This class is intentionally a thin ACM adapter: it owns nothing about
 * how a turn is played or how the game ends (that's {@code model.HagsModel})
 * and nothing about the generic per-turn loop (that's
 * {@code view.GameAnimator}). All it does is build an ACM window, wrap it in
 * {@link HagsGraphics} (the ACM implementation of {@code view.GameView}), and
 * hand both to {@code GameAnimator}. A new front end - a browser view, a 3D
 * renderer - is a new {@code GameView} implementation plus a small adapter
 * like this one; it never requires changing {@code model} or {@code util}.
 *
 * <p>{@code model} is built here in the constructor, not in {@link #init},
 * because ACM's {@code Program} (which this extends, by way of
 * {@code GraphicsProgram}) is itself a {@code JApplet} wrapped in a plain
 * AWT {@code Frame} for standalone use, and it sizes that frame from
 * {@link #getPreferredSize()} <em>before</em> calling {@code init()}. Trying
 * to size the window from inside {@code init()} (e.g. the previous
 * {@code this.resize(graphics.getDimension())}) is too late: the frame is
 * already built at that point, so anything the map draws past its default
 * size gets silently clipped.
 */
@SuppressWarnings("serial")
public class HagsController extends GraphicsProgram {

	private static final long DISPLAY_PAUSE = 20;
	private final HagsModel model;
	private HagsGraphics graphics;
	private HumanPlayer playerOne, playerTwo;

	public HagsController() {
		// Swap these for your own HumanPlayer subclasses to watch them play.
		playerTwo = new RandomPlayer();
		playerOne = new DummyPlayer();
		model = new HagsModel(playerOne, playerTwo);
	}

	@Override
	public Dimension getPreferredSize() {
		return HagsGraphics.computeDimension(model.getMap());
	}

	public void init() {
		setTitle("HAGS!");
		graphics = new HagsGraphics(this.getGCanvas());
		graphics.init(model);
	}

	/**
	 * Hands off to {@link GameAnimator} for the actual per-turn loop - this
	 * class only supplies the model, the view, and how this ACM program
	 * pauses between frames.
	 */
	public void run() {
		GameAnimator.play(model, graphics, DISPLAY_PAUSE, this::pause);
	}

	public static void main(String[] args) {
		(new HagsController()).start();
	}
}
