package com.blockart.plugin.tasks;

import com.blockart.plugin.core.ImageFileService;
import com.blockart.plugin.core.ImageScaler;
import com.blockart.plugin.core.PaletteMapper;
import com.blockart.plugin.types.BlockPlacement;
import com.blockart.plugin.types.RenderRequest;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.plugin.java.JavaPlugin;

import java.awt.image.BufferedImage;
import java.util.LinkedList;
import java.util.Objects;
import java.util.Queue;

/**
 * Prepares a queue of block placements from an image (or air for undo) on an
 * async thread, then schedules small synchronous batches to set blocks safely.
 */
public final class RenderImageTask implements Runnable {

    private static final int BATCH_SIZE = 15;  // blocks per tick
    private static final int BATCH_TICK_STEP = 1;

    private final JavaPlugin plugin;
    private final ImageFileService files;
    private final ImageScaler scaler;
    private final PaletteMapper mapper;
    private final RenderRequest req;
    private final boolean undo;

    public RenderImageTask(JavaPlugin plugin,
                           ImageFileService files,
                           ImageScaler scaler,
                           PaletteMapper mapper,
                           RenderRequest req,
                           boolean undo) {
        this.plugin = plugin;
        this.files = files;
        this.scaler = scaler;
        this.mapper = mapper;
        this.req = req;
        this.undo = undo;
    }

    @Override public void run() {
        try {
            Material[][] paletteMatrix = undo ? makeAirMatrix(req.height(), req.width())
                                              : makePaletteMatrix();

            Queue<BlockPlacement> queue = new LinkedList<>();
            long delay = 1L;

            for (int y = 0; y < req.height(); y++) {
                for (int x = 0; x < req.width(); x++) {
                    Material m = paletteMatrix[y][x];
                    if (m == null) continue; // transparent pixels
                    Block b = computeBlockAt(req.origin().clone(), req.width(), req.height(), x, y);
                    queue.add(new BlockPlacement(m, b));

                    if (queue.size() == BATCH_SIZE) {
                        scheduleBatch(queue, delay);
                        queue = new LinkedList<>();
                        delay += BATCH_TICK_STEP;
                    }
                }
            }

            if (!queue.isEmpty()) scheduleBatch(queue, delay);

        } catch (Exception e) {
            plugin.getLogger().warning("Render failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void scheduleBatch(Queue<BlockPlacement> q, long delayTicks) {
        final Queue<BlockPlacement> toRun = q;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            while (!toRun.isEmpty()) {
                BlockPlacement bp = toRun.remove();
                bp.block().setType(bp.material(), false);
            }
        }, delayTicks);
    }

    private Material[][] makePaletteMatrix() {
        BufferedImage img = Objects.requireNonNull(files.read(req.imageFileName()),
                "Image not found: " + req.imageFileName());
        BufferedImage scaled = scaler.scale(img, req.width(), req.height());
        // choose one: mapper.map(...) or mapper.mapDithered(...)
        return mapper.map(scaled);
    }

    private static Material[][] makeAirMatrix(int h, int w) {
        Material[][] m = new Material[h][w];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                m[y][x] = Material.AIR;
        return m;
    }

    /**
     * Computes the world block for pixel (x,y) given player's look direction.
     * The image is centered horizontally around origin and grows upward.
     */
    private static Block computeBlockAt(Location origin, int width, int height, int x, int y) {
        double yaw = origin.getYaw();
        int half = Math.floorDiv(width, 2);
        int dx = (half - x);      // center horizontally
        int dy = height - y;      // top-down to bottom-up

        origin.add(0, dy, 0);
        // Facing +Z (south)
        if (yaw >= -45 && yaw <= 45) {
            origin.add(dx, 0, 1);
        }
        // Facing -Z (north)
        else if (yaw >= 135 || yaw <= -135) {
            origin.add(-dx, 0, -1);
        }
        // Facing -X (west)
        else if (yaw >= 45 && yaw <= 135) {
            origin.add(-1, 0, dx);
        }
        // Facing +X (east)
        else { // yaw <= -45 && yaw >= -135
            origin.add(1, 0, -dx);
        }
        return origin.getBlock();
    }
}
