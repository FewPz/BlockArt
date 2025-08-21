package com.blockart.plugin.core;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import org.bukkit.plugin.java.JavaPlugin;

/** Handles /images folder IO for reading/saving user images. */
public final class ImageFileService {

    private static final Set<String> SUPPORTED = Set.of("png","jpg","jpeg","webp");
    private final JavaPlugin plugin;
    private final Path imagesDir;

    public ImageFileService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.imagesDir = plugin.getDataFolder().toPath().resolve("images");
        ensureDirectory();
    }

    private void ensureDirectory() {
        try {
            Files.createDirectories(imagesDir);
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create images dir: " + e.getMessage());
        }
    }

    public BufferedImage read(String fileName) {
        try {
            Path p = imagesDir.resolve(fileName).normalize();
            if (!p.startsWith(imagesDir)) throw new SecurityException("Path traversal rejected.");
            return ImageIO.read(p.toFile());
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to read image " + fileName + ": " + e.getMessage());
            return null;
        }
    }

    public File resolveOutput(String outputWithExt) throws Exception {
        Path p = imagesDir.resolve(outputWithExt).normalize();
        if (!p.startsWith(imagesDir)) throw new SecurityException("Path traversal rejected.");
        return p.toFile();
    }

    public List<String> listImages() {
        try {
            if (!Files.isDirectory(imagesDir)) return List.of();
            try (var s = Files.list(imagesDir)) {
                return s.filter(Files::isRegularFile)
                        .map(imagesDir::relativize)
                        .map(Path::toString)
                        .filter(this::isSupported)
                        .sorted()
                        .collect(Collectors.toList());
            }
        } catch (Exception e) {
            plugin.getLogger().warning("List images failed: " + e.getMessage());
            return List.of();
        }
    }

    private boolean isSupported(String name) {
        int i = name.lastIndexOf('.');
        if (i < 0) return false;
        String ext = name.substring(i + 1).toLowerCase(Locale.ROOT);
        return SUPPORTED.contains(ext);
    }
}
