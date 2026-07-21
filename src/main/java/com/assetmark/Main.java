package com.assetmark;

import com.assetmark.inventory.InventoryReservationEngine;
import com.assetmark.inventory.RawCommand;
import com.assetmark.inventory.RawCommandJsonReader;
import com.assetmark.inventory.ReservationResult;
import com.assetmark.inventory.ReservationResultJsonWriter;

import java.util.List;

/**
 * Runs {@link InventoryReservationEngine} against the exercise's example input, taken verbatim
 * as JSON text, and prints the result as JSON — so both can be compared directly against the
 * exercise document.
 */
public class Main {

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

    public static void main(String[] args) {
        List<RawCommand> commands = RawCommandJsonReader.read(EXAMPLE_INPUT_JSON);

        ReservationResult result = new InventoryReservationEngine().process(commands);

        System.out.println(ReservationResultJsonWriter.write(result));
    }
}
