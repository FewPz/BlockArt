package com.blockart.plugin.types;

import org.bukkit.Material;
import org.bukkit.block.Block;

/** A simple tuple to set a block to a material. */
public record BlockPlacement(Material material, Block block) { }
