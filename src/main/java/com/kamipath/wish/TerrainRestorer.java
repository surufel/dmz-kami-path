package com.kamipath.wish;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;

import com.kamipath.KamiPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Puts destroyed ground back. For each chunk around the wish it asks the world generator what the land
 * looked like when it was made (terrain shape and surface only: no caves, trees or structures) and fills
 * the gap between the present ground and that surface. Nothing is ever removed, and blocks at or above
 * the original surface are never touched.
 *
 * <p>The work is spread over ticks, a few chunks at a time, so a large radius does not freeze the server.
 */
@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TerrainRestorer {
	private static final int CHUNKS_PER_TICK = 2;
	private static final int SAMPLE_STEP = 4;

	private record Job(ServerLevel level, ChunkPos chunk, BlockPos center, int radius) {
	}

	private static final Deque<Job> QUEUE = new ArrayDeque<>();

	private TerrainRestorer() {
	}

	/** Queues every loaded chunk touching the circle. Returns how many chunks will be looked at. */
	public static int schedule(ServerLevel level, BlockPos center, int radius) {
		if (!(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator)) return 0;
		int queued = 0;
		int minX = (center.getX() - radius) >> 4;
		int maxX = (center.getX() + radius) >> 4;
		int minZ = (center.getZ() - radius) >> 4;
		int maxZ = (center.getZ() + radius) >> 4;
		for (int cx = minX; cx <= maxX; cx++) {
			for (int cz = minZ; cz <= maxZ; cz++) {
				QUEUE.add(new Job(level, new ChunkPos(cx, cz), center, radius));
				queued++;
			}
		}
		return queued;
	}

	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) return;
		for (int i = 0; i < CHUNKS_PER_TICK && !QUEUE.isEmpty(); i++) {
			Job job = QUEUE.poll();
			try {
				restoreChunk(job);
			} catch (Throwable t) {
				// A generator that cannot be asked again (a modded dimension, say) must not break the wish.
				KamiPath.LOGGER.warn("Kami Path: could not restore the ground of chunk {} in {}; skipping the rest",
						job.chunk(), job.level().dimension().location(), t);
				QUEUE.clear();
			}
		}
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		QUEUE.clear();
	}

	/** @return the number of blocks put back */
	static int restoreChunk(Job job) {
		ServerLevel level = job.level();
		ChunkPos pos = job.chunk();
		if (level.getChunkSource().getChunkNow(pos.x, pos.z) == null) return 0;
		if (!(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator)) return 0;
		RandomState randomState = level.getChunkSource().randomState();
		if (!looksDamaged(level, generator, randomState, job)) return 0;

		ProtoChunk original = regenerate(level, generator, randomState, pos);
		int restored = 0;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = 0; dx < 16; dx++) {
			for (int dz = 0; dz < 16; dz++) {
				int x = pos.getMinBlockX() + dx;
				int z = pos.getMinBlockZ() + dz;
				if (!inCircle(x, z, job)) continue;
				int firstFree = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				int originalTop = original.getHeight(Heightmap.Types.WORLD_SURFACE_WG, dx, dz);
				int[] span = TerrainRules.fillSpan(firstFree, originalTop);
				if (span == null) continue;
				for (int y = span[0]; y <= span[1]; y++) {
					cursor.set(x, y, z);
					BlockState wanted = original.getBlockState(cursor);
					if (wanted.isAir()) continue;
					BlockState present = level.getBlockState(cursor);
					if (!present.isAir() && !(present.canBeReplaced() && present.getFluidState().isEmpty())) continue;
					if (level.setBlock(cursor, wanted, Block.UPDATE_CLIENTS)) restored++;
				}
			}
		}
		return restored;
	}

	/** A cheap look at a few columns, so untouched chunks are not regenerated at all. */
	private static boolean looksDamaged(ServerLevel level, ChunkGenerator generator, RandomState randomState, Job job) {
		ChunkPos pos = job.chunk();
		for (int dx = SAMPLE_STEP / 2; dx < 16; dx += SAMPLE_STEP) {
			for (int dz = SAMPLE_STEP / 2; dz < 16; dz += SAMPLE_STEP) {
				int x = pos.getMinBlockX() + dx;
				int z = pos.getMinBlockZ() + dz;
				if (!inCircle(x, z, job)) continue;
				int firstFree = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				// getBaseHeight answers with the first free block above the generated surface.
				int originalTop = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState) - 1;
				if (TerrainRules.looksDamaged(firstFree, originalTop)) return true;
			}
		}
		return false;
	}

	private static boolean inCircle(int x, int z, Job job) {
		long dx = x - job.center().getX();
		long dz = z - job.center().getZ();
		return dx * dx + dz * dz <= (long) job.radius() * job.radius();
	}

	/** The chunk's terrain as the generator shapes it: noise and surface, without carvers or features. */
	private static ProtoChunk regenerate(ServerLevel level, NoiseBasedChunkGenerator generator, RandomState randomState, ChunkPos pos) {
		ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, level,
				level.registryAccess().registryOrThrow(Registries.BIOME), null);
		// The noise step runs on a worker thread, which must not ask the level for structures: read them here.
		List<StructureStart> starts = level.structureManager().startsForStructure(pos,
				structure -> structure.terrainAdaptation() != TerrainAdjustment.NONE);
		StructureManager structures = new FixedStructures(level, starts);
		generator.fillFromNoise(Runnable::run, Blender.empty(), randomState, structures, chunk).join();
		generator.buildSurface(chunk, new WorldGenerationContext(generator, level), randomState, structures,
				level.getBiomeManager(), level.registryAccess().registryOrThrow(Registries.BIOME), Blender.empty());
		return chunk;
	}

	/** Answers the one structure question the noise step asks, from a list read on the server thread. */
	private static final class FixedStructures extends StructureManager {
		private final List<StructureStart> starts;

		FixedStructures(ServerLevel level, List<StructureStart> starts) {
			super(level, level.getServer().getWorldData().worldGenOptions(), null);
			this.starts = starts;
		}

		@Override
		public List<StructureStart> startsForStructure(ChunkPos chunkPos, Predicate<Structure> predicate) {
			return starts;
		}
	}
}
