package lol.oneaura.cpscounter;

import java.nio.file.Path;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;

/** Client entrypoint: loads the config and hands off to the adapter for the running Minecraft version. */
public final class CpsCounter implements ClientModInitializer {
	public static final String MOD_ID = "oneauras-cps-counter";
	public static final String COMMAND = "cpscounter";
	/** Keybind translation keys (lang/en_us.json). 1.21 - 1.21.8 name the category by this key; later versions by a
	 * {@code MOD_ID:main} id, which Minecraft turns into {@code key.category.<MOD_ID>.main}. */
	public static final String KEY_SETTINGS = "key." + MOD_ID + ".settings", KEY_CATEGORY = "key.categories." + MOD_ID;

	private static Path configFile;
	private static ModConfig config;
	private static Platform platform;
	private static boolean openRequested;

	@Override
	public void onInitializeClient() {
		configFile = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json");
		config = ModConfig.load(configFile);
		platform = loadPlatform();
		platform.init();
	}

	public static ModConfig config() {
		return config;
	}

	public static void save() {
		config.save(configFile);
	}

	public static Platform platform() {
		return platform;
	}

	/** From the /cpscounter command: chat closes itself right after running it, so the GUI opens on the next tick. */
	public static void requestOpen() {
		openRequested = true;
	}

	/** Called every client tick up to 26.2 (GLFW input). Returns true when the GUI should be opened now. */
	public static boolean tick(long glfwWindow) {
		GlfwClicks.hook(glfwWindow);
		return tick();
	}

	/** Called every client tick from 26.3 (SDL input; those adapters feed {@link Cps} themselves). */
	public static boolean tick() {
		boolean open = openRequested;
		openRequested = false;
		return open;
	}

	private static Platform loadPlatform() {
		Version mc = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion();
		String module = atLeast(mc, "26.4") ? "mc264" : atLeast(mc, "26.3") ? "mc263" : atLeast(mc, "26.2") ? "mc262" : atLeast(mc, "26.1") ? "mc261" : atLeast(mc, "1.21.9") ? "mc1219" : atLeast(mc, "1.21.6") ? "mc1216" : "mc1210";
		try {
			return (Platform) Class.forName("lol.oneaura.cpscounter." + module + ".Impl").getDeclaredConstructor().newInstance();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("oneaura's cps counter has no adapter for Minecraft " + mc.getFriendlyString(), e);
		}
	}

	private static boolean atLeast(Version version, String min) {
		try {
			return version.compareTo(Version.parse(min)) >= 0;
		} catch (VersionParsingException e) {
			throw new IllegalStateException(e);
		}
	}
}
