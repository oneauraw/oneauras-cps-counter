package lol.oneaura.cpscounter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;


/**
 * The /cpscounter screen, drawn with plain fills and text so every Minecraft version shares it.
 * Immediate mode: render() draws the widgets and records hit boxes that the next input event uses.
 * Hit boxes live in panel space (unscaled panel pixels); input is mapped into it with the last frame's transform.
 */
public final class ClickGui {
	/** The input codes ClickGui understands. They are GLFW's, so adapters up to 26.2 pass theirs straight through; 26.3+ (SDL) translate. */
	public static final int MOUSE_LEFT = 0, MOUSE_RIGHT = 1;
	public static final int KEY_ESCAPE = 256, KEY_ENTER = 257, KEY_TAB = 258, KEY_BACKSPACE = 259, KEY_KP_ENTER = 335;
	private static final int LIME = 0xFF8CFF3F, LIME_MID = 0xFF5ED11F, LIME_DARK = 0xFF2F7D12, LIME_DEEP = 0xFF1C4A0B;
	private static final int BG = 0xFF121812, ROW = 0xFF1A221A, ROW_HOVER = 0xFF243224, EDGE = 0xFF060906, FIELD = 0xFF080B08;
	private static final int TEXT = 0xFFEAFFE0, TEXT_DIM = 0xFF86A07F, CLOSE_RED = 0xFFC42B2B;

	private static final int PW = 340, PH = 222, HEADER = 22, TAB_Y = 26, TAB_H = 15, TOP = 47, ROW_H = 18, STEP = 20, HINT = 13;
	private static final int COL_X = 8, COL_W = 206, PREV_X1 = 222, PREV_X2 = PW - 8, PREV_Y2 = PH - HINT - 6;
	// Two animation speeds for everything: TRANSITION for state changes (open/close, move mode, tab switch: 0.2s ease-out,
	// sliding SLIDE px), SMOOTH for hover and selection feedback.
	private static final float TRANSITION = 5f, SMOOTH = 20f;
	private static final int SLIDE = 8, SNAP_PX = 6;
	// snap lines as position fractions: near edge (the default inset), center, far edge; an edge on both axes is a corner
	private static final float[] SNAP_X = {ModConfig.DEFAULT_X, 0.5f, 1 - ModConfig.DEFAULT_X};
	private static final float[] SNAP_Y = {ModConfig.DEFAULT_Y, 0.5f, 1 - ModConfig.DEFAULT_Y};
	private static final String[] TABS = {"General", "Colors", "Text", "Position"};
	private static final String[] TARGETS = {"Text", "Separator", "Background", "Border"};
	private static final String[][] STYLES = {{"", " CPS"}, {"CPS: ", ""}, {"[", "]"}, {"", " c/s"}};
	private static final int[] SWATCHES = {0xFF000000, 0xFF0000AA, 0xFF00AA00, 0xFF00AAAA, 0xFFAA0000, 0xFFAA00AA, 0xFFFFAA00, 0xFFAAAAAA,
			0xFF555555, 0xFF5555FF, 0xFF55FF55, 0xFF55FFFF, 0xFFFF5555, 0xFFFF55FF, 0xFFFFFF55, 0xFFFFFFFF};
	private static final String[] CROSS = {"XX....XX", "XXX..XXX", ".XXXXXX.", "..XXXX..", "..XXXX..", ".XXXXXX.", "XXX..XXX", "XX....XX"};
	private static final String[] MOUSE = {".XXXXX.", "XLLX..X", "XLLX..X", "XLLX..X", "XXXXXXX", "X.....X", "X.....X", "X.....X", "X.....X", ".XXXXX."};

	private record Hit(String id, int x1, int y1, int x2, int y2, Runnable click, Consumer<Float> slide) {
		boolean contains(double x, double y) {
			return x >= x1 && y >= y1 && x < x2 && y < y2;
		}

		/** Slider position; slider hit boxes extend 3px past each end of the track. */
		float frac(double x) {
			return Colors.clamp01((float) ((x - x1 - 3) / (x2 - x1 - 6)));
		}
	}

	private final ModConfig cfg = CpsCounter.config();
	private final Map<String, Float> anims = new HashMap<>();
	private final List<Hit> hits = new ArrayList<>();
	private final float[] hsv = new float[3];
	private long lastFrame = System.nanoTime();
	private float dt, alpha = 1, open, move, tabAnim = 1;
	private boolean closing, moving, draggingHud, interactive;
	private int tab, colorTarget, hsvTarget = -1, hsvRgb, screenW, screenH, pmx, pmy, snapX = -1, snapY = -1;
	private double mx, my, grabX, grabY;
	private float panelX, panelY, panelScale = 1;
	private int[] hud = new int[4], banner = new int[4];
	private String focus, hint;
	private Hit slider;
	private Gfx gfx; // the current frame's, for text widths

