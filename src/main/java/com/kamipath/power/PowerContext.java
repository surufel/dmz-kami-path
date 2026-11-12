package com.kamipath.power;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;

/** Validated inputs for a power: an in-range, visible target (or none), a short text argument and a number. */
public record PowerContext(@Nullable ServerPlayer target, String arg, int value) {
	public ServerPlayer targetOr(ServerPlayer fallback) {
		return target != null ? target : fallback;
	}
}
