package lol.oneaura.cpscounter.mc1210;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/** Minecraft 1.21 - 1.21.5. */
public final class Impl implements Platform {
	@Override
	public void init() {
		KeyMapping settings = KeyBindingHelper.registerKeyBinding(new KeyMapping(CpsCounter.KEY_SETTINGS, InputConstants.KEY_RSHIFT,
				CpsCounter.KEY_CATEGORY));
		HudRenderCallback.EVENT.register((g, tickCounter) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!mc.options.hideGui && !(mc.screen instanceof CpsScreen)) {
				G gfx = new G(g);
				Hud.render(gfx, g.guiWidth(), g.guiHeight());
				gfx.flush();
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			boolean open = CpsCounter.tick(mc.getWindow().getWindow());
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
		private final MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource(); // GuiGraphics' own

		G(GuiGraphics g) {
			this.g = g;
		}

		@Override
		public void fill(int x1, int y1, int x2, int y2, int argb) {
			// GuiGraphics.fill sends every rectangle as its own draw up to 1.21.1; queued here they go out together
			// (in call order: the next text, or flush(), ends the batch). Same vertices as vanilla's fill.
			Matrix4f m = g.pose().last().pose();
			VertexConsumer v = buffers.getBuffer(RenderType.gui());
			v.addVertex(m, Math.min(x1, x2), Math.min(y1, y2), 0).setColor(argb);
			v.addVertex(m, Math.min(x1, x2), Math.max(y1, y2), 0).setColor(argb);
			v.addVertex(m, Math.max(x1, x2), Math.max(y1, y2), 0).setColor(argb);
			v.addVertex(m, Math.max(x1, x2), Math.min(y1, y2), 0).setColor(argb);
		}

		void flush() {
			g.flush();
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
			g.pose().pushPose();
		}

		@Override
		public void pop() {
			g.pose().popPose();
		}

		@Override
		public void translate(float x, float y) {
			g.pose().translate(x, y, 0);
		}

		@Override
		public void scale(float s) {
			g.pose().scale(s, s, 1);
		}

		@Override
		public void layer() {
			// draws in call order before 1.21.6
		}
	}
}
