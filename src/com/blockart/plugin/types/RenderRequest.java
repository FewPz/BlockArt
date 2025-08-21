package com.blockart.plugin.types;

import org.bukkit.Location;

/** Immutable request describing a render operation. */
public record RenderRequest(Location origin, String imageFileName, int width, int height) { }
