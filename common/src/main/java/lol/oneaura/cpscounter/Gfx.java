package lol.oneaura.cpscounter;

/** The few drawing calls the GUI and HUD need; each Minecraft version adapter implements them. */
public interface Gfx {
	void fill(int x1, int y1, int x2, int y2, int argb);

	void text(String s, int x, int y, int argb, boolean shadow);

	int width(String s);

	void push();

	void pop();

	void translate(float x, float y);

	void scale(float s);

	/** Starts a new draw layer so later fills cover earlier text (1.21.6+ draws text above fills of the same layer). */
	void layer();
}
