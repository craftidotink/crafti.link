package fr.gatien.crafti.ink.optifine.cit;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

final class CitClassResolver {

	private final Class<?> customItemsClass;
	private final Class<?> customItemPropertiesClass;
	private final Constructor<?> propertiesConstructor;
	private final List<Field> ruleTableFields;
	private final Field pathField;

	CitClassResolver() {
		Class<?> itemsClass = tryLoadClass("CustomItems");
		Class<?> propsClass = tryLoadClass("CustomItemProperties");
		if (itemsClass == null || propsClass == null) {
			itemsClass = tryLoadClass("net.optifine.CustomItems");
			propsClass = tryLoadClass("net.optifine.CustomItemProperties");
		}

		this.customItemsClass = itemsClass;
		this.customItemPropertiesClass = propsClass;

		if (itemsClass == null || propsClass == null) {
			this.propertiesConstructor = null;
			this.ruleTableFields = null;
			this.pathField = null;
			return;
		}

		this.ruleTableFields = findRuleTableFields(itemsClass, propsClass);
		this.propertiesConstructor = findPropertiesConstructor(propsClass);
		this.pathField = findPathField(propsClass);
	}

	Class<?> customItemsClass() {
		return customItemsClass;
	}

	Class<?> customItemPropertiesClass() {
		return customItemPropertiesClass;
	}

	Constructor<?> propertiesConstructor() {
		return propertiesConstructor;
	}

	List<Field> ruleTableFields() {
		return ruleTableFields;
	}

	Field pathField() {
		return pathField;
	}

	boolean classesResolved() {
		return customItemsClass != null && customItemPropertiesClass != null;
	}

	boolean introspectionComplete() {
		return classesResolved() && ruleTableFields != null && !ruleTableFields.isEmpty() && propertiesConstructor != null;
	}

	int ruleTableFieldCount() {
		return ruleTableFields == null ? 0 : ruleTableFields.size();
	}

	private static Class<?> tryLoadClass(String name) {
		try {
			return Class.forName(name, false, CitClassResolver.class.getClassLoader());
		} catch (Throwable t) {
			return null;
		}
	}

	private static List<Field> findRuleTableFields(Class<?> holderClass, Class<?> ruleClass) {
		List<Field> matches = new ArrayList<>();
		for (Field field : holderClass.getDeclaredFields()) {
			if (!Modifier.isStatic(field.getModifiers())) continue;
			if (!isArrayOfRuleClass(field.getType(), ruleClass)) continue;
			field.setAccessible(true);
			matches.add(field);
		}
		return matches;
	}

	private static boolean isArrayOfRuleClass(Class<?> type, Class<?> ruleClass) {
		Class<?> current = type;
		if (current == null || !current.isArray()) return false;
		while (current != null && current.isArray()) {
			current = current.getComponentType();
		}
		return current != null && ruleClass.isAssignableFrom(current);
	}

	private static Constructor<?> findPropertiesConstructor(Class<?> propsClass) {
		Constructor<?> best = null;
		for (Constructor<?> ctor : propsClass.getDeclaredConstructors()) {
			Class<?>[] params = ctor.getParameterTypes();
			if (params.length != 2) continue;
			if (!Properties.class.isAssignableFrom(params[0])) continue;
			if (params[1] != String.class) continue;
			ctor.setAccessible(true);
			best = ctor;
			break;
		}
		return best;
	}

	private static Field findPathField(Class<?> propsClass) {
		for (String candidate : new String[]{"basePath", "path"}) {
			try {
				Field field = propsClass.getDeclaredField(candidate);
				if (field.getType() == String.class) {
					field.setAccessible(true);
					return field;
				}
			} catch (NoSuchFieldException ignored) {
			}
		}
		return null;
	}
}
