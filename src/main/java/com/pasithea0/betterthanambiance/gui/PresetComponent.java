package com.pasithea0.betterthanambiance.gui;

import com.pasithea0.betterthanambiance.config.AmbiencePreset;
import net.minecraft.client.gui.options.components.ToggleableOptionComponent;
import net.minecraft.client.option.OptionEnum;

/**
 * The preset selector at the top of the page.
 *
 * <p>It behaves like any other option control (a slider over the preset names), but a change is not just a stored
 * value: the chosen preset writes its whole table through {@link AmbiencePreset#apply()}, so the remaining rows
 * update immediately. The label is computed by the option itself, which is why it reads Custom as soon as the player
 * moves any other slider off the preset's table.</p>
 */
public final class PresetComponent extends ToggleableOptionComponent<AmbiencePreset> {
	public PresetComponent(OptionEnum<AmbiencePreset> option) {
		super(option);
	}

	@Override
	protected void onChanged() {
		super.onChanged();
		AmbiencePreset preset = option.value;
		if (preset != null) {
			preset.apply();
		}
	}

	/** The reset arrow on the row returns to the realistic mix, not only to the stored value. */
	@Override
	public void resetValue() {
		option.set(AmbiencePreset.REALISTIC);
		AmbiencePreset.REALISTIC.apply();
	}

	@Override
	public boolean isDefault() {
		return AmbiencePreset.active() == AmbiencePreset.REALISTIC;
	}
}
