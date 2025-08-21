package com.blockart.plugin.commands;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import com.blockart.plugin.core.ImageFileService;
import com.blockart.plugin.core.ImageScaler;
import com.blockart.plugin.core.PaletteMapper;
import com.blockart.plugin.core.RenderCache;
import com.blockart.plugin.tasks.DownloadImageTask;
import com.blockart.plugin.tasks.RenderImageTask;
import com.blockart.plugin.types.RenderRequest;

public final class BlockPicCommand implements CommandExecutor, TabCompleter {

    private static final String PERM = "blockpic.admin";

    private final JavaPlugin plugin;
    private final RenderCache renderCache;
    private final ImageFileService imageFiles;
    private final ImageScaler scaler;
    private final PaletteMapper paletteMapper;

    public BlockPicCommand(JavaPlugin plugin) {
        this.plugin = plugin;
        this.renderCache = new RenderCache(1000, 5, TimeUnit.MINUTES);
        this.imageFiles = new ImageFileService(plugin);
        this.scaler = new ImageScaler();
        this.paletteMapper = new PaletteMapper();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender,
                             @NotNull Command cmd,
                             @NotNull String label,
                             @NotNull String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Players only.");
            return true;
        }
        if (!p.hasPermission(PERM) && !p.isOp()) {
            sender.sendMessage("You don't have permission.");
            return true;
        }
        if (args.length == 0) {
            sendUsage(p, label);
            return true;
        }

        String sub = args[0].toLowerCase();
        try {
            switch (sub) {
                case "download" -> {
                    if (args.length < 3) {
                        p.sendMessage("Usage: /" + label + " download <image-url> <output-name-without-ext>");
                        return true;
                    }
                    String url = args[1];
                    String outputNameNoExt = args[2];
                    Bukkit.getScheduler().runTaskAsynchronously(plugin,
                            new DownloadImageTask(plugin, p, url, outputNameNoExt));
                }
                case "create" -> {
                    if (args.length < 4) {
                        p.sendMessage("Usage: /" + label + " create <image.png/jpg/webp> <width> <height>");
                        return true;
                    }
                    String fileName = args[1];
                    int width = Integer.parseInt(args[2]);
                    int height = Integer.parseInt(args[3]);

                    RenderRequest req = new RenderRequest(p.getLocation().clone(), fileName, width, height);
                    renderCache.put(p.getUniqueId(), req);

                    // heavy work (IO + mapping) async, actual block placement is scheduled on main
                    Bukkit.getScheduler().runTaskAsynchronously(plugin,
                            new RenderImageTask(
                                    plugin,
                                    imageFiles,
                                    scaler,
                                    paletteMapper,
                                    req,
                                    /*undo=*/false
                            ));
                }
                case "undo" -> { // optional: clears last drawn area
                    UUID id = p.getUniqueId();
                    RenderRequest last = renderCache.get(id);
                    if (last == null) {
                        p.sendMessage("Nothing to undo for you in the cache.");
                        return true;
                    }
                    Bukkit.getScheduler().runTaskAsynchronously(plugin,
                            new RenderImageTask(plugin, imageFiles, scaler, paletteMapper, last, true));
                    renderCache.remove(id);
                }
                case "list" -> {
                    var names = imageFiles.listImages();
                    if (names.isEmpty()) {
                        p.sendMessage("No images in /images.");
                    } else {
                        p.sendMessage("Images: " + String.join(", ", names));
                    }
                }
                default -> sendUsage(p, label);
            }
        } catch (NumberFormatException ex) {
            p.sendMessage("Width/height must be integers.");
        } catch (Exception ex) {
            p.sendMessage("Something went wrong. See console.");
            plugin.getLogger().warning("Command error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return true;
    }

    private void sendUsage(Player p, String label) {
        p.sendMessage("§a/" + label + " download <url> <name>§7 – download to plugins/YourPlugin/images");
        p.sendMessage("§a/" + label + " create <file> <w> <h>§7 – render image at your look direction");
        p.sendMessage("§a/" + label + " list§7 – list available files");
        p.sendMessage("§a/" + label + " undo§7 – remove last area you created");
    }

    @Override
    public java.util.List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return java.util.List.of("download","create","list","undo");
        if (args.length == 2 && "create".equalsIgnoreCase(args[0])) return imageFiles.listImages();
        return java.util.List.of();
    }
}
