package com.combatcore.gui;

import com.combatcore.CombatCoreMod;
import com.combatcore.config.ConfigManager;
import com.combatcore.module.Module;
import com.combatcore.module.setting.BooleanSetting;
import com.combatcore.module.setting.ModeSetting;
import com.combatcore.module.setting.NumberSetting;
import com.combatcore.module.setting.Setting;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.List;

/**
 * Simple ClickGUI for Combat Core (Forge 1.8.9).
 * Left-click toggles modules / cycles modes / toggles booleans / drags number sliders.
 * Right-click expands settings.
 */
public class ClickGuiScreen extends GuiScreen {

	private static final int PANEL_X = 20;
	private static final int PANEL_Y = 20;
	private static final int PANEL_WIDTH = 150;
	private static final int MODULE_HEIGHT = 14;
	private static final int SETTING_HEIGHT = 12;

	private Module expanded;
	private NumberSetting dragging;

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		List<Module> modules = CombatCoreMod.MODULES.getModules();
		int y = PANEL_Y;

		drawRect(PANEL_X, PANEL_Y - 14, PANEL_X + PANEL_WIDTH, PANEL_Y, 0xCC000000);
		this.fontRendererObj.drawStringWithShadow("Combat Core", PANEL_X + 4, PANEL_Y - 11, 0xFFFFFF);

		for (Module module : modules) {
			boolean hovered = mouseX >= PANEL_X && mouseX <= PANEL_X + PANEL_WIDTH
					&& mouseY >= y && mouseY < y + MODULE_HEIGHT;

			int bg = module.isEnabled() ? 0xAA2E7D32 : (hovered ? 0xAA424242 : 0xAA212121);
			drawRect(PANEL_X, y, PANEL_X + PANEL_WIDTH, y + MODULE_HEIGHT, bg);
			this.fontRendererObj.drawStringWithShadow(module.getName(), PANEL_X + 4, y + 3,
					module.isEnabled() ? 0x55FF55 : 0xFFFFFF);

			y += MODULE_HEIGHT;

			if (module == this.expanded) {
				for (Setting<?> setting : module.getSettings()) {
					drawRect(PANEL_X + 2, y, PANEL_X + PANEL_WIDTH - 2, y + SETTING_HEIGHT, 0xAA000000);

					if (setting instanceof NumberSetting) {
						NumberSetting ns = (NumberSetting) setting;
						this.fontRendererObj.drawStringWithShadow(ns.getDisplayString(), PANEL_X + 6, y + 2, 0xCCCCCC);

						int barX = PANEL_X + 6;
						int barW = PANEL_WIDTH - 16;
						int barY = y + SETTING_HEIGHT - 4;
						drawRect(barX, barY, barX + barW, barY + 2, 0xFF555555);
						int fill = (int) (ns.getFraction() * barW);
						drawRect(barX, barY, barX + fill, barY + 2, 0xFF4CAF50);
					} else if (setting instanceof BooleanSetting) {
						BooleanSetting bs = (BooleanSetting) setting;
						int color = bs.get() ? 0x55FF55 : 0xFF5555;
						this.fontRendererObj.drawStringWithShadow(bs.getDisplayString(), PANEL_X + 6, y + 2, color);
					} else if (setting instanceof ModeSetting) {
						ModeSetting ms = (ModeSetting) setting;
						this.fontRendererObj.drawStringWithShadow(ms.getDisplayString(), PANEL_X + 6, y + 2, 0x55AAFF);
					} else {
						this.fontRendererObj.drawStringWithShadow(setting.getName(), PANEL_X + 6, y + 2, 0xCCCCCC);
					}

					y += SETTING_HEIGHT;
				}
			}
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		List<Module> modules = CombatCoreMod.MODULES.getModules();
		int y = PANEL_Y;

		for (Module module : modules) {
			if (mouseX >= PANEL_X && mouseX <= PANEL_X + PANEL_WIDTH
					&& mouseY >= y && mouseY < y + MODULE_HEIGHT) {
				if (mouseButton == 0) {
					module.toggle();
					ConfigManager.markDirty();
				} else if (mouseButton == 1) {
					this.expanded = (this.expanded == module) ? null : module;
				}
				return;
			}
			y += MODULE_HEIGHT;

			if (module == this.expanded) {
				for (Setting<?> setting : module.getSettings()) {
					if (mouseX >= PANEL_X && mouseX <= PANEL_X + PANEL_WIDTH
							&& mouseY >= y && mouseY < y + SETTING_HEIGHT) {

						if (mouseButton == 0) {
							if (setting instanceof NumberSetting) {
								this.dragging = (NumberSetting) setting;
								updateSlider((NumberSetting) setting, mouseX);
							} else if (setting instanceof BooleanSetting) {
								((BooleanSetting) setting).toggle();
								ConfigManager.markDirty();
							} else if (setting instanceof ModeSetting) {
								((ModeSetting) setting).cycle();
								ConfigManager.markDirty();
							}
						}
						return;
					}
					y += SETTING_HEIGHT;
				}
			}
		}
		super.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
		if (this.dragging != null) {
			updateSlider(this.dragging, mouseX);
		}
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		this.dragging = null;
		super.mouseReleased(mouseX, mouseY, state);
	}

	private void updateSlider(NumberSetting ns, int mouseX) {
		int barX = PANEL_X + 6;
		int barW = PANEL_WIDTH - 16;
		float frac = (mouseX - barX) / (float) barW;
		ns.setValue(Integer.valueOf(ns.valueAtFraction(frac)));
		ConfigManager.markDirty();
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE || keyCode == CombatCoreMod.GUI_KEY.getKeyCode()) {
			ConfigManager.saveNow();
			CombatCoreMod.suppressGuiOpen();
			this.mc.displayGuiScreen(null);
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void onGuiClosed() {
		ConfigManager.saveNow();
	}
}
