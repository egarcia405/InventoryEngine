package com.assetmark.inventory;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Feeds the exercise document's "Example Input" JSON, verbatim, through the reader, engine, and
 * writer, and asserts the result matches the document's "Example Output" JSON, verbatim. This is
 * the strongest available proof of correctness: literal doc input in, literal doc output out.
 */
class ExerciseExampleAcceptanceTest {

    private static final String EXAMPLE_INPUT_JSON = """
            [
              { "commandId": "c1",  "type": "add_stock", "sku": "P1", "quantity": 10 },
              { "commandId": "c2",  "type": "reserve",   "orderId": "O100", "sku": "P1", "quantity": 4 },
              { "commandId": "c3",  "type": "reserve",   "orderId": "O200", "sku": "P1", "quantity": 8 },
              { "commandId": "c4",  "type": "add_stock", "sku": "P1", "quantity": 5 },
              { "commandId": "c5",  "type": "reserve",   "orderId": "O200", "sku": "P1", "quantity": 8 },
              { "commandId": "c6",  "type": "ship",      "orderId": "O100", "sku": "P1", "quantity": 3 },
              { "commandId": "c7",  "type": "release",   "orderId": "O200", "sku": "P1", "quantity": 2 },
              { "commandId": "c8",  "type": "ship",      "orderId": "O100", "sku": "P1", "quantity": 2 },
              { "commandId": "c9",  "type": "add_stock", "sku": "P2", "quantity": 7 },
              { "commandId": "c10", "type": "reserve",   "orderId": "O300", "sku": "P2", "quantity": 5 },
              { "commandId": "c10", "type": "reserve",   "orderId": "O300", "sku": "P2", "quantity": 5 }
            ]
            """;

    private static final String EXPECTED_OUTPUT_JSON = """
            {
              "summaries": [
                {
                  "sku": "P1",
                  "onHand": 12,
                  "reserved": 7,
                  "available": 5,
                  "shipped": 3
                },
                {
                  "sku": "P2",
                  "onHand": 7,
                  "reserved": 5,
                  "available": 2,
                  "shipped": 0
                }
              ],
              "failedCommands": ["c3", "c8", "c10"]
            }""";

    @Test
    void literalExampleInputProducesLiteralExampleOutput() {
        List<RawCommand> commands = RawCommandJsonReader.read(EXAMPLE_INPUT_JSON);

        ReservationResult result = new InventoryReservationEngine().process(commands);

        assertEquals(EXPECTED_OUTPUT_JSON, ReservationResultJsonWriter.write(result));
    }
}
