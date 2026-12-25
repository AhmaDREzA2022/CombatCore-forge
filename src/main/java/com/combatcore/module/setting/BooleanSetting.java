package com.combatcore.module.setting;

/**
 * Simple on/off setting. Stored as boolean, shown as "Name: ON/OFF" in the GUI.
 */
public class BooleanSetting extends Setting<Boolean> {

	public BooleanSetting(String name, boolean defaultValue) {
		super(name, Boolean.valueOf(defaultValue));
	}

	@Override
	protected Boolean sanitize(Boolean value) {
		return value == null ? Boolean.FALSE : value;
	}

	public boolean get() {
		return Boolean.TRUE.equals(getValue());
	}

	public void set(boolean value) {
		setValue(Boolean.valueOf(value));
	}

	public void toggle() {
		set(!get());
	}

	public String getDisplayString() {
		return getName() + ": " + (get() ? "ON" : "OFF");
	}
}