	// ---------------------------------------------------------------- lifecycle

	/** Starts the close animation; the screen switches away once {@link #isClosed()} is true. */
	public void close() {
		closing = true;
		moving = false;
		focus = null;
		slider = null;
		draggingHud = false;
	}

	public boolean isClosed() {
		return closing && open <= 0;
	}

	// ---------------------------------------------------------------- rendering

	public void render(Gfx g, int mouseX, int mouseY, int width, int height) {
		long now = System.nanoTime();
		dt = Math.min((now - lastFrame) / 1e9f, 0.1f);
		lastFrame = now;
		gfx = g;
		screenW = width;
		screenH = height;
		mx = mouseX;
		my = mouseY;

		open = approach(open, closing ? 0 : 1);
		move = approach(move, moving ? 1 : 0);
		tabAnim = approach(tabAnim, 1);
		float shown = ease(open);

		alpha = 1;
		fill(g, 0, 0, width, height, Colors.fade(0x80000000, shown * (1 - 0.6f * ease(move))));
		drawHud(g, shown);

		g.layer();
		hits.clear();
		hint = null;
		float visible = shown * (1 - ease(move));
		if (visible > 0.01f) drawPanel(g, visible);
		if (move > 0.01f) drawBanner(g, ease(move) * shown);
		alpha = 1;
	}

	/** The counter at its real position: drawn here (the HUD hook skips it while this screen is open) so it can be dragged. */
	private void drawHud(Gfx g, float shown) {
		Hud.Line line = Hud.line(cfg);
		hud = Hud.rect(g, cfg, line.text(), screenW, screenH);
		// stays solid while enabled so it doesn't flicker when the in-game HUD takes over after closing
		Hud.draw(g, cfg, line, hud[0], hud[1], cfg.scale, cfg.enabled ? 1f : 0.45f * shown);

		boolean hover = !closing && !overPanel(mx, my) && inside(hud, mx, my);
		float h = anim("hud", hover || draggingHud || moving ? 1 : 0) * shown;
		if (h > 0.01f) dashedRect(g, hud[0] - 2, hud[1] - 2, hud[0] + hud[2] + 2, hud[1] + hud[3] + 2, Colors.fade(LIME, h));
		if (draggingHud && snapX >= 0) dashedLine(g, guide(snapX, hud[0], hud[2], screenW), true, Colors.fade(LIME, 0.8f));
		if (draggingHud && snapY >= 0) dashedLine(g, guide(snapY, hud[1], hud[3], screenH), false, Colors.fade(LIME, 0.8f));
	}

	private void drawPanel(Gfx g, float visible) {
		// slides by fractions of a GUI pixel: the GUI scale is a whole number, so that is still whole screen pixels (crisp, and
		// smooth instead of SLIDE steps); at rest it sits on whole GUI pixels
		panelScale = Math.min(1f, Math.min((screenW - 12f) / PW, (screenH - 12f) / PH));
		panelX = Math.round((screenW - PW * panelScale) / 2f);
		panelY = Math.round((screenH - PH * panelScale) / 2f) + (1 - visible) * SLIDE;
		pmx = (int) Math.floor((mx - panelX) / panelScale);
		pmy = (int) Math.floor((my - panelY) / panelScale);
		interactive = !closing && !moving && slider == null && !draggingHud && overPanel(mx, my);

		alpha = visible;
		g.push();
		g.translate(panelX, panelY);
		g.scale(panelScale);

		fill(g, -1, -1, PW + 1, PH + 1, EDGE);
		fill(g, 0, 0, PW, PH, BG);
		drawHeader(g);
		drawTabs(g);

		float t = ease(tabAnim);
		alpha = visible * t;
		g.push();
		g.translate((1 - t) * SLIDE, 0);
		switch (tab) {
			case 0 -> general(g, COL_X);
			case 1 -> colors(g, COL_X);
			case 2 -> texts(g, COL_X);
			default -> position(g, COL_X);
		}
		g.pop();
		alpha = visible;

		drawPreview(g);
		drawHintBar(g);
		g.pop();
	}

