package eakerzt.jiv.api.runtime;

import eakerzt.jiv.api.ingredients.ITypedIngredient;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Objects;

/**
 * Gives access to JIV's ingredient bookmarks.
 *
 * Get the instance from {@link IJivRuntime#getBookmarkManager()}.
 *
 * @since 29.36.0
 */
@ApiStatus.NonExtendable
public interface IBookmarkManager {
	/**
	 * An ingredient entry with a target quantity to place into a bookmark subgroup.
	 */
	record GroupEntry(ITypedIngredient<?> ingredient, long amount) {
		public GroupEntry {
			Objects.requireNonNull(ingredient, "ingredient");
			amount = Math.max(1L, amount);
		}
	}

	/**
	 * Returns whether the ingredient is bookmarked.
	 *
	 * @since 29.36.0
	 */
	boolean contains(ITypedIngredient<?> ingredient);

	/**
	 * Adds the ingredient to JIV's bookmarks.
	 *
	 * @return true if the ingredient was added, or false if it was already bookmarked.
	 * @since 29.36.0
	 */
	boolean add(ITypedIngredient<?> ingredient);

	/**
	 * Removes the ingredient from JIV's bookmarks.
	 *
	 * @return true if the ingredient was removed, or false if it was not bookmarked.
	 * @since 29.36.0
	 */
	boolean remove(ITypedIngredient<?> ingredient);

	/**
	 * Creates a new bookmark subgroup on the active bookmark page and populates it with the given entries.
	 *
	 * @param entries ingredients and target quantities to add into the new subgroup
	 * @param todo    whether the subgroup should use TODO list layout
	 * @param linked  whether the subgroup should link recipes into a crafting chain
	 * @return the allocated subgroup id (&gt; 0), or {@code -1} if no entries were added
	 */
	default int addSubgroup(List<GroupEntry> entries, boolean todo, boolean linked) {
		return -1;
	}

	/**
	 * Creates a new linked TODO bookmark subgroup on the active bookmark page.
	 *
	 * @param entries ingredients and target quantities to add into the new subgroup
	 * @return the allocated subgroup id (&gt; 0), or {@code -1} if no entries were added
	 */
	default int addSubgroup(List<GroupEntry> entries) {
		return addSubgroup(entries, true, true);
	}
}
