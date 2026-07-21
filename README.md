# Inventory Reservation Engine

An in-memory engine that processes an ordered list of inventory commands
(`add_stock` / `reserve` / `release` / `ship`) and produces per-SKU summaries plus a list of
failed commandIds. Built for the take-home exercise in `docs/exercise.docx`
(design notes in `docs/implementation-plan.md`).

## How to run

```
mvn test          # runs the unit test suite (49 tests)
mvn compile exec:java -Dexec.mainClass=com.assetmark.Main   # runs the exercise's example input
```

`Main` holds the exercise's example input as literal JSON text (copied from the exercise doc,
unmodified), parses it with `RawCommandJsonReader`, runs it through the engine, and prints the
result via `ReservationResultJsonWriter` — so the printed output can be compared directly against
the exercise doc's "Example Output." `ExerciseExampleAcceptanceTest` asserts that comparison
programmatically: literal doc input JSON in, literal doc output JSON out, byte for byte.

The real library entry point, independent of JSON, is:

```java
ReservationResult result = new InventoryReservationEngine().process(rawCommands);
```

`RawCommand` mirrors the untrusted input shape exactly (`commandId`, `type`, `sku`, `quantity`,
`orderId`); `ReservationResult` holds the sorted `summaries` and the ordered `failedCommands`.
`RawCommandJsonReader` / `ReservationResultJsonWriter` are optional adapters for callers that have
JSON instead of already-built `RawCommand` objects.

## Design

- `RawCommand` → `CommandParser` → `InventoryCommand`: parsing/validation is a single pass that
  either produces a well-formed command or nothing (`Optional`). An `InventoryCommand`'s compact
  constructor re-checks its own invariants as a fail-fast safety net, but the parser is what
  decides pass/fail — invalid input is never turned into an exception for control flow.
- `SkuInventory` is the only mutable class. It tracks reservations **per order**
  (`Map<orderId, quantity>`), not just a SKU-wide total — required because `release`/`ship` must
  fail based on what *that order* currently has reserved (see the exercise's own example: order
  `O100` reserves 4, ships 3, then a second ship of 2 fails because only 1 remains for that
  order, even though the SKU overall still has plenty reserved for `O200`).
- `InventoryReservationEngine.process` only ever creates a `SkuInventory` entry on a *successful*
  `add_stock`; `reserve`/`release`/`ship` look up existing entries and fail if none exists. That
  makes "only include SKUs with at least one successful command" fall out of the map contents for
  free, with no separate filtering step.
- Duplicate `commandId` handling: a `LinkedHashSet` of seen ids is checked before parsing. The
  first occurrence is processed normally (and can itself succeed or fail on its own merits);
  every later occurrence is added straight to `failedCommands` without being parsed or applied.
- `RawCommandJsonReader` / `ReservationResultJsonWriter` are small, hand-rolled parsers/writers
  scoped exactly to the flat shape these two types need (string/integer/null fields, no nesting).
  They exist so the exercise's literal JSON example can be fed in and compared against unmodified,
  without pulling in a general-purpose JSON library for one fixed, known shape.

## Assumptions

- **Blank/missing `commandId`**: the spec requires it to be non-blank, but `failedCommands` is a
  list of commandIds, so there's no defined slot for "invalid because the id itself is blank."
  Such commands are not applied and not added to `failedCommands`, since there's no id to report —
  confirmed as the intended behavior (the alternative, pushing a blank/empty string into
  `failedCommands`, was considered and rejected). They're not silently dropped, though: each one
  logs a `WARNING` via `java.util.logging` (`InventoryReservationEngine.java`) naming the offending
  `RawCommand`, so malformed input upstream is visible instead of vanishing without a trace.
- `quantity` must be a positive integer for every command type (including `add_stock`), per the
  spec's blanket rule "`quantity` must be greater than 0."

## Tradeoffs

- **One `InventoryCommand` record with a `CommandKind` enum field, not a sealed interface with
  one record per command type.** A sealed hierarchy would read slightly better (each command type
  only carries the fields it needs), but exhaustive `switch` pattern-matching over a sealed type
  (`case Reserve r -> ...`) is a preview-only feature until Java 21, and this project targets
  Java 17. Switching over the `CommandKind` enum gets the same exhaustiveness checking from the
  compiler without preview flags. `orderId` is `null` for `add_stock` and documented as such.
- Everything except `RawCommand`, `SkuSummary`, `ReservationResult`, `InventoryReservationEngine`,
  `RawCommandJsonReader`, and `ReservationResultJsonWriter` is package-private —
  parsing/validation and the per-SKU state machine are internal details, not API surface.
- The JSON reader/writer are intentionally not general-purpose (no nested objects/arrays, no
  floating-point numbers, no escape-sequence decoding beyond keeping the escaped character
  as-is) — they cover exactly the flat, fixed shape this exercise uses. A real external API would
  use a proper JSON library instead of hand-rolled parsing.
- No persistence, no concurrency handling — explicitly out of scope per the exercise
  ("in-memory," "no UI or database-backed application"). See `docs/implementation-plan.md` §9 for
  how the design would extend to concurrent commands, durable storage, an API, and audit/replay,
  since the exercise calls those out as optional follow-up discussion topics rather than
  requirements.
