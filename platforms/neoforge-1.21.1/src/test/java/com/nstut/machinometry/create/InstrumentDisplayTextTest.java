package com.nstut.machinometry.create;

import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class InstrumentDisplayTextTest {
    @Test
    void unavailableIsDistinctFromZeroAndNoFloatingPointRoundTrip() {
        assertEquals("--", InstrumentDisplayText.format(null));
        assertEquals("--", InstrumentDisplayText.format(Map.of("available", false, "valueExact", "0")));
        assertEquals("0", InstrumentDisplayText.format(Map.of("available", true, "valueExact", "0", "unit", "")));
        assertEquals("9007199254740993 J", InstrumentDisplayText.format(Map.of(
                "available", true, "valueExact", "9007199254740993", "value", 9007199254740992d, "unit", "J")));
    }

    @Test
    void selectedIntervalTakesPrecedenceWithoutChangingTheRawSample() {
        assertEquals("123.75 mB/s", InstrumentDisplayText.format(Map.of(
                "available", true, "kind", "flow", "valueExact", "0", "unit", "mB",
                "displayValueExact", "123.75", "displayUnit", "mB/s")));
        assertEquals("--", InstrumentDisplayText.format(Map.of(
                "available", false, "displayValueExact", "123.75", "displayUnit", "mB/s")));
        assertEquals("1 FE/t", InstrumentDisplayText.format(Map.of(
                "available", true, "kind", "flow", "valueExact", "1", "unit", "FE/t")));
    }

    @Test
    void narrowRowsRetainSignAndUnitOrMarkOverflow() {
        Map<String, Object> rate = Map.of("available", true, "valueExact", "-12345678", "unit", "FE/t");
        assertEquals("-12345678 FE/t", InstrumentDisplayText.fit(rate, 14));
        assertEquals("~-1.23E7 FE/t", InstrumentDisplayText.fit(rate, 13));
        assertEquals("~-1E7 FE/t", InstrumentDisplayText.fit(rate, 10));
        assertEquals("#", InstrumentDisplayText.fit(rate, 9));
        assertEquals("--", InstrumentDisplayText.fit(Map.of("available", false), 2));
        assertEquals("1E6 mB", InstrumentDisplayText.fit(Map.of(
                "available", true, "valueExact", "1000000", "unit", "mB"), 6));
        var fluid = Map.<String, Object>of("available", true, "valueExact", "250000", "unit", "droplets/s");
        assertEquals("250000 droplets/s", InstrumentDisplayText.fit(fluid, 17));
        assertEquals("250000 dr/s", InstrumentDisplayText.fit(fluid, 13));
        assertEquals("~10 RPM", InstrumentDisplayText.fit(Map.of(
                "available", true, "valueExact", "9.9999", "unit", "RPM"), 7));
    }

    @Test
    void tickUnitsApplyOnlyToFoundationFlowSamples() {
        assertEquals("8 droplets/t", InstrumentDisplayText.format(Map.of(
                "available", true, "valueExact", "8", "unit", "droplets", "kind", "flow", "totalExact", "300")));
        assertEquals("2.5 mB/t", InstrumentDisplayText.format(Map.of(
                "available", true, "valueExact", "2.5", "unit", "mB/t", "kind", "gauge")));
    }
}
