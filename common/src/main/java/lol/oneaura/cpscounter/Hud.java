package lol.oneaura.cpscounter;

/** Draws the counter; shared by the in-game HUD, the drag editor and the GUI preview. */
public final class Hud {
	private Hud() {
	}

	/** The counter's text; chars [sepFrom, sepTo) are the separator (empty outside Both mode). */
	record Line(String text, int sepFrom, int sepTo) {
	}

	/** In-game entry point, called by the adapters' HUD hook. */
	public static void render(Gfx g, int screenW, int screenH) {
		ModConfig c = CpsCounter.config();
		if (!c.enabled) return;
		Line line = line(c);
		int[] r = rect(g, c, line.text(), screenW, screenH);
		draw(g, c, line, r[0], r[1], c.scale, 1f);
	}

	static Line line(ModConfig c) {
		int l = Cps.left(), r = Cps.right();
		if (c.mode == ModConfig.Mode.BOTH) {
			String head = c.prefix + l;
			return new Line(head + c.separator + r + c.suffix, head.length(), head.length() + c.separator.length());
		}
		int value = c.mode == ModConfig.Mode.LEFT ? l : c.mode == ModConfig.Mode.RIGHT ? r : l + r;
		return new Line(c.prefix + value + c.suffix, 0, 0);
	}

	/** Unscaled box size. The font's advance includes 1px spacing after the last glyph, hence the -1. */
	static int boxW(Gfx g, ModConfig c, String text) {
		return g.width(text) + c.padding * 2 - 1;
	}

	static int boxH(ModConfig c) {
		return 8 + c.padding * 2;
	}

	/** On-screen {x, y, w, h} of the counter at its configured position. */
	static int[] rect(Gfx g, ModConfig c, String text, int screenW, int screenH) {
		int w = Math.round(boxW(g, c, text) * c.scale), h = Math.round(boxH(c) * c.scale);
		int x = Math.round(c.x * Math.max(0, screenW - w)), y = Math.round(c.y * Math.max(0, screenH - h));
		return new int[]{x, y, w, h};
	}

	/** Draws the counter with its top-left corner at (x, y). */
	static void draw(Gfx g, ModConfig c, Line line, float x, float y, float scale, float alpha) {
		String text = line.text();
		int w = boxW(g, c, text), h = boxH(c), p = c.padding;
		g.push();
		g.translate(x, y);
		g.scale(scale);
		if (c.background) g.fill(0, 0, w, h, Colors.fade(c.backgroundColor, alpha));
		if (c.border) {
			int b = Colors.fade(c.borderColor, alpha);
			g.fill(0, 0, w, 1, b);
			g.fill(0, h - 1, w, h, b);
			g.fill(0, 1, 1, h - 1, b);
			g.fill(w - 1, 1, w, h - 1, b);
		}
		float time = System.currentTimeMillis() % 1_000_000L * c.rainbowSpeed / 3000f;
		// runs: before the separator, the separator, after it; rainbow text goes one codepoint at a time
		for (int i = 0, cx = p, n = 0; i < text.length(); ) {
			boolean sep = i >= line.sepFrom() && i < line.sepTo();
			int end = sep ? line.sepTo() : c.rainbow ? text.offsetByCodePoints(i, 1) : i < line.sepFrom() ? line.sepFrom() : text.length();
			String run = text.substring(i, end);
			int color = sep ? c.separatorColor : c.rainbow ? c.textColor & 0xFF000000 | Colors.hsv(time - n++ * 0.04f, 0.6f, 1f) & 0xFFFFFF : c.textColor;
			int a = Math.round((color >>> 24) * alpha);
			if (a > 3) g.text(run, cx, p, a << 24 | color & 0xFFFFFF, c.shadow); // below 4, pre-1.21.6 fonts treat alpha as opaque
			cx += g.width(run);
			i = end;
		}
		g.pop();
	}
}
