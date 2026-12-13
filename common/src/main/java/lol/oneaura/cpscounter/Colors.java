package lol.oneaura.cpscounter;

/** ARGB helpers. No java.awt.Color: loading AWT next to GLFW can hang macOS clients. */
final class Colors {
	private Colors() {
	}

	static int fade(int argb, float alpha) {
		return Math.round((argb >>> 24) * clamp01(alpha)) << 24 | argb & 0xFFFFFF;
	}

	static int mix(int a, int b, float t) {
		t = clamp01(t);
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int ca = a >>> shift & 255, cb = b >>> shift & 255;
			out |= Math.round(ca + (cb - ca) * t) << shift;
		}
		return out;
	}

	/** Opaque RGB from hue (wraps), saturation and value in 0..1. */
	static int hsv(float h, float s, float v) {
		h = (h - (float) Math.floor(h)) * 6f;
		int i = (int) h;
		float f = h - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
		float r, g, b;
		switch (i) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return 0xFF000000 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
	}

	static void toHsv(int rgb, float[] out) {
		float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
		float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
		float h = d == 0 ? 0 : max == r ? (g - b) / d : max == g ? (b - r) / d + 2 : (r - g) / d + 4;
		out[0] = (h / 6f + 1f) % 1f;
		out[1] = max == 0 ? 0 : d / max;
		out[2] = max;
	}

	static float clamp01(float t) {
		return t < 0 ? 0 : t > 1 ? 1 : t;
	}
}
