package lol.oneaura.cpscounter;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.LoggerFactory;

/** Settings, stored as JSON. Gson ships with every Minecraft version, so this needs no config library. */
public class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	public static final int MAX_TEXT = 24;
	public static final float DEFAULT_X = 0.01f, DEFAULT_Y = 0.02f, MIN_SCALE = 0.5f, MAX_SCALE = 3f;

	public enum Mode {
		LEFT("Left"), RIGHT("Right"), BOTH("Both"), COMBINED("Combined");

		public final String label;

		Mode(String label) {
			this.label = label;
		}

		public Mode next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	public boolean enabled = true;
	public Mode mode = Mode.BOTH;
	public String prefix = "";
	public String suffix = " CPS";
	public String separator = " | ";
	public float scale = 1f;
	public int padding = 3;
	public boolean shadow = true;
	public int textColor = 0xFFFFFFFF;
	public int separatorColor = 0xFFAAAAAA;
	public boolean rainbow = false;
	public float rainbowSpeed = 1f;
	public boolean background = false;
	public int backgroundColor = 0x80000000;
	public boolean border = false;
	public int borderColor = 0xFFFFFFFF;
	public boolean snap = true;
	/** Position as a fraction of the free space, so the counter stays put across resolutions and GUI scales. */
	public float x = DEFAULT_X;
	public float y = DEFAULT_Y;

	/** Reads the file; missing keys keep their defaults. A missing or unreadable file gives the defaults. */
	public static ModConfig load(Path file) {
		ModConfig c = null;
		try (Reader in = Files.newBufferedReader(file)) {
			c = GSON.fromJson(in, ModConfig.class);
		} catch (NoSuchFileException e) {
			// first launch
		} catch (IOException | JsonParseException e) {
			LoggerFactory.getLogger(CpsCounter.MOD_ID).warn("Couldn't read {}, using the default settings", file, e);
		}
		if (c == null) c = new ModConfig(); // also for an empty file
		c.validate();
		return c;
	}

	/** Writes to a temporary file first so a crash mid-write can't leave a half-written config. */
	public void save(Path file) {
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(this));
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			LoggerFactory.getLogger(CpsCounter.MOD_ID).error("Couldn't save {}", file, e);
		}
	}

	/** The config file is user-editable: repair anything that would break rendering. */
	void validate() {
		if (mode == null) mode = Mode.BOTH;
		prefix = clean(prefix);
		suffix = clean(suffix);
		separator = clean(separator);
		scale = clamp(scale, MIN_SCALE, MAX_SCALE, 1f);
		rainbowSpeed = clamp(rainbowSpeed, 0.1f, 5f, 1f);
		x = clamp(x, 0f, 1f, DEFAULT_X);
		y = clamp(y, 0f, 1f, DEFAULT_Y);
		padding = Math.max(0, Math.min(8, padding));
	}

	private static String clean(String s) {
		return s == null ? "" : s.length() > MAX_TEXT ? s.substring(0, MAX_TEXT) : s;
	}

	static float clamp(float v, float min, float max, float fallback) {
		return Float.isNaN(v) ? fallback : Math.max(min, Math.min(max, v));
	}
}
