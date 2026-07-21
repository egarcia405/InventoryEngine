package com.assetmark.inventory;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RawCommandJsonReaderTest {

    @Test
    void parsesAReserveCommandWithAllFields() {
        String json = """
                [ { "commandId": "c1", "type": "reserve", "orderId": "O1", "sku": "P1", "quantity": 4 } ]
                """;

        List<RawCommand> commands = RawCommandJsonReader.read(json);

        assertEquals(List.of(new RawCommand("c1", "reserve", "P1", 4, "O1")), commands);
    }

    @Test
    void addStockObjectWithNoOrderIdKeyParsesWithNullOrderId() {
        String json = """
                [ { "commandId": "c1", "type": "add_stock", "sku": "P1", "quantity": 10 } ]
                """;

        List<RawCommand> commands = RawCommandJsonReader.read(json);

        assertEquals(List.of(new RawCommand("c1", "add_stock", "P1", 10, null)), commands);
    }

    @Test
    void parsesMultipleObjectsInOrder() {
        String json = """
                [
                  { "commandId": "c1", "type": "add_stock", "sku": "P1", "quantity": 10 },
                  { "commandId": "c2", "type": "reserve", "orderId": "O1", "sku": "P1", "quantity": 4 }
                ]
                """;

        List<RawCommand> commands = RawCommandJsonReader.read(json);

        assertEquals(2, commands.size());
        assertEquals("c1", commands.get(0).commandId());
        assertEquals("c2", commands.get(1).commandId());
    }

    @Test
    void emptyArrayParsesToEmptyList() {
        assertTrue(RawCommandJsonReader.read("[]").isEmpty());
    }

    @Test
    void toleratesCompactJsonWithoutExtraWhitespace() {
        String json = "[{\"commandId\":\"c1\",\"type\":\"add_stock\",\"sku\":\"P1\",\"quantity\":10}]";

        List<RawCommand> commands = RawCommandJsonReader.read(json);

        assertEquals(List.of(new RawCommand("c1", "add_stock", "P1", 10, null)), commands);
    }

    @Test
    void negativeQuantityParsesAsANegativeInteger() {
        String json = """
                [ { "commandId": "c1", "type": "add_stock", "sku": "P1", "quantity": -5 } ]
                """;

        List<RawCommand> commands = RawCommandJsonReader.read(json);

        assertEquals(-5, commands.get(0).quantity());
    }

    @Test
    void malformedJsonThrows() {
        assertThrows(IllegalArgumentException.class, () -> RawCommandJsonReader.read("[ { \"commandId\": \"c1\" "));
    }
}
