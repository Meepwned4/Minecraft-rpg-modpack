package io.github.meepwned4.rpgcore.core;

import java.math.BigDecimal;
import java.util.*;

/** The same deliberately limited survey readout for players and NPCs.
 * Internal search metadata is never copied into player-facing text. */
public final class ProspectingReadout {
    private ProspectingReadout() {}

    /** A single estimate from the already skill-bounded interval, not the exact raw concentration. */
    private static String percent(int lower, int upper, int scale) {
        return BigDecimal.valueOf(lower + (upper - lower) / 2, scale)
                .stripTrailingZeros().toPlainString() + "%";
    }

    public static List<String> field(ProspectingSearch.Report report, String focus) {
        var lines = new ArrayList<String>();
        // Alphabetical order avoids giving a separate hint about relative distance.
        report.signals().stream().sorted(Comparator.comparing(ProspectingSearch.Signal::material)).forEach(signal -> {
            var trace = signal.tracePpm();
            String line = materialName(signal.material()) + ": " + percent(trace.lower(), trace.upper(), 4);
            if (signal.hasDirection()) {
                // An ore at the same height only needs a compass direction.
                String bearing = signal.vertical().equals("level") ? signal.horizontal() : signal.direction();
                if (!bearing.isEmpty()) line += " — " + bearing;
            }
            lines.add(line);
        });
        if (lines.isEmpty()) lines.add(focus == null ? "No mineral traces detected."
                : "No " + materialName(focus) + " traces detected.");
        if (!report.complete()) lines.add("Incomplete sample.");
        return List.copyOf(lines);
    }

    /** Explicit exposed-ore inspection shows composition, not environmental diagnostics. */
    public static List<String> composition(Prospecting.Report report) {
        var lines = new ArrayList<String>();
        var primary = report.purity();
        lines.add(materialName(report.material()) + ": " + percent(primary.lower(), primary.upper(), 2));
        report.secondaries().forEach((id, estimate) -> estimate.ifPresent(trace ->
                lines.add(materialName(id) + ": " + percent(trace.lower(), trace.upper(), 2))));
        return List.copyOf(lines);
    }

    private static String materialName(String id) {
        String path = id.substring(id.indexOf(':') + 1).replace('_', ' ');
        return path.isEmpty() ? id : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }
}
