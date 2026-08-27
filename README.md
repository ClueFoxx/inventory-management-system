# Library Book Inventory — Java CLI

A command-line application that manages a library's book inventory entirely in
memory. It supports the four CRUD operations plus a keyword search, and it is
written in plain Java, so it still compiles and runs with nothing but a JDK.
Week 3 added a JUnit 5 test suite on top of it, built with Maven, and Week 4
refactored the code behind that suite without changing what the program does.

*Week 2 — Java Application Development: Core Functionality Implementation.*
*Week 3 — Unit Testing and Debugging.*
*Week 4 — Code Refactoring and Optimization.*

---

## Features

| # | Menu option              | What it does                                                        |
|---|--------------------------|---------------------------------------------------------------------|
| 1 | Add a new book           | **Create** — validates every field, rejects duplicate ISBNs          |
| 2 | List all books           | **Read** — aligned table, in the order the books were added          |
| 3 | Find a book by ISBN      | **Read** — detail card for one record                                |
| 4 | Search by title/author   | **Read** — case-insensitive substring match, sorted by title         |
| 5 | Update a book            | **Update** — press Enter on a field to keep its current value        |
| 6 | Delete a book            | **Delete** — shows the record and asks for confirmation first        |
| 7 | Exit                     | Ends the session                                                     |

Data lives in a `LinkedHashMap` for the lifetime of the process; nothing is
written to disk.

---

## Requirements

| To do this                | You need                                                     |
|---------------------------|--------------------------------------------------------------|
| Run the application       | JDK 8 or newer - no libraries, no internet                    |
| Run the JUnit test suite  | JDK 17 or newer and Maven 3.6+ (JUnit 5 is downloaded once)   |

Developed and verified on JDK 24 and Maven 3.9.16.

Check your setup with:

```bash
javac -version
```

---

## Compile and run

The application itself has no dependencies, so a JDK is enough to run it -
Maven is only needed for the tests. `-sourcepath` lets `javac` pull in every
class `Main` depends on, so the whole project builds from one line.

### Windows (Command Prompt or PowerShell)

```bat
cd inventory-management-system
javac -d out -sourcepath src\main\java src\main\java\com\library\Main.java
java -cp out com.library.Main
```

Or run the helper script, which does both steps:

```bat
run.bat
```

### macOS / Linux

```bash
cd inventory-management-system
javac -d out -sourcepath src/main/java src/main/java/com/library/Main.java
java -cp out com.library.Main
```

Or:

```bash
./run.sh
```

### Start with sample data

Three real books are loaded up front, which is handy for trying List, Update
and Delete without typing anything first:

```bash
java -cp out com.library.Main --seed
```

`--help` prints the usage text. Any other flag is reported and the program exits.

### Optional: build a runnable JAR

With Maven (also runs the tests first):

```bash
mvn package
```

```bash
java -jar target/library-inventory.jar --seed
```

Without Maven, using the `out/` folder produced above (JDK 9 or newer):

```bash
jar --create --file library-inventory.jar --main-class com.library.Main -C out .
```

---

## Project structure

