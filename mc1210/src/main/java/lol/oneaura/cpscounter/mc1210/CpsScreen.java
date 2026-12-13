package lol.oneaura.cpscounter.mc1210;

import lol.oneaura.cpscounter.ClickGui;
import lol.oneaura.cpscounter.CpsCounter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class CpsScreen extends Screen {
	private final Screen parent;
	private final ClickGui gui = new ClickGui();

	CpsScreen(Screen parent) {
		super(Component.literal("oneaura's cps counter"));
		this.parent = parent;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta); // draws the background before 1.21.6
		Impl.G gfx = new Impl.G(g);
		gui.render(gfx, mouseX, mouseY, width, height);
		gfx.flush();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// panorama on the title screen; in-game the GUI dims the world itself (no blur)
		if (minecraft.level == null) super.renderBackground(g, mouseX, mouseY, delta);
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		return gui.mouseClicked(x, y, button);
	}

	@Override
	public boolean mouseReleased(double x, double y, int button) {
		return gui.mouseReleased(x, y, button);
	}

	@Override
	public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
		return gui.mouseDragged(x, y, button);
	}

	@Override
	public boolean keyPressed(int key, int scancode, int modifiers) {
		return gui.keyPressed(key) || super.keyPressed(key, scancode, modifiers);
	}

	@Override
	public boolean charTyped(char c, int modifiers) {
		return gui.charTyped(c);
	}

	@Override
	public void tick() {
		if (gui.isClosed()) minecraft.setScreen(parent);
	}

	@Override
	public void onClose() {
		gui.close();
	}

	@Override
	public void removed() {
		CpsCounter.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
