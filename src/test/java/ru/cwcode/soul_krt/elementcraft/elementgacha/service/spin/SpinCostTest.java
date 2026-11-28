package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin;

import org.junit.jupiter.api.Test;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpinCostTest {
    private Case configuredCase(boolean requiresKey) {
        return new Case("elements", Set.of(), Map.of(), 100, 900,
            requiresKey, 0, 0, false, List.of());
    }

    @Test
    void keyCaseChargesOneKeyPerResultRegardlessOfSparkPrices() {
        Case keyCase = configuredCase(true);
        assertEquals(new SpinService.SpinCost(0, 1), SpinService.SpinCost.of(keyCase, 1));
        assertEquals(new SpinService.SpinCost(0, 10), SpinService.SpinCost.of(keyCase, 10));
    }

    @Test
    void sparkCaseUsesConfiguredSingleAndBundlePrices() {
        Case sparkCase = configuredCase(false);
        assertEquals(new SpinService.SpinCost(100, 0), SpinService.SpinCost.of(sparkCase, 1));
        assertEquals(new SpinService.SpinCost(900, 0), SpinService.SpinCost.of(sparkCase, 10));
    }
}
