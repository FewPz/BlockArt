package com.blockart.plugin.tasks;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.Arrays;
import java.util.Locale;

import javax.imageio.ImageIO;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import com.blockart.plugin.core.ImageFileService;

/** Downloads an image to plugins/<plugin>/images/<name>.<ext>. */
public final class DownloadImageTask implements Runnable {

	private static final int MAX_KB = 50_000; // 50 MB hard cap
	private static final int TIMEOUT_MS = 15_000;

	private final JavaPlugin plugin;
	private final CommandSender sender;
	private final String urlStr;
	private final String outputBaseName;

	public DownloadImageTask(JavaPlugin plugin, CommandSender sender, String urlStr, String outputBaseName) {
		this.plugin = plugin;
		this.sender = sender;
		this.urlStr = urlStr;
		this.outputBaseName = outputBaseName;
	}

	@Override
	public void run() {
		try {
			URL url = URI.create(urlStr).toURL();
			HttpURLConnection conn = (HttpURLConnection) url.openConnection();
			conn.setInstanceFollowRedirects(true);
			conn.setConnectTimeout(TIMEOUT_MS);
			conn.setReadTimeout(TIMEOUT_MS);
			conn.setRequestMethod("HEAD");
			conn.addRequestProperty("User-Agent", "BlockArt/1.0 (+spigot)");

			int code = conn.getResponseCode();
			if (code >= 400) {
				sender.sendMessage("Failed: HTTP " + code);
				return;
			}

			int len = conn.getContentLength(); // may be -1
			String type = conn.getContentType(); // e.g., image/png
			conn.disconnect();

			if (type == null || !type.toLowerCase(Locale.ROOT).startsWith("image")) {
				sender.sendMessage("URL is not an image.");
				return;
			}
			if (len > 0 && (len / 1024) > MAX_KB) {
				sender.sendMessage("Image too large (> " + MAX_KB + " KB).");
				return;
			}

			String ext = type.substring(type.indexOf('/') + 1).toLowerCase(Locale.ROOT);
			if (ext.contains("jpeg"))
				ext = "jpg";

			String outputName = outputBaseName + "." + ext;
			File out = new ImageFileService(plugin).resolveOutput(outputName);
			if (out.exists()) {
				sender.sendMessage("File already exists: " + outputName);
				return;
			}

			sender.sendMessage("Downloading...");
			BufferedImage img = ImageIO.read(url);
			if (img == null) {
				sender.sendMessage("Could not decode image.");
				return;
			}

			// Try write; if encoder fails, convert to RGB/ARGB and retry.
			boolean ok = ImageIO.write(img, ext, out);
			if (!ok) {
				BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
				Graphics2D g = rgb.createGraphics();
				g.drawImage(img, 0, 0, null);
				g.dispose();
				ok = ImageIO.write(rgb, ext, out);
			}

			sender.sendMessage(ok ? ("Saved as " + outputName) : "Failed to save. See console.");

		} catch (Exception e) {
			sender.sendMessage("Error during download. See console.");
			plugin.getLogger().warning(e.getMessage());
			plugin.getLogger().warning(Arrays.toString(e.getStackTrace()));
		}
	}
}
