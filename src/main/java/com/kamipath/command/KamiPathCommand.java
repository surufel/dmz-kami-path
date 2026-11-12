package com.kamipath.command;

import com.kamipath.KamiPath;
import com.kamipath.config.KamiConfig;
import com.kamipath.rank.KamiCapability;
import com.kamipath.rank.KamiTitles;
import com.kamipath.rank.RankRules;
import com.kamipath.seat.KamiRecord;
import com.kamipath.seat.KamiSeatData;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.wish.KamiWishLoader;
import com.kamipath.wish.TerrainRestorer;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KamiPathCommand {
	private KamiPathCommand() {
	}

	@SubscribeEvent
	public static void onRegisterCommands(RegisterCommandsEvent event) {
		register(event.getDispatcher());
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("kamipath")
				.requires(source -> source.hasPermission(2))
				.then(Commands.literal("rank")
						.then(Commands.argument("player", EntityArgument.player())
								.then(Commands.argument("rank", IntegerArgumentType.integer(0, RankRules.MAX))
										.executes(KamiPathCommand::setRank))))
				.then(Commands.literal("set")
						.then(Commands.argument("player", EntityArgument.player())
								.executes(ctx -> crown(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
				.then(Commands.literal("revoke")
						.then(Commands.argument("player", EntityArgument.player())
								.executes(KamiPathCommand::revoke)))
				.then(Commands.literal("wishes")
						.then(Commands.literal("unlock")
								.then(Commands.argument("player", EntityArgument.player())
										.then(Commands.argument("key", StringArgumentType.word())
												.executes(ctx -> setUnlock(ctx, true)))))
						.then(Commands.literal("lock")
								.then(Commands.argument("player", EntityArgument.player())
										.then(Commands.argument("key", StringArgumentType.word())
												.executes(ctx -> setUnlock(ctx, false)))))
						.then(Commands.literal("list")
								.then(Commands.argument("player", EntityArgument.player())
										.executes(KamiPathCommand::listUnlocks))))
				.then(Commands.literal("reload").executes(KamiPathCommand::reload))
				.then(Commands.literal("restoreground")
						.then(Commands.argument("radius", IntegerArgumentType.integer(1, 256))
								.executes(KamiPathCommand::restoreGround)))
				.then(Commands.literal("seat")
						.then(Commands.literal("clear").executes(KamiPathCommand::clearSeat))
						.then(Commands.literal("info").executes(KamiPathCommand::seatInfo))));
	}

	/** Re-reads kamipath-server.json and kamipath-wishes.json and re-applies them straight away. */
	private static int reload(CommandContext<CommandSourceStack> ctx) {
		MinecraftServer server = ctx.getSource().getServer();
		KamiConfig.reload(FMLPaths.CONFIGDIR.get());
		KamiWishLoader.reload(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) KamiTitles.refresh(player);
		KamiSeatService.broadcastWorldState(server);
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.reload"), true);
		return 1;
	}

	/** Runs the ground-restoring part of the Restore the Earth wish around the command's position. */
	private static int restoreGround(CommandContext<CommandSourceStack> ctx) {
		int radius = IntegerArgumentType.getInteger(ctx, "radius");
		int chunks = TerrainRestorer.schedule(ctx.getSource().getLevel(), BlockPos.containing(ctx.getSource().getPosition()), radius);
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.restoreground", chunks), true);
		return chunks;
	}

	private static int setRank(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
		int rank = IntegerArgumentType.getInteger(ctx, "rank");
		if (rank >= RankRules.MAX) return crown(ctx.getSource(), player);
		MinecraftServer server = ctx.getSource().getServer();
		if (KamiSeatService.isKami(server, player.getUUID())) {
			KamiSeatService.strip(server, player.getUUID(), "message.kamipath.stripped.admin");
		}
		KamiCapability.get(player).ifPresent(data -> data.setRank(rank));
		KamiCapability.sync(player);
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.rank.set", player.getDisplayName(), rank), true);
		return 1;
	}

	private static int crown(CommandSourceStack source, ServerPlayer player) {
		KamiSeatService.forceAscend(player);
		source.sendSuccess(() -> Component.translatable("commands.kamipath.set", player.getDisplayName()), true);
		return 1;
	}

	private static int revoke(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
		MinecraftServer server = ctx.getSource().getServer();
		if (!KamiSeatService.isKami(server, player.getUUID())) {
			ctx.getSource().sendFailure(Component.translatable("commands.kamipath.revoke.not_kami", player.getDisplayName()));
			return 0;
		}
		KamiSeatService.strip(server, player.getUUID(), "message.kamipath.stripped.admin");
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.revoke", player.getDisplayName()), true);
		return 1;
	}

	private static int setUnlock(CommandContext<CommandSourceStack> ctx, boolean unlock) throws CommandSyntaxException {
		ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
		String key = StringArgumentType.getString(ctx, "key");
		MinecraftServer server = ctx.getSource().getServer();
		KamiSeatData data = KamiSeatData.get(server);
		boolean changed = unlock ? data.addUnlock(player.getUUID(), key) : data.removeUnlock(player.getUUID(), key);
		if (changed) KamiSeatService.broadcastWorldState(server);
		ctx.getSource().sendSuccess(() -> Component.translatable(
				unlock ? "commands.kamipath.wishes.unlocked" : "commands.kamipath.wishes.locked", key, player.getDisplayName()), true);
		return changed ? 1 : 0;
	}

	private static int listUnlocks(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
		var keys = new java.util.TreeSet<>(KamiSeatData.get(ctx.getSource().getServer()).unlocksOf(player.getUUID()));
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.wishes.list", player.getDisplayName(),
				keys.isEmpty() ? "-" : String.join(", ", keys)), false);
		return keys.size();
	}

	private static int clearSeat(CommandContext<CommandSourceStack> ctx) {
		MinecraftServer server = ctx.getSource().getServer();
		int count = 0;
		for (KamiRecord record : KamiSeatData.get(server).kamis()) {
			KamiSeatService.strip(server, record.uuid(), "message.kamipath.stripped.admin");
			count++;
		}
		int cleared = count;
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.seat.cleared", cleared), true);
		return count;
	}

	private static int seatInfo(CommandContext<CommandSourceStack> ctx) {
		MinecraftServer server = ctx.getSource().getServer();
		var kamis = KamiSeatData.get(server).kamis();
		if (kamis.isEmpty()) {
			ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.seat.empty"), false);
			return 0;
		}
		for (KamiRecord record : kamis) {
			ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.seat.entry", record.name(),
					String.valueOf(record.alive()), String.valueOf(record.good()),
					String.valueOf(record.suspendedAtGameTime() >= 0)), false);
		}
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.kamipath.seat.state",
				String.valueOf(KamiSeatService.upgradeActive(server)), String.valueOf(KamiSeatService.ballsInert(server))), false);
		return kamis.size();
	}
}
