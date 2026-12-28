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
    void tickUnitsApplyOnlyToFoundationFlowSamples() {
        assertEquals("8 droplets/t", InstrumentDisplayText.format(Map.of(
                "available", true, "valueExact", "8", "unit", "droplets", "kind", "flow", "totalExact", "300")));
        assertEquals("2.5 mB/t", InstrumentDisplayText.format(Map.of(
                "available", true, "valueExact", "2.5", "unit", "mB/t", "kind", "gauge")));
    }
}
