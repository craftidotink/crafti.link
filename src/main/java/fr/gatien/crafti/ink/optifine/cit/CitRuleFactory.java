package fr.gatien.crafti.ink.optifine.cit;

import java.util.Properties;

final class CitRuleFactory {

	private final CitClassResolver resolver;

	CitRuleFactory(CitClassResolver resolver) {
		this.resolver = resolver;
	}

	Object create(Properties props, String path) throws Exception {
		return resolver.propertiesConstructor().newInstance(props, path);
	}
}
