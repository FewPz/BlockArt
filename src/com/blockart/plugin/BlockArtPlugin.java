package com.blockart.plugin;

import org.bukkit.plugin.java.JavaPlugin;

import com.blockart.plugin.commands.BlockPicCommand;

public class BlockArtPlugin extends JavaPlugin {
	
	@Override
	public void onEnable() {
		BlockPicCommand cmd = new BlockPicCommand(this);
		getCommand("blockpic").setExecutor(cmd);
		getCommand("blockpic").setTabCompleter(cmd);
		getLogger().info("BlockArt enabled.");
	}
	
}
