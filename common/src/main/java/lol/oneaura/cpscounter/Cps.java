package lol.oneaura.cpscounter;

import java.util.ArrayDeque;

/** Counts mouse button presses during the last second. Fed by GlfwClicks (up to 26.2) or the SDL adapters' SdlClicks (26.3+). */
public final class Cps {
	public static final int LEFT_BUTTON = 0, RIGHT_BUTTON = 1;
	private static final long SECOND = 1_000_000_000L;
	private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
	private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();

	private Cps() {
	}

	/** {@code button} is {@link #LEFT_BUTTON} or {@link #RIGHT_BUTTON}; anything else is ignored. */
	public static void press(int button, long now) {
		if (button == LEFT_BUTTON) add(LEFT, now);
		else if (button == RIGHT_BUTTON) add(RIGHT, now);
	}

	public static int left() {
		return count(LEFT, System.nanoTime());
	}

	public static int right() {
		return count(RIGHT, System.nanoTime());
	}

	private static void add(ArrayDeque<Long> presses, long now) {
		presses.addLast(now);
		count(presses, now); // prune even while nothing reads the counter
	}

	static int count(ArrayDeque<Long> presses, long now) {
		while (!presses.isEmpty() && now - presses.peekFirst() >= SECOND) presses.pollFirst();
		return presses.size();
	}
}
