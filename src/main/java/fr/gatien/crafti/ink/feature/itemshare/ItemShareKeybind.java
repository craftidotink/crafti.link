package fr.gatien.crafti.ink.feature.itemshare;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public final class ItemShareKeybind {

	// lwjgl mouse codes = -100 + button idx, middle mouse is 2 -> -98
	public static final int MIDDLE_MOUSE_KEYCODE = -98;

	private final KeyBinding keyBinding;
	private boolean wasKeyDown = false;

	public ItemShareKeybind(String category) {
		this.keyBinding = new KeyBinding(
			"Share Item Data", MIDDLE_MOUSE_KEYCODE, category
		);
		ClientRegistry.registerKeyBinding(this.keyBinding);
	}

	public boolean isCurrentlyDown() {
		int keyCode = keyBinding.getKeyCode();
		if (keyCode < 0) {
			return Mouse.isButtonDown(keyCode + 100);
		}
		return keyCode > 0 && Keyboard.isKeyDown(keyCode);
	}

	public boolean pollPressedEdge() {
		boolean isDown = isCurrentlyDown();
		boolean pressed = isDown && !wasKeyDown;
		wasKeyDown = isDown;
		return pressed;
	}
}
