package fr.gatien.crafti.ink.feature.focuspause;

import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.Display;

// kills auto-pause on focus loss. both paths open GuiIngameMenu, only diff is whether the window is focused
// manual ESC has focus, focus-loss doesnt.
public final class FocusPauseFeature {

	@SubscribeEvent
	public void onGuiOpen(GuiOpenEvent event) {
		if (event.gui instanceof GuiIngameMenu && !Display.isActive()) {
			event.setCanceled(true);
		}
	}
}
