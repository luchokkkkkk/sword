package com.swordskins;

/** Цветовые темы меню (все цвета ARGB, непрозрачные). */
public final class Themes {
	public record Theme(String name, int bg, int card, int cardHover, int slot, int accent, int text, int muted, int btn, int off) {
	}

	public static final Theme[] ALL = {
			new Theme("Тёмная",   0xFF14161C, 0xFF1E222B, 0xFF2A303D, 0xFF0E1015, 0xFFE0455B, 0xFFFFFFFF, 0xFF8A93A6, 0xFF252A35, 0xFF454B5A),
			new Theme("Светлая",  0xFFF3F4F8, 0xFFFFFFFF, 0xFFE9ECF5, 0xFFE3E6EF, 0xFFE0455B, 0xFF1B1E27, 0xFF6B7387, 0xFFE3E6EF, 0xFFB5BBCB),
			new Theme("Океан",    0xFF0E1A2B, 0xFF15263D, 0xFF1D3452, 0xFF0A1423, 0xFF38BDF8, 0xFFEAF4FF, 0xFF7F95B2, 0xFF1A2E49, 0xFF3C5170),
			new Theme("Лес",      0xFF101A14, 0xFF182A1F, 0xFF20382A, 0xFF0B130E, 0xFF4ADE80, 0xFFECF8F0, 0xFF86A394, 0xFF1D3326, 0xFF3D5446),
			new Theme("Фиолет",   0xFF17121F, 0xFF211A2E, 0xFF2C2340, 0xFF100C17, 0xFFA78BFA, 0xFFF3EEFF, 0xFF9488B0, 0xFF281F3A, 0xFF4B4062),
			new Theme("Незерит",  0xFF1A1214, 0xFF281B1E, 0xFF352328, 0xFF120C0E, 0xFFFF7A59, 0xFFFFEFEA, 0xFFB08C88, 0xFF33232A, 0xFF5C4246),
	};

	public static Theme current() {
		int i = Math.floorMod(ModConfig.theme, ALL.length);
		return ALL[i];
	}

	private Themes() {
	}
}