	private void drawHeader(Gfx g) {
		noise(g, 0, 0, PW, HEADER, 6, 0xFF2A6E10, 0xFF31801A, 0xFF235E0D, 0);
		fill(g, 0, 0, PW, 1, LIME_MID);
		fill(g, 0, HEADER - 1, PW, HEADER, EDGE);
		sprite(g, MOUSE, 8, 6, TEXT, LIME);
		text(g, "oneaura's cps counter", 19, 7, TEXT, true);

		int bx = PW - 18, by = 4;
		boolean hover = hover(bx, by, bx + 14, by + 14);
		bevel(g, bx, by, bx + 14, by + 14, Colors.mix(0xFF1D4A0E, CLOSE_RED, anim("close", hover ? 1 : 0)));
		sprite(g, CROSS, bx + 3, by + 3, TEXT, TEXT); // 8px cross, 3px margins: centered in the 14px button
		hits.add(new Hit("close", bx, by, bx + 14, by + 14, this::close, null));
		if (hover) hint = "Close (Esc)";
	}

	private void drawTabs(Gfx g) {
		int x = COL_X;
		for (int i = 0; i < TABS.length; i++) {
			int w = width(TABS[i]) + 14, fi = i;
			boolean selected = i == tab, hover = hover(x, TAB_Y, x + w, TAB_Y + TAB_H);
			float h = anim("tab" + i, selected ? 1 : hover ? 0.45f : 0);
			bevel(g, x, TAB_Y, x + w, TAB_Y + TAB_H, Colors.mix(ROW, LIME_DARK, h));
			text(g, TABS[i], x + 7, TAB_Y + 4, Colors.mix(TEXT_DIM, TEXT, h), selected);
			hits.add(new Hit("tab" + i, x, TAB_Y, x + w, TAB_Y + TAB_H, () -> selectTab(fi), null));
			x += w + 3;
		}
	}

	private void selectTab(int i) {
		if (i == tab) return;
		tab = i;
		tabAnim = 0;
		focus = null;
	}

	// ---------------------------------------------------------------- tabs

	private void general(Gfx g, int x) {
		int y = TOP;
		toggle(g, "enabled", x, y, "Enabled", "Show the counter on your HUD", cfg.enabled, v -> cfg.enabled = v);
		y += STEP;
		cycle(g, "mode", x, y, "Mode", "Left clicks, right clicks, both side by side, or the sum", cfg.mode.label, () -> cfg.mode = cfg.mode.next());
		y += STEP;
		float range = ModConfig.MAX_SCALE - ModConfig.MIN_SCALE;
		slider(g, "scale", x, y, "Scale", "Size of the counter", (cfg.scale - ModConfig.MIN_SCALE) / range,
				String.format(Locale.ROOT, "%.2fx", cfg.scale), f -> cfg.scale = Math.round((ModConfig.MIN_SCALE + f * range) * 20) / 20f, null);
		y += STEP;
		slider(g, "padding", x, y, "Padding", "Space between the text and the box edge", cfg.padding / 8f,
				cfg.padding + "px", f -> cfg.padding = Math.round(f * 8), null);
		y += STEP;
		toggle(g, "shadow", x, y, "Text shadow", "Draw the text with a drop shadow", cfg.shadow, v -> cfg.shadow = v);
	}

	private void colors(Gfx g, int x) {
		int y = TOP, labels = 0, gap = 2;
		for (String t : TARGETS) labels += width(t);
		int pad = (COL_W - gap * (TARGETS.length - 1) - labels) / TARGETS.length; // same padding around every label
		for (int i = 0, bx = x; i < TARGETS.length; i++) {
			int bx2 = i == TARGETS.length - 1 ? x + COL_W : bx + width(TARGETS[i]) + pad, fi = i;
			button(g, "target" + i, bx, y, bx2, y + ROW_H, TARGETS[i],
					"Edit the " + TARGETS[i].toLowerCase(Locale.ROOT) + " color", colorTarget == i, () -> colorTarget = fi);
			bx = bx2 + gap;
		}
		y += STEP;
		switch (colorTarget) {
			case 0 -> toggle(g, "rainbow", x, y, "Rainbow", "Animated chroma text", cfg.rainbow, v -> cfg.rainbow = v);
			case 1 -> text(g, "Only shown in Both mode", x + 2, y + 5, TEXT_DIM, false);
			case 2 -> toggle(g, "background", x, y, "Show background", "Box behind the text", cfg.background, v -> cfg.background = v);
			default -> toggle(g, "border", x, y, "Show border", "Outline around the box", cfg.border, v -> cfg.border = v);
		}
		y += STEP;
		if (colorTarget == 0 && cfg.rainbow) {
			slider(g, "speed", x, y, "Speed", "How fast the rainbow scrolls", (cfg.rainbowSpeed - 0.1f) / 4.9f,
					String.format(Locale.ROOT, "%.1fx", cfg.rainbowSpeed), f -> cfg.rainbowSpeed = Math.round((0.1f + f * 4.9f) * 10) / 10f, null);
			return;
		}

		syncHsv();
		int color = color(colorTarget), rgb = color & 0xFFFFFF;
		for (int i = 0; i < SWATCHES.length; i++) {
			int sx = x + 7 + i * 12, sy = y + 3, swatch = SWATCHES[i];
			boolean hover = hover(sx, sy, sx + 11, sy + 12);
			fill(g, sx, sy, sx + 11, sy + 12, (swatch & 0xFFFFFF) == rgb ? TEXT : hover ? LIME : EDGE);
			fill(g, sx + 1, sy + 1, sx + 10, sy + 11, swatch);
			hits.add(new Hit("swatch" + i, sx, sy, sx + 11, sy + 12, () -> setColor(colorTarget, color & 0xFF000000 | swatch & 0xFFFFFF), null));
			if (hover) hint = "Minecraft color preset";
		}
		y += STEP;
		slider(g, "hue", x, y, "Hue", "Color tone", hsv[0], String.valueOf(Math.round(hsv[0] * 360)),
				f -> setHsv(0, f), p -> Colors.hsv(p / 1000f, 1, 1));
		y += STEP;
		slider(g, "sat", x, y, "Saturation", "How vivid the color is", hsv[1], percent(hsv[1]),
				f -> setHsv(1, f), p -> Colors.hsv(hsv[0], p / 1000f, Math.max(hsv[2], 0.3f)));
		y += STEP;
		slider(g, "val", x, y, "Brightness", "How light the color is", hsv[2], percent(hsv[2]),
				f -> setHsv(2, f), p -> Colors.hsv(hsv[0], hsv[1], p / 1000f));
		y += STEP;
		float a = (color >>> 24) / 255f;
		slider(g, "alpha", x, y, "Opacity", "How see-through the color is", a, percent(a),
				f -> setColor(colorTarget, Math.round(f * 255) << 24 | color(colorTarget) & 0xFFFFFF),
				p -> Colors.mix(p * 30 / 1000 % 2 == 0 ? 0xFF3C3C3C : 0xFF6E6E6E, 0xFF000000 | rgb, p / 1000f)); // checker shows through
	}

