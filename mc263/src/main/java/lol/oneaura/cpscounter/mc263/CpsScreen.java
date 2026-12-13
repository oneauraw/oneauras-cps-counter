package lol.oneaura.cpscounter.mc263;

import com.mojang.blaze3d.platform.InputConstants;
import lol.oneaura.cpscounter.ClickGui;
import lol.oneaura.cpscounter.CpsCounter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class CpsScreen extends Screen {
	private final Screen parent;
	private final ClickGui gui = new ClickGui();

	CpsScreen(Screen parent) {
		super(Component.literal("oneaura's cps counter"));
		this.parent = parent;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		gui.render(new Impl.G(g), mouseX, mouseY, width, height);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		// panorama on the title screen; in-game the GUI dims the world itself (no blur)
		if (minecraft.level == null) super.extractBackground(g, mouseX, mouseY, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		return gui.mouseClicked(e.x(), e.y(), button(e.button()));
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		return gui.mouseReleased(e.x(), e.y(), button(e.button()));
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		return gui.mouseDragged(e.x(), e.y(), button(e.button()));
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		return gui.keyPressed(key(e.key())) || super.keyPressed(e);
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		return gui.charTyped(e.codepoint());
	}

	@Override
	public void tick() {
		if (gui.isClosed()) minecraft.gui.setScreen(parent);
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

	/** 26.3+ reports SDL mouse buttons (left 1, right 3); ClickGui speaks GLFW's numbers. */
	private static int button(int b) {
		return b == InputConstants.MOUSE_BUTTON_LEFT ? ClickGui.MOUSE_LEFT : b == InputConstants.MOUSE_BUTTON_RIGHT ? ClickGui.MOUSE_RIGHT : -1;
	}

	/** 26.3+ reports SDL scancodes; ClickGui speaks GLFW's key codes. */
	private static int key(int k) {
		return switch (k) {
			case InputConstants.KEY_ESCAPE -> ClickGui.KEY_ESCAPE;
			case InputConstants.KEY_RETURN -> ClickGui.KEY_ENTER;
			case InputConstants.KEY_NUMPADENTER -> ClickGui.KEY_KP_ENTER;
			case InputConstants.KEY_TAB -> ClickGui.KEY_TAB;
			case InputConstants.KEY_BACKSPACE -> ClickGui.KEY_BACKSPACE;
			default -> -1;
		};
	}
}
