package lol.oneaura.cpscounter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LogicTest {
	@Test
	void countsOnlyTheLastSecond() {
		long now = System.nanoTime();
		Cps.press(0, now - 1_500_000_000L); // expired
		Cps.press(0, now - 500_000_000L);
		Cps.press(0, now);
		Cps.press(1, now);
		assertEquals(2, Cps.left());
		assertEquals(1, Cps.right());
	}

	@Test
	void hsvRoundTripsEverySwatch() {
		float[] hsv = new float[3];
		for (int rgb : new int[]{0x000000, 0x0000AA, 0x00AA00, 0xFFAA00, 0x555555, 0x55FFFF, 0xFF55FF, 0xFFFFFF, 0x8CFF3F}) {
			Colors.toHsv(rgb, hsv);
			assertEquals(0xFF000000 | rgb, Colors.hsv(hsv[0], hsv[1], hsv[2]), Integer.toHexString(rgb));
		}
	}

	@Test
	void formatsEachMode() {
		ModConfig c = new ModConfig();
		c.prefix = "[";
		c.suffix = "]";
		c.separator = "/";
		int l = Cps.left(), r = Cps.right();
		c.mode = ModConfig.Mode.BOTH;
		Hud.Line both = Hud.line(c);
		assertEquals("[" + l + "/" + r + "]", both.text());
		assertEquals("/", both.text().substring(both.sepFrom(), both.sepTo()));
		c.mode = ModConfig.Mode.COMBINED;
		Hud.Line combined = Hud.line(c);
		assertEquals("[" + (l + r) + "]", combined.text());
		assertEquals(combined.sepFrom(), combined.sepTo());
	}

	@Test
	void repairsBrokenConfig() {
		ModConfig c = new ModConfig();
		c.mode = null;
		c.suffix = null;
		c.prefix = "x".repeat(100);
		c.scale = Float.NaN;
		c.x = 7;
		c.padding = -3;
		c.validate();
		assertEquals(ModConfig.Mode.BOTH, c.mode);
		assertEquals("", c.suffix);
		assertEquals(ModConfig.MAX_TEXT, c.prefix.length());
		assertEquals(1f, c.scale);
		assertEquals(1f, c.x);
		assertEquals(0, c.padding);
	}

	@Test
	void configRoundTripsAndSurvivesBadFiles(@TempDir Path dir) throws Exception {
		Path file = dir.resolve("sub/config.json");
		assertEquals(new ModConfig().suffix, ModConfig.load(file).suffix); // missing file: defaults

		ModConfig c = new ModConfig();
		c.mode = ModConfig.Mode.COMBINED;
		c.separator = " / ";
		c.separatorColor = 0x80123456;
		c.x = 0.25f;
		c.save(file);
		ModConfig back = ModConfig.load(file);
		assertEquals(ModConfig.Mode.COMBINED, back.mode);
		assertEquals(" / ", back.separator);
		assertEquals(0x80123456, back.separatorColor);
		assertEquals(0.25f, back.x);

		Files.writeString(file, "{\"mode\": \"NOPE\", \"suffix\": \"!\"}"); // partial file, unknown enum
		back = ModConfig.load(file);
		assertEquals(ModConfig.Mode.BOTH, back.mode);
		assertEquals("!", back.suffix);
		assertEquals(new ModConfig().prefix, back.prefix);

		Files.writeString(file, "{ not json");
		assertEquals(new ModConfig().suffix, ModConfig.load(file).suffix);
		Files.writeString(file, "");
		assertEquals(new ModConfig().suffix, ModConfig.load(file).suffix);
	}
}
