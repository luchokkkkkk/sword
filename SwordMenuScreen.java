package com.swordskins;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * Меню выбора вида незеритового меча. Всё рисуется вручную (свой шрифт Fira Sans, темы).
 * Мечи подписаны только номерами. Размер сетки (колонки x строки), клавиша и тема настраиваются.
 */
public class SwordMenuScreen extends Screen {
	private static final FontDescription UI_FONT =
			new FontDescription.Resource(Identifier.fromNamespaceAndPath(SwordSkinsClient.MOD_ID, "ui"));
	private static final FontDescription TITLE_FONT =
			new FontDescription.Resource(Identifier.fromNamespaceAndPath(SwordSkinsClient.MOD_ID, "title"));
	private static final Identifier DEFAULT_ICON =
			Identifier.fromNamespaceAndPath(SwordSkinsClient.MOD_ID, "textures/gui/skins/default.png");

	private static final int BTN_H = 22, DOT = 14, DOT_GAP = 6, KEY_W = 190;
	private static final int[][] PRESETS = {{4, 2}, {4, 3}, {4, 4}, {5, 4}};

	/** Область, по которой можно кликнуть (заполняется при рисовании). */
	private record Hit(int x, int y, int w, int h, Runnable action) {
	}

	/** null = стандартный ванильный меч */
	private final List<SkinRegistry.Skin> entries = new ArrayList<>();
	private final List<Hit> hits = new ArrayList<>();
	private final float[] hover;
	private float openAnim = 0f;
	private int page = 0;
	private boolean listening = false;
	private boolean settings = false;

	// раскладка
	private int px, py, pw, ph, perPage, pageCount, footY, dotsX, prevX, nextX;
	private int cols, rows, cardW, cardH, gap, gx, gy;

	public SwordMenuScreen() {
		super(Component.literal("Sword Skins"));
		entries.add(null);
		entries.addAll(SkinRegistry.SKINS);
		hover = new float[entries.size()];
	}

	// ---------- шрифт ----------
	private static Component ui(String s) {
		return Component.literal(s).withStyle(st -> st.withFont(UI_FONT));
	}

	private static Component title(String s) {
		return Component.literal(s).withStyle(st -> st.withFont(TITLE_FONT));
	}

	private void text(GuiGraphics g, String s, int x, int y, int color) {
		g.drawString(this.font, ui(s), x, y, color, false);
	}

	private void textRight(GuiGraphics g, String s, int rx, int y, int color) {
		Component c = ui(s);
		g.drawString(this.font, c, rx - this.font.width(c), y, color, false);
	}

	private void textCentered(GuiGraphics g, String s, int cx, int y, int color) {
		Component c = ui(s);
		g.drawString(this.font, c, cx - this.font.width(c) / 2, y, color, false);
	}

	private void titleCentered(GuiGraphics g, String s, int cx, int y, int color) {
		Component c = title(s);
		g.drawString(this.font, c, cx - this.font.width(c) / 2, y, color, false);
	}

