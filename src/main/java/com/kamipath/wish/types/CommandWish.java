package com.kamipath.wish.types;

import com.kamipath.KamiPath;
import com.kamipath.wish.KamiWish;
import com.kamipath.wish.KamiWishFile;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

/**
 * A wish written by the server owner in {@code kamipath-wishes.json}: when granted, the server runs its
 * {@code command}. The command is written as in the game (it starts with "/"); {@code @s} is the wisher
 * and {@code %player%} is replaced by their name.
 */
public final class CommandWish extends KamiWish {
	public static final String TYPE = KamiWishFile.COMMAND_TYPE;
	private final String command;

	public CommandWish(String name, String description, String command) {
		super(name, description, TYPE);
		this.command = command;
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		// Checked again here: the file loader rejects such an entry, but a wish can also arrive by sync.
		if (command == null || !command.startsWith("/")) return;
		String parsed = command.replace("%player%", commandSafeName(player));
		CommandSourceStack source = player.server.createCommandSourceStack()
				.withPermission(4)
				.withEntity(player)
				.withPosition(player.position())
				.withLevel(player.serverLevel())
				.withSuppressedOutput();
		try {
			player.server.getCommands().performPrefixedCommand(source, parsed);
		} catch (RuntimeException e) {
			KamiPath.LOGGER.warn("Kami Path: the command of wish '{}' failed: {}", getName(), e.toString());
		}
	}

	private static String commandSafeName(ServerPlayer player) {
		String name = player.getGameProfile().getName();
		return name != null && name.matches("[A-Za-z0-9_]{1,16}") ? name : player.getStringUUID();
	}
}