```
inventory-management-system/
├── pom.xml                     Maven build: Java 17, JUnit 5, Surefire
├── README.md
├── run.bat                     Windows compile-and-run helper (no Maven needed)
├── run.sh                      macOS/Linux compile-and-run helper
├── docs/
│   └── Week_3_Unit_Testing_and_Debugging_Report.docx
└── src/
    ├── main/java/com/library/          the application (Week 2)
    │   ├── Main.java               entry point: reads flags, wires the layers, starts the menu
    │   ├── model/
    │   │   └── Book.java           the entity: isbn, title, author, publicationYear
    │   ├── repository/
    │   │   ├── BookRepository.java         storage contract (interface)
    │   │   └── InMemoryBookRepository.java LinkedHashMap implementation
    │   ├── service/
    │   │   └── LibraryService.java the CRUD rules: add, list, find, search, update, delete
    │   ├── ui/
    │   │   ├── ConsoleInput.java   safe prompts: blank input, non-numbers, end of stream
    │   │   ├── LibraryMenu.java    the flow of the session
    │   │   ├── MenuOption.java     the menu options, declared once  (Week 4)
    │   │   └── BookPrinter.java    renders the table and the detail card  (Week 4)
    │   ├── util/
    │   │   └── InputValidator.java every validation rule in one place
    │   └── exception/
    │       ├── ValidationException.java     a field is invalid
    │       ├── DuplicateIsbnException.java  that ISBN is already on the shelf
    │       ├── BookNotFoundException.java   that ISBN is not on the shelf
    │       └── EndOfInputException.java     the input stream closed (Ctrl+Z / Ctrl+D)
    └── test/java/com/library/          the test suite (Week 3)
        ├── TestBooks.java          shared fixture data: real ISBNs, ready-made books
        ├── model/BookTest.java
        ├── repository/InMemoryBookRepositoryTest.java
        ├── service/LibraryServiceTest.java
        ├── util/InputValidatorTest.java
        ├── ui/
        │   ├── ConsoleInputTest.java
        │   └── LibraryMenuTest.java
        └── benchmark/
            └── PerformanceBenchmark.java   run by hand, not by Surefire  (Week 4)
```

---

## How the data flows

```
  keystrokes                                                  LinkedHashMap
      │                                                             ▲
      ▼                                                             │
 LibraryMenu ──► LibraryService ──► BookRepository ──► InMemoryBookRepository
  (console)       (CRUD rules)       (interface)          (storage)
      ▲                 │
      └── Book objects, or an exception explaining what went wrong ─┘
```

Each layer receives the one below it through its constructor, so:

- the service can be unit-tested with a fake repository — no console needed;
- swapping the map for a file or a database means writing one new class that
  implements `BookRepository` and changing one line in `Main`;
- printing stays inside the `ui` package - `LibraryMenu` and `BookPrinter` are
  the only classes that write to the screen.

---

## Validation rules

| Field            | Rule                                                                         |
|------------------|------------------------------------------------------------------------------|
| ISBN             | 10 or 13 characters after hyphens/spaces are stripped, **and** the official ISBN-10 / ISBN-13 check digit must be correct. `X` is accepted as the last character of an ISBN-10. |
| Title / Author   | Not blank, at most 120 characters, trimmed                                    |
| Publication year | A whole number between 1450 and next year                                     |
| Duplicate ISBN   | Rejected on add — the ISBN is the primary key of the inventory                |

The ISBN is normalised before it is stored, so `978-0-13-468599-1` and
`9780134685991` are recognised as the same book on add, find, update and delete.

## Error handling

- **A field is typed wrongly** → the message names the problem and that one
  field is re-prompted. Nothing is stored, and the other fields you already
  typed are kept.
- **The operation is impossible** (duplicate ISBN, unknown ISBN) → the message
  is printed and you return to the menu with the inventory untouched.
- **Update is all-or-nothing** → every new value is validated before any of
  them is written, so a rejected year cannot leave the book with a new title
  and the old year.
- **Delete asks for confirmation** and shows the exact record first.
- **A blank line cancels** any prompt and returns to the menu.
- **The menu never crashes on bad input** — letters, empty lines and
  out-of-range numbers are all re-prompted.
- **Ctrl+Z (Windows) / Ctrl+D (macOS, Linux)**, or a piped script running out,
  ends the program with a message instead of a stack trace.

---

## Example session

```
===========================================
   LIBRARY BOOK INVENTORY  (in memory)
===========================================

-------------------------------------------
 1. Add a new book
 ...
 7. Exit
-------------------------------------------
 Books on the shelf: 3
Choose an option (1-7): 1

== Add a new book ==   (leave a field blank to cancel)
ISBN (10 or 13 digits, hyphens allowed): 1234567890
  ! ISBN-10 check digit is wrong - please re-check the number.
ISBN (10 or 13 digits, hyphens allowed): 9780596009205
Title: Head First Design Patterns
Author: Eric Freeman
Publication year: abcd
  ! 'abcd' is not a whole number.
Publication year: 2004
  + Added: Head First Design Patterns by Eric Freeman (2004) [ISBN 9780596009205]

Choose an option (1-7): 2

== All books ==
  #   ISBN            TITLE                              AUTHOR                   YEAR
  --- --------------- ---------------------------------- ------------------------ ------
  1   9780134685991   Effective Java                     Joshua Bloch             2018
  2   9780132350884   Clean Code                         Robert C. Martin         2008
  3   020161622X      The Pragmatic Programmer           Andrew Hunt              1999
  4   9780596009205   Head First Design Patterns         Eric Freeman             2004
  4 book(s) listed.
```