	private void texts(Gfx g, int x) {
		int y = TOP;
		textField(g, "prefix", x, y, "Prefix", "Text before the number");
		y += STEP;
		textField(g, "suffix", x, y, "Suffix", "Text after the number");
		y += STEP;
		textField(g, "separator", x, y, "Separator", "Between left and right clicks in Both mode");
		y += STEP;
		text(g, "Quick styles", x + 2, y + 7, TEXT_DIM, false);
		y += STEP;
		int bw = (COL_W - 9) / 4;
		for (int i = 0; i < STYLES.length; i++) {
			String pre = STYLES[i][0], suf = STYLES[i][1], label = pre + "12" + suf;
			int bx = x + i * (bw + 3);
			button(g, "style" + i, bx, y, bx + bw, y + ROW_H, label, "Use the \"" + label + "\" format",
					cfg.prefix.equals(pre) && cfg.suffix.equals(suf), () -> {
						cfg.prefix = pre;
						cfg.suffix = suf;
					});
		}
	}

	private void position(Gfx g, int x) {
		int y = TOP;
		button(g, "move", x, y, x + COL_W, y + ROW_H, "Move HUD", "Hide this panel and drag the counter anywhere", true, () -> {
			moving = true;
			focus = null;
		});
		y += STEP;
		slider(g, "x", x, y, "X", "Horizontal position", cfg.x, percent(cfg.x), f -> cfg.x = f, null);
		y += STEP;
		slider(g, "y", x, y, "Y", "Vertical position", cfg.y, percent(cfg.y), f -> cfg.y = f, null);
		y += STEP;
		toggle(g, "snap", x, y, "Snapping", "Lock onto the corners, edges and center while dragging", cfg.snap, v -> cfg.snap = v);
		y += STEP;
		int half = (COL_W - 4) / 2;
		button(g, "center", x, y, x + half, y + ROW_H, "Center", "Put the counter in the middle of the screen", false, () -> {
			cfg.x = 0.5f;
			cfg.y = 0.5f;
		});
		button(g, "reset", x + half + 4, y, x + COL_W, y + ROW_H, "Reset", "Back to the top-left corner", false, () -> {
			cfg.x = ModConfig.DEFAULT_X;
			cfg.y = ModConfig.DEFAULT_Y;
		});
	}

