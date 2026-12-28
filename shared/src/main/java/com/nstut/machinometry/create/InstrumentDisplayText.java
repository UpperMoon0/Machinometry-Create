package com.nstut.machinometry.create;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;

final class InstrumentDisplayText {
    private InstrumentDisplayText() {}

    static boolean labelFits(String label, int columns) {
        return !label.isEmpty() && label.length() + 3 <= columns;
    }

    static String fit(Map<String, Object> sample, int columns) {
        String line = format(sample);
        if (line.length() <= columns || "--".equals(line)) return line;
        int split = line.indexOf(' ');
        String suffix = split < 0 ? "" : line.substring(split);
        // Fabric uses droplets. Keep their native count on a short flap row,
        // with the same abbreviation as the Ponder lesson.
        if (suffix.equals(" droplets") || suffix.equals(" droplets/s") || suffix.equals(" droplets/t")) {
            suffix = " dr" + suffix.substring(" droplets".length());
            if (split + suffix.length() <= columns) return line.substring(0, split) + suffix;
        }
        int budget = columns - suffix.length();
        if (budget < 1) return "#";
        BigDecimal value;
        try {
            value = new BigDecimal(split < 0 ? line : line.substring(0, split));
        } catch (NumberFormatException invalid) {
            return "#";
        }
        String exact = compact(value);
        if (exact.length() <= budget) return exact + suffix;
        // Never let a flap row silently crop a significant digit or the unit.
        for (int precision = Math.min(budget - 1, value.precision() - 1); precision > 0; precision--) {
            String rounded = compact(value.round(new MathContext(precision, RoundingMode.HALF_UP)));
            if (rounded.length() + 1 <= budget) return "~" + rounded + suffix;
        }
        return "#";
    }

    private static String compact(BigDecimal value) {
        BigDecimal number = value.stripTrailingZeros();
        int exponent = number.precision() - number.scale() - 1;
        String scientific = number.scaleByPowerOfTen(-exponent).toPlainString() + "E" + exponent;
        if (Math.abs(exponent) > scientific.length()) return scientific;
        String plain = number.toPlainString();
        return plain.length() <= scientific.length() ? plain : scientific;
    }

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
