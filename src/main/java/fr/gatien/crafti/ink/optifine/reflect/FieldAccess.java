package fr.gatien.crafti.ink.optifine.reflect;

import java.lang.reflect.Field;

public final class FieldAccess {

	private FieldAccess() {}

	public static Object read(Class<?> owner, Object instance, String fieldName) {
		try {
			Field field = owner.getDeclaredField(fieldName);
			field.setAccessible(true);
			return field.get(instance);
		} catch (Throwable t) {
			return null;
		}
	}

	public static boolean write(Class<?> owner, Object instance, String fieldName, Object value) {
		try {
			Field field = owner.getDeclaredField(fieldName);
			field.setAccessible(true);
			field.set(instance, value);
			return true;
		} catch (Throwable t) {
			return false;
		}
	}

	public static String readString(Object instance, String fieldName) {
		if (instance == null) return null;
		try {
			Field field = instance.getClass().getDeclaredField(fieldName);
			field.setAccessible(true);
			Object value = field.get(instance);
			return value instanceof String ? (String) value : null;
		} catch (Throwable ignored) {
			return null;
		}
	}

	public static Field declared(Class<?> owner, String fieldName) throws NoSuchFieldException {
		Field field = owner.getDeclaredField(fieldName);
		field.setAccessible(true);
		return field;
	}
}