	/** A grass block side with the live counter on it. */
	private void drawPreview(Gfx g) {
		int x1 = PREV_X1, x2 = PREV_X2, y1 = TOP, y2 = PREV_Y2, by1 = y1 + 11, by2 = y2, cell = 7;
		fill(g, x1 - 1, y1 - 1, x2 + 1, y2 + 1, EDGE);
		noise(g, x1, by1, x2, by2, cell, 0xFF3B2A1C, 0xFF4A3524, 0xFF2D2015, 1);
		noise(g, x1, by1, x2, by1 + cell * 2, cell, 0xFF3F8F1A, 0xFF4CA82A, 0xFF337614, 2);
		for (int i = 0, cx = x1; cx < x2; i++, cx += cell) { // grass hanging over the dirt
			int drip = Math.floorMod(hash(i, 99), 3);
			if (drip > 0) fill(g, cx, by1 + cell * 2, Math.min(cx + cell, x2), by1 + cell * (2 + drip), drip == 1 ? 0xFF3F8F1A : 0xFF337614);
		}

		Hud.Line line = Hud.line(cfg);
		int w = Hud.boxW(g, cfg, line.text()), h = Hud.boxH(cfg);
		float s = Math.min(cfg.scale, Math.min((x2 - x1 - 10f) / w, (by2 - by1 - 10f) / h));
		Hud.draw(g, cfg, line, Math.round((x1 + x2 - w * s) / 2f), Math.round((by1 + by2 - h * s) / 2f), s, alpha); // whole pixels

		fill(g, x1, y1, x2, by1, FIELD);
		text(g, "Preview", x1 + 4, y1 + 2, TEXT_DIM, false);
	}

	private void drawHintBar(Gfx g) {
		int y = PH - HINT;
		fill(g, 0, y, PW, PH, FIELD);
		fill(g, 0, y, PW, y + 1, EDGE);
		if (hint != null) text(g, hint, 6, y + 3, TEXT_DIM, false);
	}

	private void drawBanner(Gfx g, float a) {
		String s = "Drag to move  -  Right-click: reset  -  Esc: done";
		int w = width(s) + 16, h = 16, x = (screenW - w) / 2;
		float y = -h + (h + 8) * a;
		if (hud[1] < h + 12 && hud[0] < x + w && hud[0] + hud[2] > x) y = screenH - (h + 8) * a; // counter is up there: go to the bottom
		alpha = a;
		g.push();
		g.translate(x, y);
		bevel(g, 0, 0, w, h, LIME_DEEP);
		text(g, s, 8, 4, TEXT, true);
		g.pop();
		banner = new int[]{x, Math.round(y), w, h};
	}

	// ---------------------------------------------------------------- widgets

	private boolean row(Gfx g, String id, int x, int y, String label, String desc) {
		boolean hover = hover(x, y, x + COL_W, y + ROW_H);
		float h = anim("row" + id, hover ? 1 : 0);
		fill(g, x, y, x + COL_W, y + ROW_H, Colors.mix(ROW, ROW_HOVER, h));
		fill(g, x, y, x + 2, y + ROW_H, Colors.mix(0xFF263326, LIME, h));
		text(g, label, x + 7, y + 5, TEXT, false);
		if (hover) hint = desc;
		return hover;
	}

	private void toggle(Gfx g, String id, int x, int y, String label, String desc, boolean on, Consumer<Boolean> set) {
		row(g, id, x, y, label, desc);
		float t = anim("toggle" + id, on ? 1 : 0);
		int tx = x + COL_W - 30, ty = y + 4, kx = tx + 1;
		fill(g, tx, ty, tx + 22, ty + 10, EDGE);
		fill(g, tx + 1, ty + 1, tx + 21, ty + 9, Colors.mix(0xFF2B2F2B, LIME_DARK, t));
		g.push();
		g.translate(t * 10, 0); // sub-pixel, like the panel slide
		fill(g, kx, ty + 1, kx + 10, ty + 9, Colors.mix(0xFF8A8F8A, LIME, t));
		fill(g, kx, ty + 1, kx + 10, ty + 2, Colors.mix(0xFFB8BDB8, 0xFFD4FFB0, t));
		fill(g, kx, ty + 8, kx + 10, ty + 9, Colors.mix(0xFF5A5F5A, LIME_MID, t));
		g.pop();
		hits.add(new Hit(id, x, y, x + COL_W, y + ROW_H, () -> set.accept(!on), null));
	}

	private void cycle(Gfx g, String id, int x, int y, String label, String desc, String value, Runnable next) {
		boolean hover = row(g, id, x, y, label, desc);
		String s = "< " + value + " >";
		text(g, s, x + COL_W - 8 - width(s), y + 5, hover ? LIME : LIME_MID, false);
		hits.add(new Hit(id, x, y, x + COL_W, y + ROW_H, next, null));
	}

