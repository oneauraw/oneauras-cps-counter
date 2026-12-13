package lol.oneaura.cpscounter.mc264;

import lol.oneaura.cpscounter.Cps;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_EventFilter;

/** 26.3+ moved input from GLFW to SDL3: an event watch sees every mouse press as SDL queues it, before Minecraft does. */
final class SdlClicks {
	private static SDL_EventFilter watch; // held so the native callback isn't garbage collected

	private SdlClicks() {
	}

	/** Called every client tick; SDL is only initialized once the window exists, so this retries until it works. */
	static void hook() {
		if (watch != null) return;
		SDL_EventFilter filter = SDL_EventFilter.create((userdata, event) -> {
			SDL_Event e = SDL_Event.create(event);
			if (e.type() == SDLEvents.SDL_EVENT_MOUSE_BUTTON_DOWN) {
				int button = e.button().button();
				if (button == SDLMouse.SDL_BUTTON_LEFT) Cps.press(Cps.LEFT_BUTTON, System.nanoTime());
				else if (button == SDLMouse.SDL_BUTTON_RIGHT) Cps.press(Cps.RIGHT_BUTTON, System.nanoTime());
			}
			return true; // ignored for watches
		});
		if (SDLEvents.SDL_AddEventWatch(filter, 0)) watch = filter;
		else filter.free();
	}
}
