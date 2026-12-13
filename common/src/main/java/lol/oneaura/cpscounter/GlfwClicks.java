package lol.oneaura.cpscounter;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWMouseButtonCallback;

/**
 * Up to 26.2: wraps the game's GLFW mouse button callback. A mixin into MouseHandler would need a different target per
 * version (its signature changed in 1.21.9 and 26.x is unobfuscated); GLFW is the same everywhere. Kept apart from
 * {@link Cps} so nothing loads GLFW classes on 26.3+, which has no GLFW.
 */
final class GlfwClicks {
	private static GLFWMouseButtonCallback hook;
	private static GLFWMouseButtonCallback vanilla;
	private static long hookedWindow;

	private GlfwClicks() {
	}

	/** Called every client tick; only does work the first time it sees a window. */
	static void hook(long window) {
		if (window == 0 || window == hookedWindow) return;
		hookedWindow = window;
		hook = GLFWMouseButtonCallback.create((w, button, action, mods) -> {
			// GLFW numbers left 0 and right 1, same as Cps
			if (action == GLFW.GLFW_PRESS) Cps.press(button, System.nanoTime());
			if (vanilla != null) vanilla.invoke(w, button, action, mods);
		});
		vanilla = GLFW.glfwSetMouseButtonCallback(window, hook);
	}
}
