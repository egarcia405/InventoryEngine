package com.assetmark.inventory;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReservationResultJsonWriterTest {

    @Test
    void writesEmptyResultAsEmptyArrays() {
        ReservationResult result = new ReservationResult(List.of(), List.of());

        assertEquals("{\n  \"summaries\": [],\n  \"failedCommands\": []\n}", ReservationResultJsonWriter.write(result));
    }

    @Test
    void writesSummariesAndFailedCommands() {
        ReservationResult result = new ReservationResult(
                List.of(new SkuSummary("P1", 12, 7, 5, 3)),
                List.of("c3", "c8"));

        String expected = """
                {
                  "summaries": [
                    {
                      "sku": "P1",
                      "onHand": 12,
                      "reserved": 7,
                      "available": 5,
                      "shipped": 3
                    }
                  ],
                  "failedCommands": ["c3", "c8"]
                }""";

        assertEquals(expected, ReservationResultJsonWriter.write(result));
    }
}
