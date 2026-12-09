package eakerzt.jiv.test;

import eakerzt.jiv.common.search.LimitedStringStorage;
import eakerzt.jiv.common.search.LimitedStringStorageBuilder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import xyz.eaker.etlib.api.search.IETSearchStorage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class LimitedStringStorageTest {
	@Test
	public void backingIndexStoresEachKeyOnce() {
		RecordingSearchStorage<Set<String>> backingStorage = new RecordingSearchStorage<>();
		LimitedStringStorage<String> limitedStringStorage = new LimitedStringStorage<>(backingStorage);

		limitedStringStorage.put("alpha", "first");
		limitedStringStorage.put("alpha", "second");

		Assertions.assertEquals(List.of("alpha"), backingStorage.keys);

		Set<String> results = new HashSet<>();
		limitedStringStorage.getSearchResults("alpha", results::addAll);

		Assertions.assertEquals(Set.of("first", "second"), results);
	}

	@Test
	public void sharesValuesAddedBeforeAndAfterBuildingETLibIndex() {
		LimitedStringStorageBuilder<String> builder = new LimitedStringStorageBuilder<>("tags");
		builder.put("alpha", "first");
		builder.put("alpha", "second");
		IETSearchStorage<String> limitedStringStorage = builder.build();
		limitedStringStorage.put("alpha", "third");
		limitedStringStorage.put("beta", "fourth");

		Set<String> results = new HashSet<>();
		limitedStringStorage.getSearchResults("alpha", results::addAll);
		Assertions.assertEquals(Set.of("first", "second", "third"), results);

		results.clear();
		limitedStringStorage.getSearchResults("beta", results::addAll);
		Assertions.assertEquals(Set.of("fourth"), results);
	}

	private static class RecordingSearchStorage<T> implements IETSearchStorage<T> {
		private final List<String> keys = new ArrayList<>();
		private final List<T> values = new ArrayList<>();

		@Override
		public void getSearchResults(String token, Consumer<Collection<T>> resultsConsumer) {
			resultsConsumer.accept(values);
		}

		@Override
		public void getAllElements(Consumer<Collection<T>> resultsConsumer) {
			resultsConsumer.accept(values);
		}

		@Override
		public void put(String key, T value) {
			keys.add(key);
			values.add(value);
		}

		@Override
		public String statistics() {
			return "RecordingSearchStorage";
		}
	}

}
