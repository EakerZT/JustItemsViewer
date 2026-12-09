package eakerzt.jiv.common.search;

import eakerzt.jiv.common.collect.SetMultiMap;
import xyz.eaker.etlib.api.search.ETSearch;
import xyz.eaker.etlib.api.search.IETSearchStorage;
import xyz.eaker.etlib.api.search.IETSearchStorageBuilder;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public class LimitedStringStorageBuilder<T> implements IETSearchStorageBuilder<T> {
	private final SetMultiMap<String, T> multiMap = new SetMultiMap<>(() -> Collections.newSetFromMap(new IdentityHashMap<>()));
	private final IETSearchStorageBuilder<Set<T>> storageBuilder;

	public LimitedStringStorageBuilder(String id) {
		this.storageBuilder = ETSearch.createStorageBuilder(id);
	}

	@Override
	public void put(String key, T value) {
		boolean isNewKey = !multiMap.containsKey(key);
		multiMap.put(key, value);
		if (isNewKey) {
			Set<T> set = multiMap.get(key);
			storageBuilder.put(key, set);
		}
	}

	@Override
	public IETSearchStorage<T> build() {
		IETSearchStorage<Set<T>> searchStorage = this.storageBuilder.build();
		return new LimitedStringStorage<>(searchStorage, multiMap);
	}
}
