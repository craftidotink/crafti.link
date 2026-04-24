package fr.gatien.crafti.ink.common;

import net.minecraft.client.Minecraft;

public final class MainThread {

	private MainThread() {}

	public static void run(Runnable task) {
		Minecraft.getMinecraft().addScheduledTask(task);
	}
}
