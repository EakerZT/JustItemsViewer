package eakerzt.jiv.gui.search;

import eakerzt.jiv.api.ingredients.IIngredientHelper;
import eakerzt.jiv.api.ingredients.ITypedIngredient;
import eakerzt.jiv.api.ingredients.subtypes.UidContext;
import eakerzt.jiv.api.runtime.IIngredientManager;
import eakerzt.jiv.common.config.SearchMode;
import eakerzt.jiv.common.search.CombinedSearchables;
import eakerzt.jiv.common.search.ISearchable;
import eakerzt.jiv.common.search.PrefixInfo;
import eakerzt.jiv.common.search.PrefixedSearchable;
import eakerzt.jiv.gui.ingredients.IListElement;
import eakerzt.jiv.gui.ingredients.IListElementInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;
import xyz.eaker.etlib.api.search.IETSearchStorage;
import xyz.eaker.etlib.api.search.IETSearchStorageBuilder;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

public class ElementSearch implements IElementSearch {
	private static final Logger LOGGER = LogManager.getLogger();

	private final Map<PrefixInfo<IListElementInfo<?>, IListElement<?>>, PrefixedSearchable<IListElementInfo<?>, IListElement<?>>> prefixedSearchables = new IdentityHashMap<>();
	private final CombinedSearchables<IListElement<?>> combinedSearchables = new CombinedSearchables<>();
	private final Map<Object, IListElement<?>> allElements = new HashMap<>();
	private final PrefixInfo<IListElementInfo<?>, IListElement<?>> noPrefix;

	public ElementSearch(
		ElementPrefixParser elementPrefixParser,
		Collection<IListElementInfo<?>> infos,
		IIngredientManager ingredientManager
	) {
		this.noPrefix = elementPrefixParser.getNoPrefix();

		for (IListElementInfo<?> info : infos) {
			IListElement<?> element = info.getElement();
			Object uid = getUid(info.getTypedIngredient(), ingredientManager);
			this.allElements.put(uid, element);
		}

		for (PrefixInfo<IListElementInfo<?>, IListElement<?>> prefixInfo : elementPrefixParser.allPrefixInfos()) {
			IETSearchStorageBuilder<IListElement<?>> storageBuilder = prefixInfo.createStorageBuilder();

			SearchMode searchMode = prefixInfo.getMode();
			if (searchMode != SearchMode.DISABLED) {
				for (IListElementInfo<?> info : infos) {
					Collection<String> strings = prefixInfo.getStrings(info);
					IListElement<?> element = info.getElement();
					for (String string : strings) {
						putIfNotBlank(storageBuilder, string, element);
					}
				}
			}
			IETSearchStorage<IListElement<?>> searchStorage = storageBuilder.build();
			var prefixedSearchable = new PrefixedSearchable<>(searchStorage, prefixInfo);
			this.prefixedSearchables.put(prefixInfo, prefixedSearchable);
			this.combinedSearchables.addSearchable(prefixedSearchable);
		}
	}

	@Override
	public Set<IListElement<?>> getSearchResults(ElementPrefixParser.TokenInfo tokenInfo) {
		String token = tokenInfo.token();
		if (token.isEmpty()) {
			return Set.of();
		}

		Set<IListElement<?>> results = Collections.newSetFromMap(new IdentityHashMap<>());

		PrefixInfo<IListElementInfo<?>, IListElement<?>> prefixInfo = tokenInfo.prefixInfo();
		if (prefixInfo == noPrefix) {
			combinedSearchables.getSearchResults(token, results::addAll);
			return results;
		}
		final ISearchable<IListElement<?>> searchable = this.prefixedSearchables.get(prefixInfo);
		if (searchable == null || searchable.getMode() == SearchMode.DISABLED) {
			combinedSearchables.getSearchResults(token, results::addAll);
			return results;
		}
		searchable.getSearchResults(token, results::addAll);
		return results;
	}

	@Override
	public <T> void add(IListElementInfo<T> info, IIngredientManager ingredientManager) {
		IListElement<T> element = info.getElement();
		Object uid = getUid(element.getTypedIngredient(), ingredientManager);
		this.allElements.put(uid, element);

		for (PrefixedSearchable<IListElementInfo<?>, IListElement<?>> prefixedSearchable : this.prefixedSearchables.values()) {
			SearchMode searchMode = prefixedSearchable.getMode();
			if (searchMode != SearchMode.DISABLED) {
				Collection<String> strings = prefixedSearchable.getStrings(info);
				IETSearchStorage<IListElement<?>> storage = prefixedSearchable.getSearchStorage();
				for (String string : strings) {
					putIfNotBlank(storage, string, element);
				}
			}
		}
	}

	static <T> void putIfNotBlank(IETSearchStorageBuilder<T> storageBuilder, String string, T element) {
		String trimmedString = string.trim();
		if (!trimmedString.isEmpty()) {
			storageBuilder.put(trimmedString, element);
		}
	}

	static <T> void putIfNotBlank(IETSearchStorage<T> storage, String string, T element) {
		String trimmedString = string.trim();
		if (!trimmedString.isEmpty()) {
			storage.put(trimmedString, element);
		}
	}

	private static <T> Object getUid(ITypedIngredient<T> typedIngredient, IIngredientManager ingredientManager) {
		IIngredientHelper<T> ingredientHelper = ingredientManager.getIngredientHelper(typedIngredient.getType());
		return ingredientHelper.getUid(typedIngredient.getIngredient(), UidContext.Ingredient);
	}

	@Override
	public @Nullable <T> IListElement<T> findElement(ITypedIngredient<T> ingredient, IIngredientHelper<T> ingredientHelper) {
		Object ingredientUid = ingredientHelper.getUid(ingredient.getIngredient(), UidContext.Ingredient);
		IListElement<?> listElement = allElements.get(ingredientUid);
		if (listElement != null && listElement.getTypedIngredient().getType().equals(ingredient.getType())) {
			@SuppressWarnings("unchecked")
			IListElement<T> cast = (IListElement<T>) listElement;
			return cast;
		}
		return null;
	}

	@Override
	public Collection<IListElement<?>> getAllIngredients() {
		return Collections.unmodifiableCollection(allElements.values());
	}

	@Override
	public void logStatistics() {
		this.prefixedSearchables.forEach((prefixInfo, value) -> {
			if (prefixInfo.getMode() != SearchMode.DISABLED) {
				IETSearchStorage<IListElement<?>> storage = value.getSearchStorage();
				LOGGER.info("ElementSearch {} Storage Stats: {}", prefixInfo, storage.statistics());
			}
		});
	}
}
