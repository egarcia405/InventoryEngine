package com.assetmark.inventory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryReservationEngineTest {

    private final InventoryReservationEngine engine = new InventoryReservationEngine();

    @Test
    void matchesTheExerciseExample() {
        List<RawCommand> commands = List.of(
                new RawCommand("c1", "add_stock", "P1", 10, null),
                new RawCommand("c2", "reserve", "P1", 4, "O100"),
                new RawCommand("c3", "reserve", "P1", 8, "O200"),
                new RawCommand("c4", "add_stock", "P1", 5, null),
                new RawCommand("c5", "reserve", "P1", 8, "O200"),
                new RawCommand("c6", "ship", "P1", 3, "O100"),
                new RawCommand("c7", "release", "P1", 2, "O200"),
                new RawCommand("c8", "ship", "P1", 2, "O100"),
                new RawCommand("c9", "add_stock", "P2", 7, null),
                new RawCommand("c10", "reserve", "P2", 5, "O300"),
                new RawCommand("c10", "reserve", "P2", 5, "O300")
        );

        ReservationResult result = engine.process(commands);

        assertEquals(
                List.of(
                        new SkuSummary("P1", 12, 7, 5, 3),
                        new SkuSummary("P2", 7, 5, 2, 0)),
                result.summaries());
        assertEquals(List.of("c3", "c8", "c10"), result.failedCommands());
    }

    @Test
    void skusWithNoSuccessfulCommandsAreExcludedFromSummaries() {
        List<RawCommand> commands = List.of(
                new RawCommand("c1", "reserve", "P1", 4, "O1")); // fails: P1 was never stocked

        ReservationResult result = engine.process(commands);

        assertEquals(List.of(), result.summaries());
        assertEquals(List.of("c1"), result.failedCommands());
    }

    @Test
    void duplicateCommandIdIsAlwaysAFailureEvenWhenTheFirstOccurrenceAlsoFailed() {
        List<RawCommand> commands = List.of(
                new RawCommand("c1", "reserve", "P1", 4, "O1"),   // fails: no stock yet
                new RawCommand("c1", "add_stock", "P1", 10, null) // duplicate id: never processed
        );

        ReservationResult result = engine.process(commands);

        assertEquals(List.of(), result.summaries());
        assertEquals(List.of("c1", "c1"), result.failedCommands());
    }

    @Test
    void commandsWithBlankOrMissingCommandIdAreIgnored() {
        List<RawCommand> commands = List.of(
                new RawCommand("  ", "add_stock", "P1", 10, null),
                new RawCommand(null, "add_stock", "P1", 10, null));

        ReservationResult result = engine.process(commands);

        assertEquals(List.of(), result.summaries());
        assertEquals(List.of(), result.failedCommands());
    }

    @Test
    void commandsWithBlankOrMissingCommandIdAreLogged() {
        List<RawCommand> commands = List.of(
                new RawCommand("  ", "add_stock", "P1", 10, null),
                new RawCommand(null, "add_stock", "P1", 10, null));

        Logger logger = Logger.getLogger(InventoryReservationEngine.class.getName());
        List<LogRecord> records = new ArrayList<>();
        Handler capturingHandler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        logger.addHandler(capturingHandler);

        try {
            engine.process(commands);
        } finally {
            logger.removeHandler(capturingHandler);
        }

        assertEquals(2, records.size());
        assertTrue(records.stream().allMatch(record -> record.getLevel() == Level.WARNING));
    }

    @Test
    void multipleOrdersReservingTheSameSkuAreTrackedIndependently() {
        List<RawCommand> commands = List.of(
                new RawCommand("c1", "add_stock", "P1", 10, null),
                new RawCommand("c2", "reserve", "P1", 4, "O1"),
                new RawCommand("c3", "reserve", "P1", 4, "O2"),
                new RawCommand("c4", "ship", "P1", 4, "O1")); // only affects O1's reservation

        ReservationResult result = engine.process(commands);

        assertEquals(List.of(new SkuSummary("P1", 6, 4, 2, 4)), result.summaries());
        assertEquals(List.of(), result.failedCommands());
    }

    @Test
    void summariesAreSortedBySkuRegardlessOfInputOrder() {
        List<RawCommand> commands = List.of(
                new RawCommand("c1", "add_stock", "P3", 1, null),
                new RawCommand("c2", "add_stock", "P1", 1, null),
                new RawCommand("c3", "add_stock", "P2", 1, null));

        ReservationResult result = engine.process(commands);

        assertEquals(List.of("P1", "P2", "P3"), result.summaries().stream().map(SkuSummary::sku).toList());
    }

    /**
     * A range of distinct, realistic command sequences and their fully-expected output, to show
     * the engine generalizes rather than having only been shaped around one worked example.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("variedScenarios")
    void handlesAVarietyOfInputAndOutputCombinations(Scenario scenario) {
        ReservationResult result = engine.process(scenario.commands());

        assertEquals(scenario.expectedSummaries(), result.summaries(), scenario.description());
        assertEquals(scenario.expectedFailedCommands(), result.failedCommands(), scenario.description());
    }

    private static Stream<Scenario> variedScenarios() {
        return Stream.of(
                new Scenario(
                        "single SKU: reserving then shipping exactly what was reserved leaves nothing outstanding",
                        List.of(
                                new RawCommand("c1", "add_stock", "P1", 20, null),
                                new RawCommand("c2", "reserve", "P1", 20, "O1"),
                                new RawCommand("c3", "ship", "P1", 20, "O1")),
                        List.of(new SkuSummary("P1", 0, 0, 0, 20)),
                        List.of()),

                new Scenario(
                        "two SKUs are tracked completely independently",
                        List.of(
                                new RawCommand("c1", "add_stock", "P1", 5, null),
                                new RawCommand("c2", "add_stock", "P2", 3, null),
                                new RawCommand("c3", "reserve", "P1", 2, "O1"),
                                new RawCommand("c4", "reserve", "P2", 1, "O2")),
                        List.of(
                                new SkuSummary("P1", 5, 2, 3, 0),
                                new SkuSummary("P2", 3, 1, 2, 0)),
                        List.of()),

                new Scenario(
                        "a reserve that fails for lack of stock can succeed on retry after more stock arrives",
                        List.of(
                                new RawCommand("c1", "add_stock", "P1", 5, null),
                                new RawCommand("c2", "reserve", "P1", 10, "O1"),
                                new RawCommand("c3", "add_stock", "P1", 10, null),
                                new RawCommand("c4", "reserve", "P1", 10, "O1")),
                        List.of(new SkuSummary("P1", 15, 10, 5, 0)),
                        List.of("c2")),

                new Scenario(
                        "releasing part of one order's reservation frees exactly that much for another order",
                        List.of(
                                new RawCommand("c1", "add_stock", "P1", 10, null),
                                new RawCommand("c2", "reserve", "P1", 10, "O1"),
                                new RawCommand("c3", "reserve", "P1", 1, "O2"),
                                new RawCommand("c4", "release", "P1", 4, "O1"),
                                new RawCommand("c5", "reserve", "P1", 4, "O2")),
                        List.of(new SkuSummary("P1", 10, 10, 0, 0)),
                        List.of("c3")),

                new Scenario(
                        "ship/release fail against one order's own balance even though another order covers the SKU total",
                        List.of(
                                new RawCommand("c1", "add_stock", "P1", 20, null),
                                new RawCommand("c2", "reserve", "P1", 5, "O1"),
                                new RawCommand("c3", "reserve", "P1", 5, "O2"),
                                new RawCommand("c4", "ship", "P1", 8, "O1"),
                                new RawCommand("c5", "release", "P1", 8, "O2"),
                                new RawCommand("c6", "ship", "P1", 5, "O1")),
                        List.of(new SkuSummary("P1", 15, 5, 10, 5)),
                        List.of("c4", "c5")),

                new Scenario(
                        "reserve/release/ship against a SKU that was never stocked all fail without creating it",
                        List.of(
                                new RawCommand("c1", "reserve", "P9", 1, "O1"),
                                new RawCommand("c2", "release", "P9", 1, "O1"),
                                new RawCommand("c3", "ship", "P9", 1, "O1")),
                        List.of(),
                        List.of("c1", "c2", "c3")),

                new Scenario(
                        "type matching stays case-insensitive across a full command sequence",
                        List.of(
                                new RawCommand("c1", "ADD_STOCK", "P1", 10, null),
                                new RawCommand("c2", "Reserve", "P1", 4, "O1"),
                                new RawCommand("c3", "SHIP", "P1", 4, "O1")),
                        List.of(new SkuSummary("P1", 6, 0, 6, 4)),
                        List.of()),

                new Scenario(
                        "every command fails validation: nothing is applied, everything is reported",
                        List.of(
                                new RawCommand("c1", "add_stock", "P1", -5, null),
                                new RawCommand("c2", "reserve", "P1", 0, "O1"),
                                new RawCommand("c3", "add_stock", "", 5, null)),
                        List.of(),
                        List.of("c1", "c2", "c3")),

                new Scenario(
                        "a duplicate commandId is rejected without disturbing unrelated commands around it",
                        List.of(
                                new RawCommand("c1", "add_stock", "P1", 10, null),
                                new RawCommand("c2", "add_stock", "P2", 5, null),
                                new RawCommand("c1", "reserve", "P1", 3, "O1"),
                                new RawCommand("c3", "reserve", "P2", 2, "O2")),
                        List.of(
                                new SkuSummary("P1", 10, 0, 10, 0),
                                new SkuSummary("P2", 5, 2, 3, 0)),
                        List.of("c1")));
    }

    private record Scenario(String description, List<RawCommand> commands,
                             List<SkuSummary> expectedSummaries, List<String> expectedFailedCommands) {
        @Override
        public String toString() {
            return description;
        }
    }
}
