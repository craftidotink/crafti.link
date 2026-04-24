package fr.gatien.crafti.ink.feature.itemshare;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import fr.gatien.crafti.ink.core.ModLogger;

public final class HoveredSlotAccessor {

	private HoveredSlotAccessor() {}

	public static Slot getHoveredSlot(GuiContainer gui) {
		try {
			return ReflectionHelper.getPrivateValue(
					GuiContainer.class,
					gui,
					"theSlot",          // dev
					"field_147006_u"    // srg
			);
		} catch (Exception e) {
			ModLogger.get().warn("Failed to access hovered slot", e);
			return null;
		}
	}
}