	/** {@code grad} maps a track position in permille to its color; null draws a lime fill bar. */
	private void slider(Gfx g, String id, int x, int y, String label, String desc, float frac, String value,
			Consumer<Float> set, IntUnaryOperator grad) {
		row(g, id, x, y, label, desc);
		int tw = 90, tx = x + COL_W - tw - 7, ty = y + 6;
		boolean active = slider != null && slider.id.equals(id), hover = active || hover(tx - 3, y, tx + tw + 3, y + ROW_H);
		float shown = anim("slider" + id, Colors.clamp01(frac));
		if (active) anims.put("slider" + id, shown = Colors.clamp01(frac)); // the knob stays under the mouse while dragging
		int kx = tx + Math.round(shown * tw);
		fill(g, tx - 1, ty - 1, tx + tw + 1, ty + 7, EDGE);
		if (grad == null) {
			fill(g, tx, ty, tx + tw, ty + 6, FIELD);
			fill(g, tx, ty, kx, ty + 6, LIME_DARK);
			fill(g, tx, ty, kx, ty + 1, LIME_MID);
		} else {
			for (int i = 0; i < tw; i += 3) fill(g, tx + i, ty, Math.min(tx + i + 3, tx + tw), ty + 6, grad.applyAsInt(i * 1000 / tw));
		}
		fill(g, kx - 3, ty - 3, kx + 3, ty + 9, EDGE);
		fill(g, kx - 2, ty - 2, kx + 2, ty + 8, hover ? LIME : 0xFFD8E0D8);
		fill(g, kx - 2, ty + 6, kx + 2, ty + 8, hover ? LIME_DARK : 0xFF8A938A);
		text(g, value, tx - 8 - width(value), y + 5, LIME_MID, false);
		hits.add(new Hit(id, tx - 3, y, tx + tw + 3, y + ROW_H, null, set));
	}

	private void button(Gfx g, String id, int x1, int y1, int x2, int y2, String label, String desc, boolean active, Runnable click) {
		boolean hover = hover(x1, y1, x2, y2);
		float h = anim("button" + id, active ? 1 : hover ? 0.5f : 0);
		bevel(g, x1, y1, x2, y2, Colors.mix(0xFF243024, LIME_DARK, h));
		text(g, label, (x1 + x2 - width(label) + 1) / 2, y1 + (y2 - y1 - 7) / 2, Colors.mix(TEXT_DIM, TEXT, h), active);
		hits.add(new Hit(id, x1, y1, x2, y2, click, null));
		if (hover) hint = desc;
	}

	private void textField(Gfx g, String id, int x, int y, String label, String desc) {
		row(g, id, x, y, label, desc);
		String value = field(id), shown = value;
		boolean focused = id.equals(focus);
		int fx1 = x + COL_W - 112, fx2 = x + COL_W - 6, fy1 = y + 3, fy2 = y + ROW_H - 3;
		fill(g, fx1, fy1, fx2, fy2, Colors.mix(0xFF3A4A3A, LIME, anim("field" + id, focused ? 1 : 0)));
		fill(g, fx1 + 1, fy1 + 1, fx2 - 1, fy2 - 1, FIELD);
		while (!shown.isEmpty() && width(shown) > fx2 - fx1 - 9) shown = shown.substring(1); // keep the end visible
		if (value.isEmpty() && !focused) text(g, "empty", fx1 + 4, fy1 + 2, 0xFF4A5A4A, false);
		else text(g, shown, fx1 + 4, fy1 + 2, TEXT, false);
		for (int i = 0, sx = fx1 + 4; i < shown.length(); sx += width(shown.substring(i, i + 1)), i++) { // make spaces visible
			if (shown.charAt(i) == ' ') fill(g, sx + 1, fy1 + 7, sx + 3, fy1 + 8, 0xFF4A5A4A);
		}
		if (focused && System.currentTimeMillis() / 500 % 2 == 0) {
			int cx = fx1 + 4 + width(shown);
			fill(g, cx, fy1 + 2, cx + 1, fy2 - 2, LIME);
		}
		hits.add(new Hit(id, x, y, x + COL_W, y + ROW_H, () -> focus = id, null));
	}

	// ---------------------------------------------------------------- input

	public boolean mouseClicked(double x, double y, int button) {
		if (closing) return true;
		mx = x;
		my = y;
		focus = null; // a click on the focused field focuses it again below
		if (moving) {
			if (inside(hud, x, y)) grabHud(x, y, button);
			else if (inside(banner, x, y)) moving = false;
			return true;
		}
		if (overPanel(x, y)) {
			if (button != MOUSE_LEFT) return true;
			double px = (x - panelX) / panelScale, py = (y - panelY) / panelScale;
			for (int i = hits.size() - 1; i >= 0; i--) {
				Hit hit = hits.get(i);
				if (!hit.contains(px, py)) continue;
				if (hit.slide != null) {
					slider = hit;
					hit.slide.accept(hit.frac(px));
				} else {
					hit.click.run();
				}
				break;
			}
			return true;
		}
		if (inside(hud, x, y)) {
			grabHud(x, y, button);
			return true;
		}
		return false;
	}

