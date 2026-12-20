package com.swordskins;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public class SwordSkinsClient implements ClientModInitializer {
	public static final String MOD_ID = "swordskins";
	public static KeyMapping OPEN_MENU;

	@Override
	public void onInitializeClient() {
		ModConfig.load();
		ModContainer container = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow();

		// Каждый скин — встроенный мини-ресурспак, в котором только netherite_sword.png
		for (SkinRegistry.Skin skin : SkinRegistry.SKINS) {
			ResourceLoader.registerBuiltinPack(skin.packId(), container,
					Component.literal("Sword Skin #" + skin.number()), PackActivationType.NORMAL);
		}

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		// По умолчанию правый Shift. Менять: Настройки -> Управление -> Скины мечей
		OPEN_MENU = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.swordskins.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (OPEN_MENU.consumeClick()) {
				if (client.screen == null && client.player != null) {
					client.setScreen(new SwordMenuScreen());
				}
			}
		});
	}
}
