package eakerzt.jiv.common.search;

import eakerzt.jiv.api.search.ISearchStorage;
import eakerzt.jiv.api.search.ISearchStorageBuilder;
import eakerzt.jiv.api.search.ISearchStorageBuilderFactory;
import xyz.eaker.etlib.api.search.ETSearch;
import xyz.eaker.etlib.api.search.IETSearchStorage;
import xyz.eaker.etlib.api.search.IETSearchStorageBuilder;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * Bridges ETLib's pluggable {@link ETSearch} storage backend into JIV's
 * {@link ISearchStorageBuilderFactory} API.
 */
public final class ETSearchBridge {

	private static final ISearchStorageBuilderFactory BUILDER_FACTORY = new ISearchStorageBuilderFactory() {
		@Override
		public <T> ISearchStorageBuilder<T> create() {
			return adaptBuilder(ETSearch.createStorageBuilder());
		}

		@Override
		public <T> ISearchStorageBuilder<T> create(String id) {
			return adaptBuilder(ETSearch.createStorageBuilder(id));
		}
	};

	private ETSearchBridge() {}

	public static ISearchStorageBuilderFactory builderFactory() {
		return BUILDER_FACTORY;
	}

	private static <T> ISearchStorageBuilder<T> adaptBuilder(IETSearchStorageBuilder<T> delegate) {
		return new ISearchStorageBuilder<>() {
			@Override
			public void put(String key, T value) {
				delegate.put(key, value);
			}

			@Override
			public ISearchStorage<T> build() {
				return adaptStorage(delegate.build());
			}
		};
	}

	private static <T> ISearchStorage<T> adaptStorage(IETSearchStorage<T> delegate) {
		return new ISearchStorage<>() {
			@Override
			public void getSearchResults(String token, Consumer<Collection<T>> resultsConsumer) {
				delegate.getSearchResults(token, resultsConsumer);
			}

			@Override
			public void getAllElements(Consumer<Collection<T>> resultsConsumer) {
				delegate.getAllElements(resultsConsumer);
			}

			@Override
			public void put(String key, T value) {
				delegate.put(key, value);
			}

			@Override
			public String statistics() {
				return delegate.statistics();
			}
		};
	}
}