---

## Week 3 - Unit Testing

### Testing framework

JUnit 5 (Jupiter 5.14.4), executed by Maven Surefire 3.5.6. It is the project's
only dependency and it is `test`-scoped, so the application itself still ships
with none.

### Test coverage

| Test class | Cases | What it covers |
|---|---:|---|
| `model/BookTest` | 21 | Entity validation: valid ISBN-10 / ISBN-13, formatted ISBN, blank title and author, year boundaries, setter validation, equality by ISBN |
| `util/InputValidatorTest` | 14 | The rules themselves: check digits, ISBN length, null and blank input, text length boundary, non-numeric year |
| `repository/InMemoryBookRepositoryTest` | 12 | Storage CRUD: save, find, list, delete, update, duplicate rejection, insertion order, empty-repository behaviour |
| `service/LibraryServiceTest` | 24 | Service CRUD, duplicate ISBNs, search by title and author, exceptions, all-or-nothing updates, the two Week 3 regression tests |
| `ui/ConsoleInputTest` | 4 | Invalid input handling: trimming, re-prompting on letters and out-of-range numbers, end of stream |
| `ui/LibraryMenuTest` | 4 | End-to-end menu sessions, so the Week 2 CLI keeps working |
| **Total** | **79** | 66 test methods; parameterised tests expand into several cases each |

Covered across those classes: book validation, repository CRUD, service CRUD,
search, exception handling, edge cases and regression tests.

### Run the tests

```bash
mvn test
```

A single class, when you are working on one area:

```bash
mvn test -Dtest=LibraryServiceTest
```

### Test results

Actual output of `mvn test` on JDK 24 / Maven 3.9.16:

```text
Tests run: 21, Failures: 0, Errors: 0, Skipped: 0 -- in com.library.model.BookTest
Tests run: 12, Failures: 0, Errors: 0, Skipped: 0 -- in com.library.repository.InMemoryBookRepositoryTest
Tests run: 24, Failures: 0, Errors: 0, Skipped: 0 -- in com.library.service.LibraryServiceTest
Tests run: 4,  Failures: 0, Errors: 0, Skipped: 0 -- in com.library.ui.ConsoleInputTest
Tests run: 4,  Failures: 0, Errors: 0, Skipped: 0 -- in com.library.ui.LibraryMenuTest
Tests run: 14, Failures: 0, Errors: 0, Skipped: 0 -- in com.library.util.InputValidatorTest

Tests run: 79, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The first run of the suite reported `Tests run: 77, Failures: 3` - three real
defects in the storage layer, described below. The count rose to 79 because two
regression tests were added with the fixes.

> These are the Week 3 figures. Week 4 added three more tests, so a run today
> reports 82. See the Week 4 section below.

### Bugs found and fixed

| Bug | Problem | Fix |
|-----|---------|-----|
| BUG-01 | `findAll()` promised a list the caller could sort, but returned an unmodifiable one, so sorting the listing threw `UnsupportedOperationException` | return a plain modifiable list |
| BUG-02 | The repository handed out the very objects it stored, so any caller could edit a record without going through the service | store and return copies, using a new `Book` copy constructor |
| IMP-01 | `LibraryService.updateBook()` ignored the result of `repository.update()`, so a failed write would have been reported as success | check the result and fail loudly |

The full write-up - how each bug was found, the test that exposed it, the root
cause and the regression test - is in
[docs/Week_3_Unit_Testing_and_Debugging_Report.docx](docs/Week_3_Unit_Testing_and_Debugging_Report.docx).

---

## Week 4 - Code Refactoring and Optimization

### Refactoring areas

- **DRY improvements** - three near-identical prompt loops became one generic
  `promptUntilValid`; eleven hand-written error prints became one `printError`;
  the menu options are declared once in a `MenuOption` enum instead of being
  spelled out as int constants, as printed labels, and as a literal `"1-7"`.
- **Service-layer modularization** - the search rule now has a name
  (`matchesKeyword`) and the comparator is built once instead of per search.
- **Repository optimization** - a new `findMatching(Predicate<Book>)` copies
  only the books that match, instead of copying the whole inventory and then
  discarding most of the copies.
- **Validation improvements** - ISBN normalisation extracted into
  `normalizeIsbn`, the raw text is trimmed once instead of twice, and the
  ISBN lengths, moduli and weights are named constants rather than literals.
- **Code readability** - `LibraryMenu` dropped from 418 to 380 lines and lost
  its rendering job to `BookPrinter`; the long `handleUpdate` split into
  `readEdits` and `applyEdits`.
- **Exception handling** - unchanged by design. The three checked exceptions
  already model distinct, meaningful failures, nothing is swallowed, and no
  bare `Exception` is caught anywhere in the application code.
- **Data structure analysis** - `LinkedHashMap` was re-examined and kept; see
  below.

### Testing

The complete JUnit suite was run after refactoring:

```text
Tests run: 82, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

