package com.swordskins;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Хранит настройки в config/swordskins.properties: тема, колонки и строки сетки. */
public final class ModConfig {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("swordskins.properties");
	public static final int MIN_COLS = 2, MAX_COLS = 10, MIN_ROWS = 1, MAX_ROWS = 5;

	public static int theme = 0;
	public static int cols = 4;
	public static int rows = 2;

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				Properties p = new Properties();
				try (InputStream in = Files.newInputStream(FILE)) {
					p.load(in);
				}
				theme = Integer.parseInt(p.getProperty("theme", "0").trim());
				cols = Integer.parseInt(p.getProperty("cols", "4").trim());
				rows = Integer.parseInt(p.getProperty("rows", "2").trim());
			}
		} catch (Exception ignored) {
		}
		clamp();
	}

	public static void clamp() {
		cols = Math.max(MIN_COLS, Math.min(MAX_COLS, cols));
		rows = Math.max(MIN_ROWS, Math.min(MAX_ROWS, rows));
	}

	public static void save() {
		try {
			Properties p = new Properties();
			p.setProperty("theme", Integer.toString(theme));
			p.setProperty("cols", Integer.toString(cols));
			p.setProperty("rows", Integer.toString(rows));
			try (OutputStream out = Files.newOutputStream(FILE)) {
				p.store(out, "Sword Skins");
			}
		} catch (IOException ignored) {
		}
	}

	private ModConfig() {
	}
}
