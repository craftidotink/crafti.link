package fr.gatien.crafti.ink.optifine.cit;

final class CitIdentityKey {

	private final Object target;

	CitIdentityKey(Object target) {
		this.target = target;
	}

	static Object of(Object target) {
		return new CitIdentityKey(target);
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(target);
	}

	@Override
	public boolean equals(Object other) {
		if (!(other instanceof CitIdentityKey)) return false;
		return ((CitIdentityKey) other).target == this.target;
	}
}
