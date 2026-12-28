package com.nstut.machinometry.create;

import java.util.Map;

final class InstrumentDisplayText {
    private InstrumentDisplayText() {}

    static String format(Map<String, Object> sample) {
        if (sample == null || !Boolean.TRUE.equals(sample.get("available"))
                || !(sample.get("valueExact") instanceof String value)) return "--";
        String unit = (String) sample.getOrDefault("unit", "");
        // Flow value is the last completed tick. Cumulative totals and rolling
        // rates in this table have different time bases.
        if ("flow".equals(sample.get("kind"))) unit += "/t";
        return unit.isEmpty() ? value : value + " " + unit;
    }
}
