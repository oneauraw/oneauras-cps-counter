package lol.oneaura.cpscounter.mc1219;

import com.mojang.blaze3d.platform.InputConstants;
import lol.oneaura.cpscounter.CpsCounter;
import lol.oneaura.cpscounter.Gfx;
import lol.oneaura.cpscounter.Hud;
import lol.oneaura.cpscounter.Platform;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Minecraft 1.21.9 - 1.21.11: input event records, Window.handle(). */
public final class Impl implements Platform {
	@Override
	@SuppressWarnings("deprecation") // HudRenderCallback still works through 1.21.11 and avoids the ResourceLocation/Identifier rename
	public void init() {
		KeyMapping settings = KeyBindingHelper.registerKeyBinding(new KeyMapping(CpsCounter.KEY_SETTINGS, InputConstants.KEY_RSHIFT,
				KeyMapping.Category.register(Id.of(CpsCounter.MOD_ID, "main"))));
		HudRenderCallback.EVENT.register((g, tickCounter) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!mc.options.hideGui && !(mc.screen instanceof CpsScreen)) Hud.render(new G(g), g.guiWidth(), g.guiHeight());
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			boolean open = CpsCounter.tick(mc.getWindow().handle());
			while (settings.consumeClick()) open = true;
			if (open) mc.setScreen(new CpsScreen(null));
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
				ClientCommandManager.literal(CpsCounter.COMMAND).executes(c -> {
					CpsCounter.requestOpen();
					return 1;
				})));
	}

	@Override
	public Object createScreen(Object parent) {
		return new CpsScreen((Screen) parent);
	}

	static final class G implements Gfx {
		private final GuiGraphics g;
		private final Font font = Minecraft.getInstance().font;

		G(GuiGraphics g) {
			this.g = g;
		}

		@Override
		public void fill(int x1, int y1, int x2, int y2, int argb) {
			g.fill(x1, y1, x2, y2, argb);
		}

		@Override
		public void text(String s, int x, int y, int argb, boolean shadow) {
			g.drawString(font, s, x, y, argb, shadow);
		}

		@Override
		public int width(String s) {
			return font.width(s);
		}

		@Override
		public void push() {
			g.pose().pushMatrix();
		}

		@Override
		public void pop() {
			g.pose().popMatrix();
		}

		@Override
		public void translate(float x, float y) {
			g.pose().translate(x, y);
		}

		@Override
		public void scale(float s) {
			g.pose().scale(s, s);
		}

		@Override
		public void layer() {
			g.nextStratum();
		}
	}
}
