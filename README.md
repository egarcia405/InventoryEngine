# Inventory Reservation Engine

An in-memory Java library that processes an ordered list of `add_stock` / `reserve` / `release` /
`ship` commands and produces per-SKU summaries and a list of failed command IDs.

## How to run

```
mvn compile exec:java -Dexec.mainClass=com.assetmark.Main   # runs the exercise's example input
```

Library entry point:

```java
ReservationResult result = new InventoryReservationEngine().process(rawCommands);
```

## Assumptions

- A command with a blank/missing `commandId` is dropped (not applied, not added to
  `failedCommands`, since there's no id to report) but logged as a `WARNING` so it isn't silent.
- `quantity` must be a positive integer for every command type, including `add_stock`.

## Design Choices & Tradeoffs

- `SkuInventory` tracks reservations **per order** (`Map<orderId, qty>`), not one SKU-wide total —
  required so `release`/`ship` fail against the correct order's balance, not just the SKU total.
- `InventoryCommand` is one record with a `CommandKind` field rather than a sealed interface per
  command type, since exhaustive `switch` pattern-matching over sealed types needs Java 21 and
  this project targets Java 17.
- Only `RawCommand`, `SkuSummary`, `ReservationResult`, `InventoryReservationEngine`,
  `RawCommandJsonReader`, and `ReservationResultJsonWriter` are public; parsing and per-SKU state
  are internal.
- `RawCommandJsonReader` / `ReservationResultJsonWriter` are minimal, hand-rolled, and scoped to
  this exercise's exact JSON shape — avoids a JSON library dependency for one fixed use case.
- No persistence or concurrency handling — out of scope per the exercise ("in-memory," no
  database/UI required).
