package com.blockart.plugin.core;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

import org.bukkit.Material;

/** Maps sRGB pixels to closest terracotta block using OKLab distance. */
public final class PaletteMapper {

	private final Map<Material, Color> palette = new EnumMap<>(Material.class);
	private static final Material FALLBACK = Material.WHITE_TERRACOTTA;

	public PaletteMapper() {
		palette.put(Material.WHITE_TERRACOTTA, new Color(255, 255, 255));
		palette.put(Material.ORANGE_TERRACOTTA, new Color(255, 100, 0));
		palette.put(Material.MAGENTA_TERRACOTTA, new Color(240, 90, 206));
		palette.put(Material.LIGHT_BLUE_TERRACOTTA, new Color(0, 194, 230));
		palette.put(Material.YELLOW_TERRACOTTA, new Color(255, 218, 36));
		palette.put(Material.LIME_TERRACOTTA, new Color(72, 196, 0));
		palette.put(Material.PINK_TERRACOTTA, new Color(255, 155, 184));
		palette.put(Material.GRAY_TERRACOTTA, new Color(57, 65, 68));
		palette.put(Material.LIGHT_GRAY_TERRACOTTA, new Color(146, 147, 140));
		palette.put(Material.CYAN_TERRACOTTA, new Color(0, 145, 150));
		palette.put(Material.PURPLE_TERRACOTTA, new Color(134, 33, 171));
		palette.put(Material.BLUE_TERRACOTTA, new Color(48, 53, 161));
		palette.put(Material.BROWN_TERRACOTTA, new Color(117, 63, 28));
		palette.put(Material.GREEN_TERRACOTTA, new Color(67, 100, 15));
		palette.put(Material.RED_TERRACOTTA, new Color(178, 30, 27));
		palette.put(Material.BLACK_TERRACOTTA, new Color(0, 0, 0));
	}

	/** Fast nearest without dithering. Null if pixel fully transparent. */
	public Material[][] map(BufferedImage img) {
		int w = img.getWidth(), h = img.getHeight();
		Material[][] out = new Material[h][w];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				Color c = new Color(img.getRGB(x, y), true);
				out[y][x] = c.getAlpha() == 0 ? null : nearest(c);
			}
		}
		return out;
	}

	/** Floyd–Steinberg dithering for better gradients. */
	public Material[][] mapDithered(BufferedImage img) {
		int w = img.getWidth(), h = img.getHeight();
		double[][][] buf = new double[h][w][3];
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) {
				Color c = new Color(img.getRGB(x, x), true);
				c = new Color(img.getRGB(x, y), true); // fix typo
				buf[y][x][0] = c.getRed();
				buf[y][x][1] = c.getGreen();
				buf[y][x][2] = c.getBlue();
			}

		Material[][] out = new Material[h][w];

		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int r = clamp((int) Math.round(buf[y][x][0]));
				int g = clamp((int) Math.round(buf[y][x][1]));
				int b = clamp((int) Math.round(buf[y][x][2]));
				Color cur = new Color(r, g, b);
				Material m = nearest(cur);
				out[y][x] = (new Color(img.getRGB(x, y), true).getAlpha() == 0) ? null : m;

				Color q = palette.getOrDefault(m, palette.get(FALLBACK));
				int er = r - q.getRed(), eg = g - q.getGreen(), eb = b - q.getBlue();
				diffuse(buf, x + 1, y, er, eg, eb, 7.0 / 16, w, h);
				diffuse(buf, x - 1, y + 1, er, eg, eb, 3.0 / 16, w, h);
				diffuse(buf, x, y + 1, er, eg, eb, 5.0 / 16, w, h);
				diffuse(buf, x + 1, y + 1, er, eg, eb, 1.0 / 16, w, h);
			}
		}
		return out;
	}

	private Material nearest(Color c) {
		if (c == null || c.getAlpha() == 0)
			return null;
		Material best = FALLBACK;
		double bestD = Double.POSITIVE_INFINITY;
		for (var e : palette.entrySet()) {
			double d = okDist(c, e.getValue());
			if (d < bestD) {
				bestD = d;
				best = e.getKey();
			}
		}
		return best;
	}

	private static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	private static void diffuse(double[][][] a, int x, int y, int er, int eg, int eb, double f, int w, int h) {
		if (x < 0 || x >= w || y < 0 || y >= h)
			return;
		a[y][x][0] += er * f;
		a[y][x][1] += eg * f;
		a[y][x][2] += eb * f;
	}

	// ---- OKLab helpers ----
	private static double srgbToLinear(int ch) {
		double c = ch / 255.0;
		return (c <= 0.04045) ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
	}

	private static double[] rgbToOKLab(Color s) {
		double r = srgbToLinear(s.getRed());
		double g = srgbToLinear(s.getGreen());
		double b = srgbToLinear(s.getBlue());
		double l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b;
		double m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b;
		double s_ = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b;
		double l_ = Math.cbrt(l), m_ = Math.cbrt(m), s__ = Math.cbrt(s_);
		double L = 0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s__;
		double A = 1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s__;
		double B = 0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s__;
		return new double[] { L, A, B };
	}

	private static double okDist(Color a, Color b) {
		double[] A = rgbToOKLab(a), B = rgbToOKLab(b);
		double dL = A[0] - B[0], dA = A[1] - B[1], dB = A[2] - B[2];
		return Math.sqrt(dL * dL + dA * dA + dB * dB);
	}
}
