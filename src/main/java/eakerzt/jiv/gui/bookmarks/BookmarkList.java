package eakerzt.jiv.gui.bookmarks;

import com.mojang.serialization.Codec;
import eakerzt.jiv.api.constants.VanillaTypes;
import eakerzt.jiv.api.helpers.ICodecHelper;
import eakerzt.jiv.api.helpers.IGuiHelper;
import eakerzt.jiv.api.ingredients.ITypedIngredient;
import eakerzt.jiv.api.recipe.IFocusFactory;
import eakerzt.jiv.api.recipe.IRecipeManager;
import eakerzt.jiv.api.recipe.RecipeIngredientRole;
import eakerzt.jiv.api.recipe.types.IRecipeType;
import eakerzt.jiv.api.runtime.IBookmarkManager;
import eakerzt.jiv.api.runtime.IIngredientManager;
import eakerzt.jiv.common.config.IClientConfig;
import eakerzt.jiv.common.input.UserInput;
import eakerzt.jiv.gui.bookmarks.planning.BookmarkGroupSummary;
import eakerzt.jiv.gui.bookmarks.planning.RecipeChain;
import eakerzt.jiv.gui.config.IBookmarkConfig;
import eakerzt.jiv.gui.overlay.bookmarks.BookmarkOverlay;
import eakerzt.jiv.gui.overlay.elements.IElement;
import eakerzt.jiv.gui.overlay.ingredients.IIngredientGridSource;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class BookmarkList implements IIngredientGridSource, IBookmarkManager {
	private List<IBookmark> bookmarksList;
	private final List<BookmarkPage> pages = new ArrayList<>();
	private int namespace;
	private @Nullable IBookmark draggedBookmark;
	private int draggedInput = -1;
	private int draggedGroup = -1;
	private List<IBookmark> dragOriginalOrder = List.of();
	private final Map<IBookmark, BookmarkState> dragOriginalStates = new IdentityHashMap<>();
	private @Nullable BookmarkPage dragSource;
	private List<IBookmark> dragPayload = List.of();
	private @Nullable BookmarkGroup dragGroupSettings;

	public boolean isCrossNamespaceDrag() { return dragSource != null && page() != dragSource; }
	public boolean isDragActive() { return draggedBookmark != null; }
	public int activeDragGroup() { return isCrossNamespaceDrag() ? -1 : draggedGroup; }

	private void restoreDragSource() {
		if (dragSource == null) return;
		dragSource.bookmarks.clear();
		dragSource.bookmarks.addAll(dragOriginalOrder);
		dragSource.states.clear();
		dragOriginalStates.forEach((b, s) -> dragSource.states.put(b, s.copy()));
	}

	/** Browsing never wraps, creates a space, or removes the source payload. */
	public boolean browseDragNamespace(int delta) {
		if (dragSource == null || draggedInput >= 0) return false;
		int next = namespace + delta;
		if (next < 0 || next >= pages.size()) return false;
		restoreDragSource();
		namespace = next;
		bookmarksList = page().bookmarks;
		refreshDragLayout();
		return true;
	}

	public boolean canDropDragged(int group) {
		if (draggedBookmark == null) return false;
		return draggedGroup >= 0 || bookmarksList.stream().noneMatch(b ->
				b != draggedBookmark && state(b).group == group && matchesCollection(b, draggedBookmark));
	}

	/** Called only on release, after the destination has been validated. */
	public boolean transferDragged(int index, int group) {
		if (!isCrossNamespaceDrag() || !canDropDragged(group)) return false;
		restoreDragSource();
		int destinationGroup = draggedGroup >= 0 ? page().nextGroupId() : group;
		if (draggedGroup >= 0) page().groups.put(destinationGroup, dragGroupSettings.copy());
		int insertion = Math.clamp(index, 0, bookmarksList.size());
		for (IBookmark entry : dragPayload) {
			BookmarkState copy = dragOriginalStates.get(entry).copy();
			copy.group = destinationGroup;
			page().states.put(entry, copy);
		}
		bookmarksList.addAll(insertion, dragPayload);
		dragSource.bookmarks.removeIf(b -> dragPayload.stream().anyMatch(member -> member == b));
		for (IBookmark entry : dragPayload) dragSource.states.remove(entry);
		cleanupEmptyGroups(dragSource);
		refreshDragLayout();
		return true;
	}

	public boolean transferDraggedToNewNamespace(boolean after) {
		if (dragSource == null || draggedInput >= 0) return false;
		restoreDragSource();
		int insertion = namespace + (after ? 1 : 0);
		pages.add(insertion, new BookmarkPage());
		namespace = insertion;
		bookmarksList = page().bookmarks;
		return transferDragged(0, 0);
	}

	private static void cleanupEmptyGroups(BookmarkPage space) {
		space.groups.keySet().removeIf(g -> g != 0 && space.bookmarks.stream().noneMatch(b -> space.state(b).group == g));
	}

	public void beginDrag(IBookmark bookmark, int inputSlot) {
		dragSource = page();
		dragPayload = List.of(bookmark);
		draggedBookmark = bookmark;
		draggedGroup = -1;
		draggedInput = inputSlot;
		dragOriginalOrder = new ArrayList<>(bookmarksList);
		dragOriginalStates.clear();
		for (IBookmark entry : bookmarksList) dragOriginalStates.put(entry, state(entry).copy());
		refreshDragLayout();
	}

	public void finishDrag(boolean commit) {
		if (draggedBookmark == null) return;
		if (!commit) {
			restoreDragSource();
			namespace = pages.indexOf(dragSource);
			bookmarksList = page().bookmarks;
		}
		if (commit) cleanupEmptyGroups(page());
		draggedBookmark = null;
		draggedGroup = -1;
		dragOriginalOrder = List.of();
		dragOriginalStates.clear();
		dragSource = null;
		dragPayload = List.of();
		dragGroupSettings = null;
		refreshDragLayout();
		if (commit) changed();
	}

	public void beginGroupDrag(int group) {
		var members = getGroupBookmarks(group);
		if (group == 0 || members.isEmpty()) return;
		beginDrag(members.getFirst(), -1);
		draggedGroup = group;
		dragPayload = List.copyOf(members);
		dragGroupSettings = page().groups.getOrDefault(group, new BookmarkGroup()).copy();
		refreshDragLayout();
	}

	private record LayoutGroup(int id, List<IBookmark> members) {}

	private List<LayoutGroup> layoutGroups() {
		List<LayoutGroup> result = new ArrayList<>();
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		List<IBookmark> defaults = new ArrayList<>();
		for (IBookmark bookmark : bookmarksList) {
			int group = state(bookmark).group;
			if (group == 0) {
				defaults.add(bookmark);
				continue;
			}
			if (!seen.add(group)) continue;
			if (!defaults.isEmpty()) {
				result.add(new LayoutGroup(0, List.copyOf(defaults)));
				defaults.clear();
			}
			result.add(new LayoutGroup(group, getGroupBookmarks(group)));
		}
		if (!defaults.isEmpty()) result.add(new LayoutGroup(0, List.copyOf(defaults)));
		return result;
	}

	private void normalizeLayoutOrder() {
		var ordered = layoutGroups().stream().flatMap(group -> group.members().stream()).toList();
		bookmarksList.clear();
		bookmarksList.addAll(ordered);
	}

	public void moveBookmarkToGroup(IBookmark bookmark, int index, int group) {
		if (draggedInput >= 0 && draggedBookmark != null) return;
		normalizeLayoutOrder();
		int old = identityIndex(bookmark);
		if (old < 0 || index < 0 || index >= bookmarksList.size()) return;
		if (bookmarksList.stream()
				.anyMatch(b -> b != bookmark && state(b).group == group && matchesCollection(b, bookmark)))
			return;
		bookmarksList.remove(old);
		bookmarksList.add(index, bookmark);
		state(bookmark).group = group;
		changed();
	}

	public boolean moveGroupRelative(int group, IBookmark target, boolean after) {
		if (group == 0 || state(target).group == group) return false;
		normalizeLayoutOrder();
		var members = new ArrayList<>(getGroupBookmarks(group));
		if (members.isEmpty() || identityIndex(target) < 0) return false;
		int targetGroup = state(target).group;
		bookmarksList.removeIf(b -> state(b).group == group);
		int index = identityIndex(target);
		if (targetGroup != 0) {
			var targets = getGroupBookmarks(targetGroup);
			index = identityIndex(after ? targets.getLast() : targets.getFirst());
		}
		bookmarksList.addAll(index + (after ? 1 : 0), members);
		changed();
		return true;
	}

	private void refreshDragLayout() {
		layout = null;
		for (SourceListChangedListener listener : listeners) listener.onSourceListChanged();
	}

	private boolean isDraggedCell(IElement<?> element) {
		return draggedBookmark != null && !isCrossNamespaceDrag()
				&& (draggedGroup >= 0
						? element.getBookmark()
								.filter(b -> state(b).group == draggedGroup)
								.isPresent()
						: element.getBookmark().orElse(null) == draggedBookmark)
				&& (draggedInput < 0
						|| element instanceof BookmarkCell<?> cell && cell.slot == draggedInput);
	}

	private <T> IElement<T> dragCell(IElement<T> element) {
		return isDraggedCell(element) ? new BookmarkDragPlaceholder<>(element) : element;
	}

	private int layoutColumns;
	private List<Integer> layoutRows = List.of();
	private BookmarkPageLayout pageLayout;
	private List<IElement<?>> layout;
	private final Map<IBookmark, BookmarkRecipeData> recipeData = new IdentityHashMap<>();
	private final Map<Integer, RecipeChain.Result> calculations = new HashMap<>();

	private final IRecipeManager recipeManager;
	private final IFocusFactory focusFactory;
	private final IIngredientManager ingredientManager;
	private final RegistryAccess registryAccess;
	private final IBookmarkConfig bookmarkConfig;
	private final IClientConfig clientConfig;
	private final IGuiHelper guiHelper;
	private final ICodecHelper codecHelper;
	private final List<SourceListChangedListener> listeners = new ArrayList<>();
	private final BookmarkFactory bookmarkFactory;
	private final Codec<IBookmark> bookmarkCodec;

	public BookmarkList(
			IRecipeManager recipeManager,
			IFocusFactory focusFactory,
			IIngredientManager ingredientManager,
			RegistryAccess registryAccess,
			IBookmarkConfig bookmarkConfig,
			IClientConfig clientConfig,
			IGuiHelper guiHelper,
			ICodecHelper codecHelper,
			BookmarkFactory bookmarkFactory,
			Codec<IBookmark> bookmarkCodec) {
		pages.add(new BookmarkPage());
		bookmarksList = pages.getFirst().bookmarks;
		this.recipeManager = recipeManager;
		this.focusFactory = focusFactory;
		this.ingredientManager = ingredientManager;
		this.registryAccess = registryAccess;
		this.bookmarkConfig = bookmarkConfig;
		this.clientConfig = clientConfig;
		this.guiHelper = guiHelper;
		this.codecHelper = codecHelper;
		this.bookmarkFactory = bookmarkFactory;
		this.bookmarkCodec = bookmarkCodec;
	}

	public boolean add(IBookmark value) {
		if (!addToListWithoutNotifying(value, clientConfig.bookmarkAddPosition().get().isFront())) {
			return false;
		}
		notifyListenersOfChange();
		save();
		return true;
	}

	public void moveBookmark(IBookmark previousBookmark, IBookmark newBookmark, int offset) {
		if (!bookmarksList.contains(newBookmark) || !bookmarksList.contains(previousBookmark)) {
			return;
		}
		int i = identityIndex(previousBookmark);
		moveBookmark(newBookmark, Math.floorMod(i + offset, bookmarksList.size()));
	}

	public void moveBookmark(IBookmark bookmark, int index) {
		if (draggedBookmark != null && draggedInput >= 0) return;
		normalizeLayoutOrder();
		int oldIndex = identityIndex(bookmark);
		if (oldIndex < 0 || index < 0 || index >= bookmarksList.size() || oldIndex == index) {
			return;
		}
		Objects.checkIndex(index, bookmarksList.size());
		IBookmark target = bookmarksList.get(index);
		bookmarksList.remove(oldIndex);
		if (target != null) {
			int targetGroup = state(target).group;
			if (draggedBookmark != null
					&& bookmarksList.stream()
							.anyMatch(b -> state(b).group == targetGroup && matchesCollection(b, bookmark))) {
				bookmarksList.add(oldIndex, bookmark);
				return;
			}
			state(bookmark).group = targetGroup;
		}
		bookmarksList.add(index, bookmark);

		notifyListenersOfChange();
		save();
	}

	public void moveBookmarkToFront(IBookmark value) {
		moveBookmark(value, 0);
	}

	public boolean contains(IBookmark value) {
		return find(value, 0) != null;
	}

	@Override
	public boolean contains(ITypedIngredient<?> ingredient) {
		return contains(bookmarkFactory.create(ingredient));
	}

	public <T> boolean onElementBookmarked(
			IElement<T> element, UserInput input, BookmarkOverlay bookmarkOverlay) {
		if (bookmarkOverlay.isBookmarkElementUnderMouse(
				element, input.getMouseX(), input.getMouseY())) {
			return removeElement(element);
		}

		ITypedIngredient<T> ingredient = element.getTypedIngredient();
		IBookmark bookmark = bookmarkFactory.create(ingredient);
		toggleInGroup(bookmark, 0, 0);
		return true;
	}

	@Override
	public boolean add(ITypedIngredient<?> ingredient) {
		IBookmark bookmark = bookmarkFactory.create(ingredient);
		return add(bookmark);
	}

	@Override
	public int addSubgroup(List<GroupEntry> entries, boolean todo, boolean linked) {
		if (entries == null || entries.isEmpty()) {
			return -1;
		}
		int groupId = page().nextGroupId();
		BookmarkGroup settings = new BookmarkGroup();
		settings.todo = todo;
		settings.linked = linked;
		page().groups.put(groupId, settings);

		boolean front = clientConfig.bookmarkAddPosition().get().isFront();
		int insertIndex = front ? 0 : bookmarksList.size();
		int added = 0;
		for (GroupEntry entry : entries) {
			if (entry == null || entry.ingredient() == null) {
				continue;
			}
			IBookmark bookmark = bookmarkFactory.create(entry.ingredient());
			BookmarkState st = page().state(bookmark);
			st.group = groupId;
			st.multiplier = Math.max(1L, entry.amount());
			bookmarksList.add(insertIndex + added, bookmark);
			added++;
		}
		if (added == 0) {
			page().groups.remove(groupId);
			return -1;
		}
		notifyListenersOfChange();
		save();
		return groupId;
	}

	public void toggleBookmark(IBookmark bookmark) {
		toggleInGroup(bookmark, 0, bookmark instanceof RecipeBookmark<?, ?> ? 1 : 0);
	}

	private boolean matchesCollection(IBookmark a, IBookmark b) {
		return a instanceof RecipeBookmark<?, ?> recipe && b instanceof RecipeBookmark<?, ?> other
				? recipe.sameRecipe(other) : a.equals(b);
	}

	public boolean containsUngrouped(IBookmark bookmark) {
		return bookmarksList.stream().anyMatch(b -> state(b).group == 0 && matchesCollection(b, bookmark));
	}

	public boolean removeElement(IElement<?> element) {
		IBookmark owner = element.getBookmark().orElse(null);
		if (owner == null || identityIndex(owner) < 0) return false;
		if (!(element instanceof BookmarkCell<?> cell) || !(owner instanceof RecipeBookmark<?, ?>))
			return remove(owner);
		BookmarkRecipeData data = data(owner).orElse(null);
		if (data == null) return false;
		BookmarkState state = state(owner);
		var display = data.displaySlots(state, ingredientManager).stream()
				.filter(slot -> slot.slot().index() == cell.slot).findFirst();
		if (display.isEmpty()) return false;
		display.get().sources().forEach(slot -> state.removedSlots.add(slot.index()));
		if (cell.role == RecipeIngredientRole.OUTPUT && data.slots().stream()
				.noneMatch(slot -> slot.role() == RecipeIngredientRole.OUTPUT && !state.removedSlots.contains(slot.index())))
			return remove(owner);
		changed();
		return true;
	}

	public void removeNamespace() {
		finishDrag(false);
		pages.remove(namespace);
		if (pages.isEmpty()) pages.add(new BookmarkPage());
		namespace = Math.min(namespace, pages.size() - 1);
		bookmarksList = page().bookmarks;
		recipeData.clear();
		changed();
	}

	public boolean remove(IBookmark ingredient) {
		IBookmark existing =
				bookmarksList.stream()
						.filter(b -> b == ingredient)
						.findFirst()
						.orElseGet(() -> find(ingredient, 0));
		if (existing == null) return false;
		discard(existing);
		notifyListenersOfChange();
		save();
		return true;
	}

	@Override
	public boolean remove(ITypedIngredient<?> ingredient) {
		return remove(bookmarkFactory.create(ingredient));
	}

	public void setFromConfigFile(List<IBookmark> bookmarks) {
		BookmarkPage page = new BookmarkPage();
		for (IBookmark bookmark : bookmarks)
			if (!page.bookmarks.contains(bookmark)) page.bookmarks.add(bookmark);
		setWorkspace(List.of(page), 0);
	}

	private boolean addToListWithoutNotifying(IBookmark value, boolean addToFront) {
		if (find(value, 0) != null) return false;
		if (addToFront) bookmarksList.addFirst(value);
		else bookmarksList.add(value);
		page().state(value);
		return true;
	}

	@Override
	public List<IElement<?>> getElements() {
		if (layoutColumns == 0)
			return bookmarksList.stream().<IElement<?>>map(b -> dragCell(b.getElement())).toList();
		if (layout == null) layout = buildLayout();
		return draggedBookmark == null
				? layout
				: layout.stream().<IElement<?>>map(this::dragCell).toList();
	}

	private List<IElement<?>> buildLayout() {
		List<IElement<?>> cells = new ArrayList<>();
		calculations.clear();
		for (var segment : layoutGroups()) {
			int groupId = segment.id();
			BookmarkGroup group = page().groups.get(groupId);
			List<IBookmark> members = segment.members();
			if (members.isEmpty()) continue;
			pad(cells, groupId);
			List<RecipeChain.Recipe> recipes = new ArrayList<>();
			for (IBookmark member : getGroupBookmarks(groupId))
				if (member instanceof RecipeBookmark<?, ?> recipe) {
					BookmarkRecipeData data =
							recipeData.computeIfAbsent(
									member,
									ignored ->
											BookmarkRecipeData.create(
													recipe, recipeManager, focusFactory));
					recipes.add(data.asRecipe(member, state(member), ingredientManager));
				}
			var result = RecipeChain.calculate(recipes, group.linked);
			calculations.put(groupId, result);
			for (IBookmark member : members) {
				BookmarkState state = state(member);
				if (group.todo) pad(cells, groupId);
				if (member instanceof RecipeBookmark<?, ?>) {
					BookmarkRecipeData data = recipeData.get(member);
					long crafts = result.crafts().getOrDefault(member, state.multiplier);
					List<BookmarkRecipeData.DisplaySlot> ordered =
							new ArrayList<>(data.displaySlots(state, ingredientManager));
					ordered.sort(
							Comparator.comparing(
									display ->
											display.slot().role() != RecipeIngredientRole.OUTPUT));
					for (BookmarkRecipeData.DisplaySlot display : ordered) {
						BookmarkRecipeData.Slot slot = display.slot();
						if (slot.role() != RecipeIngredientRole.INPUT
								&& slot.role() != RecipeIngredientRole.OUTPUT) continue;
						boolean output = slot.role() == RecipeIngredientRole.OUTPUT;
						if ((!group.todo || group.collapsed || state.collapsed) && !output)
							continue;
						if (!output
								&& group.todo
								&& layoutColumns > 1
								&& isRowStart(cells.size()))
							cells.add(BookmarkCell.gap(groupId));
						var ingredient = display.ingredient();
						var key = BookmarkRecipeData.key(ingredient, ingredientManager);
						boolean finalOutput = output && result.outputs().containsKey(key);
						boolean remainder = output && result.remainders().containsKey(key);
						if (group.linked && group.collapsed && output && !finalOutput && !remainder)
							continue;
						long amount =
								slot.reusable()
										? display.amount()
										: RecipeChain.multiply(display.amount(), crafts);
						cells.add(
								new BookmarkCell<>(
												ingredientManager.normalizeTypedIngredient(
														ingredient),
												member,
												groupId,
												slot.index(),
												slot.role(),
												amount,
												crafts,
												slot.reusable(),
												slot.chance(),
												finalOutput,
												remainder)
										.withCandidates(
												slot.candidates(),
												slot.tagKey(),
												state.choices.getOrDefault(slot.index(), 0)));
					}
					if (data.slots().isEmpty()) cells.add(member.getElement());
				} else {
					cells.add(
							new BookmarkCell<>(
									member.getElement().getTypedIngredient(),
									member,
									groupId,
									-1,
									RecipeIngredientRole.RENDER_ONLY,
									state.multiplier,
									0,
									false,
									1,
									false,
									false));
				}
			}
			pad(cells, groupId);
		}
		return List.copyOf(cells);
	}

	private boolean isRowStart(int index) {
		return pageLayout == null ? index % layoutColumns == 0 : pageLayout.isRowStart(index);
	}

	private void pad(List<IElement<?>> cells, int group) {
		int padding = pageLayout == null ? (layoutColumns - cells.size() % layoutColumns) % layoutColumns
				: pageLayout.paddingToNextRow(cells.size());
		for (int i = 0; i < padding; i++) cells.add(BookmarkCell.gap(group));
	}

	public void setLayoutColumns(int columns) {
		setLayoutRows(columns, List.of());
	}

	/** Paged grids supply their actual unblocked row capacities; other views retain their layout. */
	public void setLayoutRows(int columns, List<Integer> rows) {
		columns = Math.max(1, columns);
		if (layoutColumns != columns || !layoutRows.equals(rows)) {
			layoutColumns = columns;
			layoutRows = List.copyOf(rows);
			pageLayout = rows.isEmpty() ? null : new BookmarkPageLayout(rows);
			layout = null;
		}
	}

	public BookmarkPage page() {
		return pages.get(namespace);
	}

	public BookmarkState state(IBookmark bookmark) {
		return page().state(bookmark);
	}

	/** A visible result of a collapsed group must reopen that group before toggling its recipe. */
	public void toggleRecipeCollapsed(IBookmark bookmark) {
		var state = state(bookmark);
		var group = page().groups.get(state.group);
		if (group != null && group.collapsed) group.collapsed = false;
		else state.collapsed = !state.collapsed;
		changed();
	}

	public List<BookmarkPage> getPages() {
		return List.copyOf(pages);
	}

	public int getNamespace() {
		return namespace;
	}

	public void setWorkspace(List<BookmarkPage> loaded, int selected) {
		pages.clear();
		pages.addAll(loaded);
		if (pages.isEmpty()) pages.add(new BookmarkPage());
		namespace = Math.clamp(selected, 0, pages.size() - 1);
		bookmarksList = page().bookmarks;
		recipeData.clear();
		notifyListenersOfChange();
	}

	public void changeNamespace(int delta) {
		if (isDragActive()) {
			browseDragNamespace(delta);
			return;
		}
		int next = namespace + delta;
		if (next < 0) next = pages.size() - 1;
		if (next >= pages.size()) {
			if (page().bookmarks.isEmpty()) next = 0;
			else {
				pages.add(new BookmarkPage());
				next = pages.size() - 1;
			}
		}
		namespace = next;
		bookmarksList = page().bookmarks;
		notifyListenersOfChange();
		save();
	}

	private int identityIndex(IBookmark bookmark) {
		for (int i = 0; i < bookmarksList.size(); i++)
			if (bookmarksList.get(i) == bookmark) return i;
		return -1;
	}

	private IBookmark find(IBookmark value, int group) {
		return bookmarksList.stream()
				.filter(b -> state(b).group == group && b.equals(value))
				.findFirst()
				.orElse(null);
	}

	public void toggleInGroup(IBookmark bookmark, int group, long multiplier) {
		var existing = bookmarksList.stream()
				.filter(b -> state(b).group == group && matchesCollection(b, bookmark)).toList();
		if (!existing.isEmpty()) {
			for (IBookmark entry : existing) discard(entry);
			changed();
			return;
		}
		BookmarkState state = state(bookmark);
		state.group = group;
		state.multiplier = Math.max(0, multiplier);
		page().groups.computeIfAbsent(group, ignored -> new BookmarkGroup());
		if (clientConfig.bookmarkAddPosition().get().isFront()) bookmarksList.addFirst(bookmark);
		else bookmarksList.add(bookmark);
		notifyListenersOfChange();
		save();
	}

	public void changeQuantity(IBookmark bookmark, long delta) {
		BookmarkState state = state(bookmark);
		state.multiplier =
				delta >= 0
						? RecipeChain.add(state.multiplier, delta)
						: Math.max(0, state.multiplier + delta);
		changed();
	}

	public void cycleChoice(IBookmark bookmark, int slot, int delta) {
		BookmarkRecipeData data = recipeData.get(bookmark);
		if (data == null) return;
		BookmarkState state = state(bookmark);
		data.displaySlots(state, ingredientManager).stream()
				.filter(display -> display.slot().index() == slot)
				.findFirst()
				.ifPresent(display -> display.cycleChoice(state, delta));
		changed();
	}

	public boolean moveRecipeInput(IBookmark bookmark, int source, int target) {
		if (draggedBookmark != null && (bookmark != draggedBookmark || source != draggedInput))
			return false;
		BookmarkRecipeData data = recipeData.get(bookmark);
		if (data == null || !data.moveInput(state(bookmark), source, target, ingredientManager))
			return false;
		changed();
		return true;
	}


	public void groupBookmarks(List<IBookmark> selected, int target) {
		if (selected.isEmpty()) return;
		if (target < 0) {
			target = page().nextGroupId();
			page().groups.put(target, page().groups.get(0).copy());
		}
		for (IBookmark bookmark : selected) state(bookmark).group = target;
		changed();
	}

	public void moveGroup(int group, int target) {
		var targets = getGroupBookmarks(target);
		if (!targets.isEmpty()) moveGroupRelative(group, targets.getFirst(), false);
	}

	private void discard(IBookmark bookmark) {
		int group = state(bookmark).group;
		bookmarksList.remove(identityIndex(bookmark));
		page().states.remove(bookmark);
		recipeData.remove(bookmark);
		if (group != 0 && getGroupBookmarks(group).isEmpty()) page().groups.remove(group);
	}

	public void removeGroup(int group) {
		for (IBookmark bookmark : getGroupBookmarks(group)) discard(bookmark);
		if (group != 0) page().groups.remove(group);
		changed();
	}

	public void changed() {
		notifyListenersOfChange();
		save();
	}

	private void save() {
		if (draggedBookmark != null) return;
		bookmarkConfig.saveWorkspace(
				recipeManager,
				focusFactory,
				guiHelper,
				ingredientManager,
				registryAccess,
				codecHelper,
				getPages(),
				namespace,
				bookmarkCodec);
	}

	public Optional<RecipeChain.Result> calculation(int group) {
		getElements();
		return Optional.ofNullable(calculations.get(group));
	}

	public record GroupSummary(
			BookmarkGroupSummary amounts,
			Map<Object, ITypedIngredient<?>> materials,
			Map<Object, Long> containers,
			List<CraftingRequirement> craftingRequirements) {}

	public record CraftingRequirement(ITypedIngredient<?> ingredient, long amount,
			eakerzt.jiv.api.gui.drawable.IDrawable icon) {}

	public GroupSummary groupSummary(int group, Map<Object, Long> inventory) {
		return groupSummary(group, inventory, null);
	}

	public GroupSummary groupSummary(int group, Map<Object, Long> inventory,
			eakerzt.jiv.gui.bookmarks.planning.BookmarkCraftPlan.@Nullable Mode mode) {
		getElements();
		var recipes = new ArrayList<RecipeChain.Recipe>();
		var targets = new LinkedHashMap<Object, Long>();
		var ingredients = materials(group);
		for (var bookmark : getGroupBookmarks(group)) {
			var data = recipeData.get(bookmark);
			if (data != null) recipes.add(data.asRecipe(bookmark, state(bookmark), ingredientManager));
			else if (bookmark.getType() == BookmarkType.INGREDIENT) {
				var ingredient = bookmark.getElement().getTypedIngredient();
				var key = BookmarkRecipeData.key(ingredient, ingredientManager);
				ingredients.put(key, ingredient);
				targets.merge(key, Math.max(1, state(bookmark).multiplier), RecipeChain::add);
			}
		}
		var settings = page().groups.get(group);
		var amounts = BookmarkGroupSummary.calculate(
				recipes, settings != null && settings.linked, targets, inventory, mode);
		var containers = new LinkedHashMap<Object, Long>();
		for (var bookmark : getGroupBookmarks(group)) {
			// Only crafting recipes consume items according to the crafting-remainder contract.
			if (!(bookmark instanceof RecipeBookmark<?, ?> recipe)
					|| !(recipe.getRecipe() instanceof RecipeHolder<?> holder)
					|| !(holder.value() instanceof CraftingRecipe crafting)) continue;
			var data = recipeData.get(bookmark);
			if (data == null) continue;
			long crafts = amounts.calculation().crafts().getOrDefault(bookmark, 0L);
			if (crafts == 0) continue;
			for (var returned : data.craftingRemainders(crafting, state(bookmark)).values()) {
				ingredientManager.createTypedIngredient(VanillaTypes.ITEM_STACK, returned, false)
						.ifPresent(typed -> {
							var key = BookmarkRecipeData.key(typed, ingredientManager);
							ingredients.put(key, typed);
							containers.merge(key, RecipeChain.multiply(crafts, returned.getCount()), RecipeChain::add);
						});
			}
		}
		var craftingRequirements = new ArrayList<CraftingRequirement>();
		for (var bookmark : getGroupBookmarks(group)) {
			var needed = amounts.calculation().neededByRecipe().get(bookmark);
			if (needed == null || needed.isEmpty()) continue;
			var icon = bookmark.getElement().createRenderOverlay();
			needed.forEach((key, amount) -> {
				var ingredient = ingredients.get(key);
				if (ingredient != null) craftingRequirements.add(new CraftingRequirement(ingredient, amount, icon));
			});
		}
		return new GroupSummary(amounts, Map.copyOf(ingredients), Map.copyOf(containers), List.copyOf(craftingRequirements));
	}

	public Map<Object, eakerzt.jiv.api.ingredients.ITypedIngredient<?>> materials(int group) {
		Map<Object, eakerzt.jiv.api.ingredients.ITypedIngredient<?>> values = new LinkedHashMap<>();
		for (IBookmark bookmark : bookmarksList)
			if (state(bookmark).group == group && recipeData.containsKey(bookmark))
				for (var slot : recipeData.get(bookmark).slots()) {
					if (state(bookmark).removedSlots.contains(slot.index())) continue;
					var ingredient = slot.selected(state(bookmark));
					values.put(BookmarkRecipeData.key(ingredient, ingredientManager), ingredient);
				}
		return values;
	}

	public RecipeChain.Result calculateWithInventory(int group, Map<Object, Long> inventory) {
		getElements();
		var recipes = new ArrayList<RecipeChain.Recipe>();
		for (IBookmark bookmark : bookmarksList)
			if (state(bookmark).group == group && recipeData.containsKey(bookmark))
				recipes.add(
						recipeData
								.get(bookmark)
								.asRecipe(bookmark, state(bookmark), ingredientManager));
		return RecipeChain.calculate(recipes, true, inventory);
	}

	public List<IBookmark> getGroupBookmarks(int group) {
		return bookmarksList.stream().filter(b -> state(b).group == group).toList();
	}

	public Optional<BookmarkRecipeData> data(IBookmark bookmark) {
		getElements();
		return Optional.ofNullable(recipeData.get(bookmark));
	}

	public List<IElement<?>> getBookmarkElements() {
		// Sorting indices refer to owners, never to transient drag placeholders.
		return layoutGroups().stream()
				.flatMap(group -> group.members().stream())
				.<IElement<?>>map(IBookmark::getElement)
				.toList();
	}

	@Override
	public boolean containsElement(IElement<?> element) {
		return getElements().contains(element)
				|| bookmarksList.stream().anyMatch(bookmark -> bookmark.getElement() == element);
	}

	@Nullable
	public <R> RecipeBookmark<R, ?> getMatchingBookmark(IRecipeType<R> recipeType, R recipe) {
		for (IBookmark bookmark : bookmarksList) {
			if (bookmark instanceof RecipeBookmark<?, ?> recipeBookmark) {
				if (state(bookmark).group == 0 && recipeBookmark.isRecipe(recipeType, recipe)) {
					@SuppressWarnings("unchecked")
					RecipeBookmark<R, ?> castBookmark = (RecipeBookmark<R, ?>) recipeBookmark;
					return castBookmark;
				}
			}
		}
		return null;
	}

	public boolean isEmpty() {
		return pages.stream().allMatch(p -> p.bookmarks.isEmpty() && p.unresolved.isEmpty());
	}

	@Override
	public void addSourceListChangedListener(SourceListChangedListener listener) {
		listeners.add(listener);
	}

	private void notifyListenersOfChange() {
		if (draggedBookmark != null) {
			refreshDragLayout();
			return;
		}
		// A group can contain the same ingredient/recipe once; independent groups keep independent
		// counts.
		List<IBookmark> unique = new ArrayList<>();
		for (IBookmark bookmark : new ArrayList<>(bookmarksList)) {
			IBookmark duplicate =
					unique.stream()
							.filter(
									b ->
											state(b).group == state(bookmark).group
													&& b.equals(bookmark))
							.findFirst()
							.orElse(null);
			if (duplicate == null) unique.add(bookmark);
			else {
				state(duplicate).multiplier =
						RecipeChain.add(state(duplicate).multiplier, state(bookmark).multiplier);
				page().states.remove(bookmark);
				recipeData.remove(bookmark);
			}
		}
		bookmarksList.clear();
		bookmarksList.addAll(unique);
		layout = null;
		for (SourceListChangedListener listener : listeners) {
			listener.onSourceListChanged();
		}
	}
}
