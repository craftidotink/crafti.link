package fr.gatien.crafti.ink.core;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ModLogger {

	private static final Logger LOGGER = LogManager.getLogger(ModConstants.MOD_NAME);

	private ModLogger() {}

	public static Logger get() {
		return LOGGER;
	}
}
