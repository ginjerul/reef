package dev.reef.lag;

import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.World;

/**
 * Writes reef-metrics.json in the server folder every 5 seconds: TPS, tick times, memory, players,
 * entities and loaded chunks. The Ginjer Panel reads it for any Reef server, sharded or not, so
 * the panel can show how a server is doing and suggest what to change. Costs one tiny write.
 */
public final class MetricsFile {

    public static final String FILE = "reef-metrics.json";

    private static final int EVERY_TICKS = 100;

    /** One sample every 5 seconds; 12 of them make the last minute. */
    private static final ArrayDeque<Double> SAMPLES = new ArrayDeque<>();

    private static int ticks = 0;

    private MetricsFile() {
    }

    /** Called every tick on the main thread. */
    public static void tick() {
        if (++ticks < EVERY_TICKS) {
            return;
        }
        ticks = 0;
        try {
            write(build());
        } catch (final IOException | RuntimeException e) {
            // never let a full disk or a plugin's odd world break the tick
        }
    }

    /** Average of the last minute's samples and the worst one. */
    static double[] minute() {
        double sum = 0;
        double max = 0;
        for (final double sample : SAMPLES) {
            sum += sample;
            max = Math.max(max, sample);
        }
        return new double[] {SAMPLES.isEmpty() ? 0 : sum / SAMPLES.size(), max};
    }

    static Map<String, Object> build() {
        final double mspt = Bukkit.getAverageTickTime();
        SAMPLES.addLast(mspt);
        while (SAMPLES.size() > 12) {
            SAMPLES.removeFirst();
        }
        final double[] minute = minute();
        final double[] tps = Bukkit.getTPS();

        int players = 0;
        int entities = 0;
        int tileEntities = 0;
        int chunks = 0;
        for (final World world : Bukkit.getWorlds()) {
            players += world.getPlayerCount();
            entities += world.getEntityCount();
            tileEntities += world.getTileEntityCount();
            chunks += world.getChunkCount();
        }
        final Runtime runtime = Runtime.getRuntime();

        final Map<String, Object> out = new LinkedHashMap<>();
        out.put("generated", System.currentTimeMillis());
        out.put("tps", Map.of("1m", round(Math.min(20.0, tps[0])), "5m", round(Math.min(20.0, tps[1])), "15m", round(Math.min(20.0, tps[2]))));
        out.put("mspt", round(mspt));
        out.put("mspt_1m_avg", round(minute[0]));
        out.put("mspt_1m_max", round(minute[1]));
        out.put("players", players);
        out.put("entities", entities);
        out.put("tile_entities", tileEntities);
        out.put("loaded_chunks", chunks);
        out.put("memory_used_mb", (runtime.totalMemory() - runtime.freeMemory()) >> 20);
        out.put("memory_max_mb", runtime.maxMemory() >> 20);
        out.put("view_distance", Bukkit.getViewDistance());
        out.put("simulation_distance", Bukkit.getSimulationDistance());
        return out;
    }

    private static double round(final double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    /** Written next to server.properties, atomically, so the panel never reads half a file. */
    private static void write(final Map<String, Object> metrics) throws IOException {
        final File file = new File(FILE).getAbsoluteFile();
        final File temp = new File(FILE + ".tmp").getAbsoluteFile();
        Files.writeString(temp.toPath(), new GsonBuilder().create().toJson(metrics), StandardCharsets.UTF_8);
        Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
