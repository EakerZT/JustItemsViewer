package eakerzt.jiv.common.search;

import eakerzt.jiv.common.config.SearchMode;
import org.jetbrains.annotations.Unmodifiable;
import xyz.eaker.etlib.api.search.IETSearchStorageBuilder;

import java.util.Collection;
import java.util.function.Function;

public class PrefixInfo<T, I> {
	private final String id;
	private final char prefix;
	private final IModeGetter modeGetter;
	private final IStringsGetter<T> stringsGetter;
	private final Function<String, IETSearchStorageBuilder<I>> storageBuilderFactory;

	public PrefixInfo(
		String id,
		char prefix,
		IModeGetter modeGetter,
		IStringsGetter<T> stringsGetter,
		Function<String, IETSearchStorageBuilder<I>> storageBuilderFactory
	) {
		this.id = id;
		this.prefix = prefix;
		this.modeGetter = modeGetter;
		this.stringsGetter = stringsGetter;
		this.storageBuilderFactory = storageBuilderFactory;
	}

	public char getPrefix() {
		return prefix;
	}

	public SearchMode getMode() {
		return modeGetter.getMode();
	}

	public IETSearchStorageBuilder<I> createStorageBuilder() {
		return storageBuilderFactory.apply(id);
	}

	@Unmodifiable
	public Collection<String> getStrings(T element) {
		return this.stringsGetter.getStrings(element);
	}

	@FunctionalInterface
	public interface IStringsGetter<T> {
		@Unmodifiable
		Collection<String> getStrings(T element);
	}

	@FunctionalInterface
	public interface IModeGetter {
		SearchMode getMode();
	}

	@Override
	public String toString() {
		return "PrefixInfo{" + id + '}';
	}
}
