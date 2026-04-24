package fr.gatien.crafti.ink.feature.itemshare;

import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import fr.gatien.crafti.ink.common.MainThread;
import fr.gatien.crafti.ink.core.ModConstants;
import fr.gatien.crafti.ink.ui.toast.Toast;
import fr.gatien.crafti.ink.ui.toast.ToastService;

public final class ItemShareFeature {

	private final IItemShareSender sender;
	private final ItemShareKeybind keybind;
	private final AtomicLong nextId = new AtomicLong(1L);

	public ItemShareFeature(IItemShareSender sender) {
		this.sender = sender;
		this.keybind = new ItemShareKeybind(ModConstants.MOD_NAME);
	}

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;

		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null || mc.theWorld == null) return;

		if (keybind.pollPressedEdge()) {
			shareItemData();
		}
	}

	private void shareItemData() {
		Minecraft mc = Minecraft.getMinecraft();

		if (!(mc.currentScreen instanceof GuiContainer)) return;

		Slot slot = HoveredSlotAccessor.getHoveredSlot((GuiContainer) mc.currentScreen);
		ItemStack target = null;
		if (slot != null && slot.getHasStack()) {
			target = slot.getStack();
		}

		if (target == null) {
			ToastService.error("No item targeted.");
			return;
		}

		String payload = ItemSharePayloadBuilder.build(target, nextId.getAndIncrement());
		if (payload == null) {
			ToastService.error("Failed to read item data.");
			return;
		}

		if (!sender.isConnected()) {
			ToastService.show(Toast.Type.ERROR, "Not connected. Make sure the editor is running.", 6000);
			return;
		}

		sender.sendAndAwait(payload, 5000,
				(ok, message) -> MainThread.run(() -> {
					if (ok) {
						ToastService.show(Toast.Type.INFO, "Item sent to the editor.");
					} else {
						ToastService.show(Toast.Type.ERROR, message != null ? message : "Editor returned an error.", 6000);
					}
				}),
				() -> MainThread.run(() ->
					ToastService.show(Toast.Type.ERROR, "No response. Make sure the editor is running.", 6000))
		);
	}
}
