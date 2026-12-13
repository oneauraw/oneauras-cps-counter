package lol.oneaura.cpscounter.mc263;

import com.mojang.blaze3d.platform.InputConstants;
import lol.oneaura.cpscounter.CpsCounter;
import lol.oneaura.cpscounter.Gfx;
import lol.oneaura.cpscounter.Hud;
import lol.oneaura.cpscounter.Platform;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/** Minecraft 26.3: input moved from GLFW to SDL3 (key codes are SDL scancodes, mouse buttons SDL numbers). */
public final class Impl implements Platform {
	@Override
	public void init() {
		KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping(CpsCounter.KEY_SETTINGS, InputConstants.KEY_RSHIFT,
				KeyMapping.Category.register(Identifier.fromNamespaceAndPath(CpsCounter.MOD_ID, "main"))));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CpsCounter.MOD_ID, "counter"), (g, deltaTracker) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!mc.gui.hud.isHidden() && !(mc.gui.screen() instanceof CpsScreen)) Hud.render(new G(g), g.guiWidth(), g.guiHeight());
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			SdlClicks.hook();
			boolean open = CpsCounter.tick();
			while (settings.consumeClick()) open = true;
			if (open) mc.gui.setScreen(new CpsScreen(null));
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
				ClientCommands.literal(CpsCounter.COMMAND).executes(c -> {
					CpsCounter.requestOpen();
					return 1;
				})));
	}

	@Override
	public Object createScreen(Object parent) {
		return new CpsScreen((Screen) parent);
	}

	static final class G implements Gfx {
		private final GuiGraphicsExtractor g;
		private final Font font = Minecraft.getInstance().font;

		G(GuiGraphicsExtractor g) {
			this.g = g;
		}

		@Override
		public void fill(int x1, int y1, int x2, int y2, int argb) {
			g.fill(x1, y1, x2, y2, argb);
		}

		@Override
		public void text(String s, int x, int y, int argb, boolean shadow) {
			g.text(font, s, x, y, argb, shadow);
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