	// ---------- утилиты рисования ----------
	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
		r = Math.min(r, Math.min(w, h) / 2);
		for (int i = 0; i < r; i++) {
			double d = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, c);
			g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, c);
		}
		g.fill(x, y + r, x + w, y + h - r, c);
	}

	/** Смешивает два цвета (t=0 -> a, t=1 -> b), результат непрозрачный. */
	private static int mix(int a, int b, float t) {
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int gr = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | (r << 16) | (gr << 8) | bl;
	}

	private static int alpha(int color, int a) {
		return (a << 24) | (color & 0xFFFFFF);
	}

	/** Кнопка с текстом. Возвращает true, если на неё наведена мышь. */
	private boolean button(GuiGraphics g, Themes.Theme t, int x, int y, int w, int h, String label, boolean active,
			boolean enabled, int mx, int my, Runnable action) {
		boolean hov = enabled && inside(mx, my, x, y, w, h);
		int bg = !enabled ? t.card() : active ? t.accent() : hov ? t.cardHover() : t.btn();
		rrect(g, x, y, w, h, 6, bg);
		textCentered(g, label, x + w / 2, y + (h - 8) / 2 + 1, active ? t.bg() : enabled ? t.text() : t.off());
		if (enabled && action != null) {
			hits.add(new Hit(x, y, w, h, action));
		}
		return hov;
	}

	// ---------- раскладка ----------
	private void layout() {
		ModConfig.clamp();
		pw = Math.min(width - 24, 700);
		ph = Math.min(height - 24, 400);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		footY = py + ph - 36;

		cols = ModConfig.cols;
		rows = ModConfig.rows;
		gap = cols >= 8 ? 4 : 6;
		int areaW = pw - 44;
		int areaH = ph - 58 - 50;
		int availW = (areaW - (cols - 1) * gap) / cols;
		int availH = (areaH - (rows - 1) * gap) / rows;
		cardW = Math.min(availW, 76);
		while (cardW > 14 && cardHeight(cardW) > availH) {
			cardW--;
		}
		cardH = cardHeight(cardW);
		perPage = cols * rows;
		pageCount = Math.max(1, (entries.size() + perPage - 1) / perPage);
		page = Math.min(page, pageCount - 1);

		int usedW = cols * cardW + (cols - 1) * gap;
		int usedH = rows * cardH + (rows - 1) * gap;
		gx = px + (pw - usedW) / 2;
		gy = py + 58 + Math.max(0, (areaH - usedH) / 2);

		prevX = px + pw / 2 - 56;
		nextX = px + pw / 2 + 34;
		int dotsW = Themes.ALL.length * DOT + (Themes.ALL.length - 1) * DOT_GAP;
		dotsX = px + pw - 22 - dotsW;
	}

	private static int pad(int cw) {
		return Math.max(3, cw / 11);
	}

	private static int cardHeight(int cw) {
		int p = pad(cw);
		return (cw - 2 * p) + p + 17;
	}

	// ---------- логика ----------
	private String currentSkinId() {
		PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
		for (String id : repo.getSelectedIds()) {
			if (SkinRegistry.isSkinPack(id)) {
				return id.substring(SwordSkinsClient.MOD_ID.length() + 1);
			}
		}
		return null;
	}

	private void apply(SkinRegistry.Skin skin) {
		Minecraft mc = Minecraft.getInstance();
		PackRepository repo = mc.getResourcePackRepository();
		List<String> ids = new ArrayList<>(repo.getSelectedIds());
		ids.removeIf(SkinRegistry::isSkinPack);
		if (skin != null) {
			ids.add(skin.packId().toString());
		}
		repo.setSelected(ids);
		mc.options.updateResourcePacks(repo);
	}

	private String keyName() {
		return SwordSkinsClient.OPEN_MENU.getTranslatedKeyMessage().getString();
	}

	private void bindKey(InputConstants.Key key) {
		SwordSkinsClient.OPEN_MENU.setKey(key);
		KeyMapping.resetMapping();
		Minecraft.getInstance().options.save();
	}

	private void setGrid(int c, int r) {
		ModConfig.cols = c;
		ModConfig.rows = r;
		ModConfig.clamp();
		ModConfig.save();
	}

	// ---------- рисование ----------
	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		hits.clear();
		layout();
		Themes.Theme t = Themes.current();
		int line = mix(t.bg(), t.muted(), 0.22f);
		openAnim = Math.min(1f, openAnim + delta * 0.18f);
		float e = 1f - (1f - openAnim) * (1f - openAnim);

		g.fill(0, 0, width, height, ((int) (0xB8 * e)) << 24);

		g.pose().pushMatrix();
		g.pose().translate(0f, (1f - e) * 14f);

		// тень, рамка, фон
		rrect(g, px - 5, py - 5, pw + 10, ph + 10, 14, 0x28000000);
		rrect(g, px - 3, py - 3, pw + 6, ph + 6, 12, 0x40000000);
		rrect(g, px - 1, py - 1, pw + 2, ph + 2, 11, line);
		rrect(g, px, py, pw, ph, 10, t.bg());
		// лёгкий блик сверху
		g.fillGradient(px + 4, py + 2, px + pw - 4, py + 46, alpha(t.accent(), 0x1C), alpha(t.accent(), 0x00));

		// шапка
		rrect(g, px + 18, py + 14, 4, 26, 2, t.accent());
		g.drawString(this.font, title(settings ? "Настройки" : "Скины мечей"), px + 30, py + 15, t.text(), false);
		text(g, settings ? "Клавиша, размер сетки, тема" : "Незеритовый меч · " + SkinRegistry.SKINS.size() + " вариантов",
				px + 30, py + 33, t.muted());
		textRight(g, "Esc — закрыть", px + pw - 22, py + 20, t.muted());
		g.fill(px + 18, py + 50, px + pw - 18, py + 51, line);

		if (settings) {
			renderSettings(g, t, line, mouseX, mouseY);
		} else {
			renderGrid(g, t, mouseX, mouseY);
		}
		renderFooter(g, t, line, mouseX, mouseY);

		g.pose().popMatrix();
	}

	private void renderGrid(GuiGraphics g, Themes.Theme t, int mouseX, int mouseY) {
		String cur = currentSkinId();
		int start = page * perPage;
		int p = pad(cardW);
		int slot = cardW - 2 * p;
		for (int i = 0; i < perPage; i++) {
			int idx = start + i;
			if (idx >= entries.size()) {
				break;
			}
			SkinRegistry.Skin s = entries.get(idx);
			int cx = gx + (i % cols) * (cardW + gap);
			int cy = gy + (i / cols) * (cardH + gap);
			boolean hov = inside(mouseX, mouseY, cx, cy, cardW, cardH);
			hover[idx] += ((hov ? 1f : 0f) - hover[idx]) * Math.min(1f, 0.35f);
			cy -= Math.round(hover[idx] * 2f);

			boolean selected = (s == null) ? cur == null : s.id().equals(cur);
			if (selected) {
				rrect(g, cx - 3, cy - 3, cardW + 6, cardH + 6, 10, alpha(t.accent(), 0x55));
				rrect(g, cx - 2, cy - 2, cardW + 4, cardH + 4, 9, t.accent());
			}
			rrect(g, cx, cy, cardW, cardH, 7, hov ? t.cardHover() : t.card());

			int sx = cx + p;
			int sy = cy + p;
			rrect(g, sx, sy, slot, slot, 5, t.slot());

			// иконка меча
			Identifier icon = s == null ? DEFAULT_ICON : s.preview();
			int tex = s == null ? 16 : s.size();
			int inner = slot - Math.max(4, slot / 6);
			g.pose().pushMatrix();
			g.pose().translate(sx + (slot - inner) / 2f, sy + (slot - inner) / 2f);
			float sc = inner / (float) tex;
			g.pose().scale(sc, sc);
			g.blit(RenderPipelines.GUI_TEXTURED, icon, 0, 0, 0f, 0f, tex, tex, tex, tex);
			g.pose().popMatrix();

			// только номер (у стандартного — «—»)
			String label = s == null ? "—" : Integer.toString(s.number());
			int ly = cy + p + slot + 3;
			int col = selected ? t.accent() : t.text();
			if (cardW >= 40) {
				Component c = title(label);
				g.drawString(this.font, c, cx + (cardW - this.font.width(c)) / 2, ly - 1, col, false);
			} else {
				textCentered(g, label, cx + cardW / 2, ly, col);
			}

			// галочка выбранного
			if (selected) {
				int bx = sx + slot - 9, by = sy + 2;
				rrect(g, bx, by, 7, 7, 3, t.accent());
				g.fill(bx + 1, by + 3, bx + 2, by + 4, t.bg());
				g.fill(bx + 2, by + 4, bx + 3, by + 5, t.bg());
				g.fill(bx + 3, by + 3, bx + 4, by + 4, t.bg());
				g.fill(bx + 4, by + 2, bx + 5, by + 3, t.bg());
				g.fill(bx + 5, by + 1, bx + 6, by + 2, t.bg());
			}

			final SkinRegistry.Skin fs = s;
			hits.add(new Hit(gx + (i % cols) * (cardW + gap), gy + (i / cols) * (cardH + gap), cardW, cardH,
					() -> apply(fs)));
		}
	}

	private void renderSettings(GuiGraphics g, Themes.Theme t, int line, int mx, int my) {
		int colW = Math.min(pw - 60, 420);
		int lx = px + (pw - colW) / 2;
		int rx = lx + colW;
		int y = py + 64;

		// клавиша
		text(g, "Клавиша открытия меню", lx, y + 7, t.text());
		String keyLabel = listening ? "Нажми клавишу или кнопку мыши…" : keyName();
		button(g, t, rx - KEY_W, y, KEY_W, BTN_H, keyLabel, listening, true, mx, my, () -> listening = !listening);
		y += 36;

		// пресеты количества на странице
		text(g, "Мечей на странице", lx, y + 7, t.text());
		int bw = 40;
		for (int i = PRESETS.length - 1; i >= 0; i--) {
			int[] pr = PRESETS[i];
			int n = pr[0] * pr[1];
			int bx = rx - (PRESETS.length - i) * (bw + 4) + 4;
			boolean act = ModConfig.cols == pr[0] && ModConfig.rows == pr[1];
			button(g, t, bx, y, bw, BTN_H, Integer.toString(n), act, true, mx, my, () -> setGrid(pr[0], pr[1]));
		}
		y += 36;

		// своя сетка
		stepper(g, t, "Колонок", lx, rx, y, ModConfig.cols, ModConfig.MIN_COLS, ModConfig.MAX_COLS, mx, my,
				d -> setGrid(ModConfig.cols + d, ModConfig.rows));
		y += 32;
		stepper(g, t, "Строк", lx, rx, y, ModConfig.rows, ModConfig.MIN_ROWS, ModConfig.MAX_ROWS, mx, my,
				d -> setGrid(ModConfig.cols, ModConfig.rows + d));
		y += 36;

		g.fill(lx, y, rx, y + 1, line);
		y += 10;
		textRight(g, "На странице: " + ModConfig.cols + " × " + ModConfig.rows + " = " + (ModConfig.cols * ModConfig.rows)
				+ " мечей · страниц: " + pageCount, rx, y, t.muted());
		y += 22;

		// темы
		text(g, "Тема", lx, y + 3, t.text());
		int cur = Math.floorMod(ModConfig.theme, Themes.ALL.length);
		int tx = rx;
		for (int i = Themes.ALL.length - 1; i >= 0; i--) {
			tx -= 22;
			Themes.Theme th = Themes.ALL[i];
			final int fi = i;
			if (i == cur) {
				rrect(g, tx - 3, y - 3, 22, 22, 11, t.text());
				rrect(g, tx - 2, y - 2, 20, 20, 10, t.bg());
			}
			rrect(g, tx, y, 16, 16, 8, th.accent());
			hits.add(new Hit(tx - 2, y - 2, 20, 20, () -> {
				ModConfig.theme = fi;
				ModConfig.save();
			}));
			tx -= 4;
		}
		textRight(g, Themes.ALL[cur].name(), tx + 2, y + 3, t.muted());
	}

	private interface IntConsumer {
		void accept(int d);
	}

	private void stepper(GuiGraphics g, Themes.Theme t, String label, int lx, int rx, int y, int value, int min, int max,
			int mx, int my, IntConsumer onChange) {
		text(g, label, lx, y + 7, t.text());
		int w = 26;
		int plusX = rx - w;
		int numX = plusX - 44;
		int minusX = numX - w - 0;
		button(g, t, minusX, y, w, BTN_H, "−", false, value > min, mx, my, () -> onChange.accept(-1));
		textCentered(g, Integer.toString(value), numX + 22, y + 7, t.text());
		button(g, t, plusX, y, w, BTN_H, "+", false, value < max, mx, my, () -> onChange.accept(1));
	}

	private void renderFooter(GuiGraphics g, Themes.Theme t, int line, int mx, int my) {
		g.fill(px + 18, footY - 8, px + pw - 18, footY - 7, line);

		// слева: настройки / назад
		button(g, t, px + 20, footY, 104, BTN_H, settings ? "‹  Назад" : "Настройки", false, true, mx, my, () -> {
			settings = !settings;
			listening = false;
		});

		// по центру: страницы (только в списке)
		if (!settings) {
			boolean canPrev = page > 0;
			boolean canNext = page < pageCount - 1;
			button(g, t, prevX, footY, BTN_H, BTN_H, "<", false, canPrev, mx, my, () -> page--);
			button(g, t, nextX, footY, BTN_H, BTN_H, ">", false, canNext, mx, my, () -> page++);
			textCentered(g, (page + 1) + " / " + pageCount, px + pw / 2, footY + 7, t.muted());
		}

		// справа: темы
		String hoverName = null;
		int cur = Math.floorMod(ModConfig.theme, Themes.ALL.length);
		for (int i = 0; i < Themes.ALL.length; i++) {
			Themes.Theme th = Themes.ALL[i];
			int dx = dotsX + i * (DOT + DOT_GAP);
			int dy = footY + (BTN_H - DOT) / 2;
			final int fi = i;
			if (i == cur) {
				rrect(g, dx - 3, dy - 3, DOT + 6, DOT + 6, 10, t.text());
				rrect(g, dx - 2, dy - 2, DOT + 4, DOT + 4, 9, t.bg());
			}
			rrect(g, dx, dy, DOT, DOT, 7, th.accent());
			hits.add(new Hit(dx - 2, dy - 2, DOT + 4, DOT + 4, () -> {
				ModConfig.theme = fi;
				ModConfig.save();
			}));
			if (inside(mx, my, dx, dy, DOT, DOT)) {
				hoverName = th.name();
			}
		}
		if (hoverName != null) {
			textRight(g, "Тема: " + hoverName, px + pw - 22, footY - 22, t.muted());
		}
	}

	// ---------- ввод ----------
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int btn = event.button();
		if (listening) {
			if (btn >= 2) {
				bindKey(InputConstants.Type.MOUSE.getOrCreate(btn));
			}
			listening = false;
			return true;
		}
		if (btn == 0) {
			double mx = event.x();
			double my = event.y();
			for (int i = hits.size() - 1; i >= 0; i--) {
				Hit h = hits.get(i);
				if (inside(mx, my, h.x(), h.y(), h.w(), h.h())) {
					h.action().run();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening) {
			if (event.key() != GLFW.GLFW_KEY_ESCAPE) {
				bindKey(InputConstants.Type.KEYSYM.getOrCreate(event.key()));
			}
			listening = false;
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_ESCAPE && settings) {
			settings = false;
			return true;
		}
		if (!settings) {
			if (event.key() == GLFW.GLFW_KEY_RIGHT && page < pageCount - 1) {
				page++;
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_LEFT && page > 0) {
				page--;
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!settings) {
			if (scrollY < 0 && page < pageCount - 1) {
				page++;
				return true;
			}
			if (scrollY > 0 && page > 0) {
				page--;
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
}
