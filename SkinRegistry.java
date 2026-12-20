package com.swordskins;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.resources.Identifier;

/**
 * Список скинов. Скины — это только нумерованные ресурспаки в resourcepacks/skinN/
 * (внутри только netherite_sword: текстура и/или модель с позицией руки).
 *
 * Чтобы добавить новый:
 *  1) положи resourcepacks/skinN/ (pack.mcmeta + assets/minecraft/textures/item/netherite_sword.png
 *     и/или assets/minecraft/models/item/netherite_sword.json)
 *  2) положи превью assets/swordskins/textures/gui/skins/skinN.png
 *  3) добавь размер превью (16 или 64) в массив PREVIEW_SIZES ниже.
 */
public final class SkinRegistry {
	/** Размер (в пикселях) превью каждого скина по порядку: skin1, skin2, ... */
	private static final int[] PREVIEW_SIZES = {16, 16, 16, 64, 64, 64, 64, 64, 16};

	public record Skin(int number, int size) {
		public String id() {
			return "skin" + number;
		}

		public Identifier packId() {
			return Identifier.fromNamespaceAndPath(SwordSkinsClient.MOD_ID, id());
		}

		public Identifier preview() {
			return Identifier.fromNamespaceAndPath(SwordSkinsClient.MOD_ID, "textures/gui/skins/" + id() + ".png");
		}
	}

	public static final List<Skin> SKINS = build();

	private static List<Skin> build() {
		List<Skin> l = new ArrayList<>();
		for (int i = 0; i < PREVIEW_SIZES.length; i++) {
			l.add(new Skin(i + 1, PREVIEW_SIZES[i]));
		}
		return List.copyOf(l);
	}

	public static boolean isSkinPack(String packId) {
		return packId.startsWith(SwordSkinsClient.MOD_ID + ":");
	}

	private SkinRegistry() {
	}
}