	public boolean mouseDragged(double x, double y, int button) {
		mx = x;
		my = y;
		if (slider != null) {
			slider.slide.accept(slider.frac((x - panelX) / panelScale));
			return true;
		}
		if (!draggingHud) return false;
		int freeW = screenW - hud[2], freeH = screenH - hud[3];
		double nx = x - grabX, ny = y - grabY;
		snapX = snap(nx, freeW, SNAP_X);
		snapY = snap(ny, freeH, SNAP_Y);
		cfg.x = snapX >= 0 ? SNAP_X[snapX] : freeW > 0 ? Colors.clamp01((float) (nx / freeW)) : 0;
		cfg.y = snapY >= 0 ? SNAP_Y[snapY] : freeH > 0 ? Colors.clamp01((float) (ny / freeH)) : 0;
		return true;
	}

	/** Index of the snap line within SNAP_PX of {@code pos} (pixels into the free space), or -1. */
	private int snap(double pos, int free, float[] lines) {
		if (!cfg.snap || free <= 0) return -1;
		for (int i = 0; i < lines.length; i++) if (Math.abs(pos - lines[i] * free) < SNAP_PX) return i;
		return -1;
	}

	/** Where to draw a snap guide: along the counter outline's edge, or through the screen's center. */
	private static int guide(int line, int pos, int size, int screen) {
		return line == 0 ? pos - 2 : line == 2 ? pos + size + 1 : screen / 2;
	}

	public boolean mouseReleased(double x, double y, int button) {
		slider = null;
		draggingHud = false;
		snapX = snapY = -1;
		return true;
	}

	public boolean keyPressed(int key) {
		boolean enter = key == KEY_ENTER || key == KEY_KP_ENTER;
		if (focus != null) {
			String value = field(focus);
			if (key == KEY_BACKSPACE && !value.isEmpty()) setField(focus, value.substring(0, value.offsetByCodePoints(value.length(), -1)));
			else if (key == KEY_ESCAPE || key == KEY_TAB || enter) focus = null;
			return true; // swallow everything else while typing
		}
		if (moving && (key == KEY_ESCAPE || enter)) {
			moving = false;
			return true;
		}
		if (key == KEY_ESCAPE) {
			close();
			return true;
		}
		return false;
	}

	public boolean charTyped(int codepoint) {
		if (focus == null) return false;
		String value = field(focus);
		// printable BMP only (older versions send emoji as two lone surrogates); § would start a formatting code
		boolean printable = codepoint >= 32 && codepoint != 127 && codepoint != 0xA7
				&& Character.isBmpCodePoint(codepoint) && !Character.isSurrogate((char) codepoint);
		if (printable && value.length() < ModConfig.MAX_TEXT) {
			setField(focus, value + (char) codepoint);
		}
		return true;
	}

	private void grabHud(double x, double y, int button) {
		if (button == MOUSE_RIGHT) {
			cfg.x = ModConfig.DEFAULT_X;
			cfg.y = ModConfig.DEFAULT_Y;
		} else if (button == MOUSE_LEFT) {
			draggingHud = true;
			grabX = x - hud[0];
			grabY = y - hud[1];
		}
	}

	private boolean overPanel(double x, double y) {
		return !moving && x >= panelX && y >= panelY && x < panelX + PW * panelScale && y < panelY + PH * panelScale;
	}

	// ---------------------------------------------------------------- config access

	private String field(String id) {
		return switch (id) {
			case "prefix" -> cfg.prefix;
			case "suffix" -> cfg.suffix;
			default -> cfg.separator;
		};
	}

	private void setField(String id, String value) {
		switch (id) {
			case "prefix" -> cfg.prefix = value;
			case "suffix" -> cfg.suffix = value;
			default -> cfg.separator = value;
		}
	}

	private int color(int target) {
		return switch (target) {
			case 0 -> cfg.textColor;
			case 1 -> cfg.separatorColor;
			case 2 -> cfg.backgroundColor;
			default -> cfg.borderColor;
		};
	}

	private void setColor(int target, int argb) {
		switch (target) {
			case 0 -> cfg.textColor = argb;
			case 1 -> cfg.separatorColor = argb;
			case 2 -> cfg.backgroundColor = argb;
			default -> cfg.borderColor = argb;
		}
	}

	/** Keeps the HSV sliders in their own state so hue survives grey/black colors; resyncs when the color changes elsewhere. */
	private void syncHsv() {
		int rgb = color(colorTarget) & 0xFFFFFF;
		if (hsvTarget == colorTarget && rgb == hsvRgb) return;
		Colors.toHsv(rgb, hsv);
		hsvTarget = colorTarget;
		hsvRgb = rgb;
	}

