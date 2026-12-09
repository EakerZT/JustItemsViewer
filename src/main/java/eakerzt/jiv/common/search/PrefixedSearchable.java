package eakerzt.jiv.common.search;

import eakerzt.jiv.common.config.SearchMode;
import xyz.eaker.etlib.api.search.IETSearchStorage;

import java.util.Collection;
import java.util.function.Consumer;

public class PrefixedSearchable<T, I> implements ISearchable<I> {
	private final IETSearchStorage<I> searchStorage;
	private final PrefixInfo<T, I> prefixInfo;

	public PrefixedSearchable(IETSearchStorage<I> searchStorage, PrefixInfo<T, I> prefixInfo) {
		this.searchStorage = searchStorage;
		this.prefixInfo = prefixInfo;
	}

	public IETSearchStorage<I> getSearchStorage() {
		return searchStorage;
	}

	public Collection<String> getStrings(T element) {
		return prefixInfo.getStrings(element);
	}

	@Override
	public SearchMode getMode() {
		return prefixInfo.getMode();
	}

	@Override
	public void getSearchResults(String token, Consumer<Collection<I>> resultsConsumer) {
		searchStorage.getSearchResults(token, resultsConsumer);
	}

	@Override
	public void getAllElements(Consumer<Collection<I>> resultsConsumer) {
		searchStorage.getAllElements(resultsConsumer);
	}
}
