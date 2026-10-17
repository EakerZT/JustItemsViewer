package eakerzt.jiv.api.gui.buttons;

/**
 * Growth direction of a recipe's side-button group.
 * UP preserves the legacy column layout. LEFT and RIGHT form one horizontal row.
 * With LEFT, the anchor is the rightmost button and the visible buttons retain
 * their logical left-to-right order (transfer, bookmark, then plugin buttons).
 */
public enum RecipeButtonDirection {
	UP,
	DOWN,
	LEFT,
	RIGHT
}
