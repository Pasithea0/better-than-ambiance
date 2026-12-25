package com.pasithea0.betterthanambiance.gui;

import com.pasithea0.betterthanambiance.config.AmbiencePreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.options.components.ToggleableOptionComponent;
import net.minecraft.client.option.OptionEnum;

/**
 * The preset selector at the top of the page.
 *
 * <p>A change here is not just a stored value: the chosen preset writes its whole table through {@link
 * AmbiencePreset#apply()}, and the page is then re-read from those options. That second step is what the player sees —
 * each row keeps its own copy of the value inside a slider widget, so without it the settings change but the page keeps
 * showing the old numbers and each row has to be touched before it agrees.</p>
 *
 * <p>The work hangs off the click rather than off {@link #onChanged()}, because BTA calls that while initialising a row:
 * applying a preset there would rewrite hand-tuned values every time the page opens.</p>
 */
public final class PresetComponent extends ToggleableOptionComponent<AmbiencePreset> {
	/** Guards the re-read below: an initialised row calls back into the component while we are already applying. */
	private boolean applying;

	public PresetComponent(OptionEnum<AmbiencePreset> option) {
		super(option);
	}

	@Override
	protected void buttonClicked(int x, int y, int button, int mouseX, int mouseY, int width, int height) {
		super.buttonClicked(x, y, button, mouseX, mouseY, width, height);
		applySelected();
	}

	/** The reset arrow on the row returns to the realistic mix, not only to the stored value. */
	@Override
	public void resetValue() {
		option.set(AmbiencePreset.REALISTIC);
		applySelected();
	}

	@Override
	public boolean isDefault() {
		return AmbiencePreset.active() == AmbiencePreset.REALISTIC;
	}

	private void applySelected() {
		AmbiencePreset preset = option.value;
		if (preset == null || applying) {
			return;
		}
		applying = true;
		try {
			preset.apply();
			AmbianceOptionsPage.refresh(Minecraft.getMinecraft());
		} finally {
			applying = false;
		}
	}
}
