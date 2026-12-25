package com.combatcore.module.setting;

/**
 * Cycling mode setting. Value is the index into the modes array.
 * Click in the GUI advances to the next mode.
 */
public class ModeSetting extends Setting<Integer> {

	private final String[] modes;

	public ModeSetting(String name, int defaultIndex, String... modes) {
		super(name, Integer.valueOf(clamp(defaultIndex, 0, modes.length - 1)));
		this.modes = modes;
	}

	@Override
	protected Integer sanitize(Integer value) {
		if (value == null) {
			return Integer.valueOf(0);
		}
		return Integer.valueOf(clamp(value.intValue(), 0, this.modes.length - 1));
	}

	public int getIndex() {
		return getValue().intValue();
	}

	public String getMode() {
		return this.modes[getIndex()];
	}

	public String[] getModes() {
		return this.modes;
	}

	public void cycle() {
		int next = (getIndex() + 1) % this.modes.length;
		setValue(Integer.valueOf(next));
	}

	public String getDisplayString() {
		return getName() + ": " + getMode();
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