	private void setHsv(int i, float v) {
		hsv[i] = v;
		hsvRgb = Colors.hsv(hsv[0], hsv[1], hsv[2]) & 0xFFFFFF;
		setColor(colorTarget, color(colorTarget) & 0xFF000000 | hsvRgb);
	}

	// ---------------------------------------------------------------- drawing helpers

	private void fill(Gfx g, int x1, int y1, int x2, int y2, int argb) {
		g.fill(x1, y1, x2, y2, Colors.fade(argb, alpha));
	}

	private void text(Gfx g, String s, int x, int y, int argb, boolean shadow) {
		int c = Colors.fade(argb, alpha);
		if (c >>> 24 > 3) g.text(s, x, y, c, shadow); // below 4, pre-1.21.6 fonts treat alpha as opaque
	}

	private int width(String s) {
		return gfx.width(s);
	}

	/** Raised block: outline, face, 1px highlight on top, 1px shade at the bottom. */
	private void bevel(Gfx g, int x1, int y1, int x2, int y2, int face) {
		fill(g, x1, y1, x2, y2, EDGE);
		fill(g, x1 + 1, y1 + 1, x2 - 1, y2 - 1, face);
		fill(g, x1 + 1, y1 + 1, x2 - 1, y1 + 2, Colors.mix(face, 0xFFFFFFFF, 0.25f));
		fill(g, x1 + 1, y2 - 2, x2 - 1, y2 - 1, Colors.mix(face, 0xFF000000, 0.35f));
	}

	/** Pixel-texture fill: base color with some cells lighter or darker. */
	private void noise(Gfx g, int x1, int y1, int x2, int y2, int cell, int base, int light, int dark, int seed) {
		fill(g, x1, y1, x2, y2, base);
		for (int j = 0, y = y1; y < y2; j++, y += cell) {
			for (int i = 0, x = x1; x < x2; i++, x += cell) {
				int n = hash(i + seed * 31, j) & 3;
				if (n >= 2) fill(g, x, y, Math.min(x + cell, x2), Math.min(y + cell, y2), n == 2 ? light : dark);
			}
		}
	}

	/** 'X' pixels use {@code main}, 'L' pixels use {@code accent}. */
	private void sprite(Gfx g, String[] rows, int x, int y, int main, int accent) {
		for (int j = 0; j < rows.length; j++) {
			for (int i = 0; i < rows[j].length(); i++) {
				char c = rows[j].charAt(i);
				if (c != '.') fill(g, x + i, y + j, x + i + 1, y + j + 1, c == 'L' ? accent : main);
			}
		}
	}

	private void dashedRect(Gfx g, int x1, int y1, int x2, int y2, int color) {
		for (int x = x1; x < x2; x += 4) {
			int b = Math.min(x + 2, x2);
			g.fill(x, y1, b, y1 + 1, color);
			g.fill(x, y2 - 1, b, y2, color);
		}
		for (int y = y1; y < y2; y += 4) {
			int b = Math.min(y + 2, y2);
			g.fill(x1, y, x1 + 1, b, color);
			g.fill(x2 - 1, y, x2, b, color);
		}
	}

	private void dashedLine(Gfx g, int at, boolean vertical, int color) {
		int length = vertical ? screenH : screenW;
		for (int i = 0; i < length; i += 6) {
			if (vertical) g.fill(at, i, at + 1, i + 3, color);
			else g.fill(i, at, i + 3, at + 1, color);
		}
	}

	private boolean hover(int x1, int y1, int x2, int y2) {
		return interactive && pmx >= x1 && pmy >= y1 && pmx < x2 && pmy < y2;
	}

	private static boolean inside(int[] r, double x, double y) {
		return x >= r[0] && y >= r[1] && x < r[0] + r[2] && y < r[1] + r[3];
	}

	/** Exponential smoothing toward {@code target}; starts at the target so nothing animates on open. */
	private float anim(String key, float target) {
		Float v = anims.get(key);
		float next = v == null ? target : v + (target - v) * (1 - (float) Math.exp(-SMOOTH * dt));
		anims.put(key, next);
		return next;
	}

	private float approach(float v, float target) {
		float step = TRANSITION * dt;
		return v < target ? Math.min(target, v + step) : Math.max(target, v - step);
	}

	private static float ease(float t) {
		float u = 1 - Colors.clamp01(t);
		return 1 - u * u * u;
	}

	private static String percent(float f) {
		return Math.round(f * 100) + "%";
	}

	private static int hash(int x, int y) {
		int h = x * 374761393 + y * 668265263;
		h = (h ^ h >>> 13) * 1274126177;
		return h ^ h >>> 16;
	}
}