79 of those are the Week 3 tests, unchanged and none disabled; three are new
tests covering `findMatching`. As a second check, the refactored program was
driven through a 157-line scripted CLI session and its output compared with the
output of the pre-refactor build: the two are byte-for-byte identical.

### Performance

Measured with `src/test/java/com/library/benchmark/PerformanceBenchmark.java`
on a 5,000-book inventory (JDK 24, Windows 11), best of three interleaved runs:

| Operation | Before | After | Change |
|---|---:|---:|---|
| ISBN validate + normalise | 0.074 us | 0.075 us | unchanged |
| Search, rare keyword | 236.96 us | 195.65 us | ~17% faster |
| Search, common keyword | 264.05 us | 239.91 us | ~9% faster |
| List all books | 27.62 us | 33.34 us | unchanged (within run-to-run noise) |
| Add + find + update + delete | 0.501 us | 0.493 us | unchanged |

Only search changed, and it changed by a constant factor, not by complexity:
`findMatching` avoids building 5,000 `Book` copies that a search was about to
throw away. Every operation keeps the same Big-O as before.

Three further optimisations were written, measured, and **reverted because they
were slower**: a single-pass `StringBuilder` ISBN normaliser (20.0 ms against
10.4 ms for the chained library calls), an allocation-free `regionMatches`
search (74.5 ms against 54.4 ms), and letting `findAll` delegate to
`findMatching` (8.5 ms against 6.9 ms, because the delegating version cannot
size its list in advance). `String.replace`, `String.toUpperCase` and
`String.indexOf` are JDK intrinsics that beat hand-written character loops.

### Data structures

`LinkedHashMap<String, Book>` was kept. It gives O(1) lookup, insert and delete
by ISBN and preserves insertion order for the listing, which is exactly what the
application needs. A second index over titles and authors would turn search from
O(n) into roughly O(1) per lookup, but it would have to be kept in step on every
add, update and delete, and it only pays for itself at a scale a single-user
command-line inventory never reaches. It was deliberately not added.

### Run the benchmark

```bash
mvn test-compile
```

```bash
java -cp "target/classes;target/test-classes" com.library.benchmark.PerformanceBenchmark
```

(Use `:` instead of `;` in the classpath on macOS and Linux.)

---

## Notes and limitations

- Storage is in memory only — closing the program empties the shelf. Adding
  persistence means adding one `BookRepository` implementation; no other class
  changes.
- The ISBN cannot be edited, because it identifies the record. To correct a
  mistyped ISBN, delete the book and add it again.
- The application is single-threaded; the repository is not synchronised.
