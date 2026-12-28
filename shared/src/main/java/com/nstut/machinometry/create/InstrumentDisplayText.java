package com.nstut.machinometry.create;

import java.util.Map;

final class InstrumentDisplayText {
    private InstrumentDisplayText() {}

    static String format(Map<String, Object> sample) {
        if (sample == null || !Boolean.TRUE.equals(sample.get("available"))) return "--";
        // A configured readout carries its own complete unit and time basis.
        // Older foundations only expose the last completed tick for inline meters.
        if (sample.get("displayValueExact") instanceof String selected
                && sample.get("displayUnit") instanceof String selectedUnit)
            return selectedUnit.isEmpty() ? selected : selected + " " + selectedUnit;
        if (!(sample.get("valueExact") instanceof String value)) return "--";
        String unit = (String) sample.getOrDefault("unit", "");
        // Flow value is the last completed tick. Cumulative totals and rolling
        // rates in this table have different time bases.
        if ("flow".equals(sample.get("kind")) && !unit.contains("/")) unit += "/t";
        return unit.isEmpty() ? value : value + " " + unit;
    }
}
