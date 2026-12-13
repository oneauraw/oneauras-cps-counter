package lol.oneaura.cpscounter;

/** One per Minecraft API range (lol.oneaura.cpscounter.mcXXXX.Impl), picked at startup by {@link CpsCounter}. */
public interface Platform {
	/** Registers HUD rendering, the client tick hook and the /cpscounter command. */
	void init();

	/** Creates the click GUI screen. {@code parent} is a Minecraft Screen or null. */
	Object createScreen(Object parent);
}
