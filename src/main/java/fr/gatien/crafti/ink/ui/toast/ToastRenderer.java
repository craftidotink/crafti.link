package fr.gatien.crafti.ink.ui.toast;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;

// ai generated but it works dont touch
// TODO: align with editor styling
public class ToastRenderer {

	private final ToastQueue queue;

	public ToastRenderer(ToastQueue queue) {
		this.queue = queue;
	}

	@SubscribeEvent
	public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
		if (event.type != RenderGameOverlayEvent.ElementType.TEXT) return;
		if (Minecraft.getMinecraft().currentScreen != null) return;
		render();
	}

	@SubscribeEvent
	public void onGuiDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
		render();
	}

	private void render() {
		queue.drainPending();
		if (queue.isEmpty()) return;

		long now = System.currentTimeMillis();
		queue.purgeExpired(now);
		if (queue.isEmpty()) return;

		Minecraft mc = Minecraft.getMinecraft();
		FontRenderer fr = mc.fontRendererObj;
		ScaledResolution sr = new ScaledResolution(mc);
		int screenW = sr.getScaledWidth();
		int screenH = sr.getScaledHeight();
		int fontH = fr.FONT_HEIGHT;

		GlStateManager.pushMatrix();
		GlStateManager.disableDepth();

		int stackOffset = 0;

		List<ToastQueue.ActiveToast> active = queue.active();
		for (int i = active.size() - 1; i >= 0; i--) {
			ToastQueue.ActiveToast at = active.get(i);
			long elapsed = now - at.createdAt;

			int titleW = fr.getStringWidth("crafti.ink");
			int msgW = fr.getStringWidth(at.toast.message);
			int contentW = Math.max(titleW, msgW);
			int toastW = ToastStyle.accentWidth + ToastStyle.padH + contentW + ToastStyle.padH;
			toastW = Math.max(ToastStyle.minWidth, Math.min(ToastStyle.maxWidth, toastW));
			int toastH = ToastStyle.padV + fontH + ToastStyle.lineGap + fontH + ToastStyle.padV;

			int maxTextW = toastW - ToastStyle.accentWidth - ToastStyle.padH * 2;
			String displayMsg = at.toast.message;
			if (fr.getStringWidth(displayMsg) > maxTextW) {
				displayMsg = fr.trimStringToWidth(displayMsg,
						maxTextW - fr.getStringWidth("...")) + "...";
			}

			stackOffset += toastH + ToastStyle.toastSpacing;

			float targetY = screenH - ToastStyle.screenMargin - stackOffset;
			at.displayY = ToastAnimation.smoothY(at.displayY, targetY);

			ToastAnimation.Frame frame = ToastAnimation.compute(
					elapsed, ToastStyle.slideInMs, ToastStyle.fadeOutMs,
					at.toast.durationMs, toastW, ToastStyle.screenMargin);
			float alpha = frame.alpha;
			float slideX = frame.slideX;

			if (alpha < 0.02f) continue;

			int x = Math.round(screenW - ToastStyle.screenMargin - toastW + slideX);
			int y = Math.round(at.displayY);
			int textX = x + ToastStyle.accentWidth + ToastStyle.padH;

			drawRect(x + 2, y + 2, toastW, toastH,
					ToastAnimation.applyAlpha(0x000000, alpha * 0.18f));
			drawRect(x + 1, y + 1, toastW, toastH,
					ToastAnimation.applyAlpha(0x000000, alpha * 0.28f));

			drawRect(x, y, toastW, toastH, ToastAnimation.applyAlpha(ToastStyle.bg, alpha));

			drawRect(x, y, ToastStyle.accentWidth, toastH,
					ToastAnimation.applyAlpha(at.toast.type.color, alpha));

			drawRect(x + ToastStyle.accentWidth, y, toastW - ToastStyle.accentWidth, 1,
					ToastAnimation.applyAlpha(0xFFFFFF, alpha * 0.05f));

			GlStateManager.enableBlend();

			fr.drawStringWithShadow("crafti.ink", textX, y + ToastStyle.padV,
					ToastAnimation.applyAlpha(at.toast.type.color, alpha * 0.85f));

			fr.drawStringWithShadow(displayMsg, textX,
					y + ToastStyle.padV + fontH + ToastStyle.lineGap,
					ToastAnimation.applyAlpha(ToastStyle.textColor, alpha));
		}

		GlStateManager.enableDepth();
		GlStateManager.popMatrix();
	}

	private static void drawRect(int x, int y, int w, int h, int color) {
		Gui.drawRect(x, y, x + w, y + h, color);
	}
}
