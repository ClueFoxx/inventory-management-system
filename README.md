# Library Book Inventory — Java CLI

A command-line application that manages a library's book inventory entirely in
memory. It supports the four CRUD operations plus a keyword search, and it is
written in plain Java (no build tool, no external dependency) so it compiles
and runs with nothing but a JDK.

*Week 2 task — Java Application Development: Core Functionality Implementation.*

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

- JDK 8 or newer (developed and tested on JDK 24)
- No internet access, no libraries to download

Check your setup with:

```bash
javac -version
```

---

## Compile and run

Two commands, no build tool. `-sourcepath` lets `javac` pull in every class
`Main` depends on, so the whole project builds from one line.

### Windows (Command Prompt or PowerShell)

```bat
cd inventory-management-system
javac -d out -sourcepath src src\com\library\Main.java
java -cp out com.library.Main
```

Or run the helper script, which does both steps:

```bat
run.bat
```

### macOS / Linux

```bash
cd inventory-management-system
javac -d out -sourcepath src src/com/library/Main.java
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

Requires JDK 9 or newer (for the `--main-class` flag):

```bash
jar --create --file library-inventory.jar --main-class com.library.Main -C out .
java -jar library-inventory.jar --seed
```

---

## Project structure

```
inventory-management-system/
├── README.md
├── run.bat                     Windows compile-and-run helper
├── run.sh                      macOS/Linux compile-and-run helper
└── src/com/library/
    ├── Main.java               entry point: reads flags, wires the layers, starts the menu
    ├── model/
    │   └── Book.java           the entity: isbn, title, author, publicationYear
    ├── repository/
    │   ├── BookRepository.java         storage contract (interface)
    │   └── InMemoryBookRepository.java LinkedHashMap implementation
    ├── service/
    │   └── LibraryService.java the CRUD rules: add, list, find, search, update, delete
    ├── ui/
    │   ├── ConsoleInput.java   safe prompts: blank input, non-numbers, end of stream
    │   └── LibraryMenu.java    the menu loop, tables and messages
    ├── util/
    │   └── InputValidator.java every validation rule in one place
    └── exception/
        ├── ValidationException.java     a field is invalid
        ├── DuplicateIsbnException.java  that ISBN is already on the shelf
        ├── BookNotFoundException.java   that ISBN is not on the shelf
        └── EndOfInputException.java     the input stream closed (Ctrl+Z / Ctrl+D)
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
- `LibraryMenu` is the only class that touches `System.out`.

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

## Notes and limitations

- Storage is in memory only — closing the program empties the shelf. Adding
  persistence means adding one `BookRepository` implementation; no other class
  changes.
- The ISBN cannot be edited, because it identifies the record. To correct a
  mistyped ISBN, delete the book and add it again.
- The application is single-threaded; the repository is not synchronised.
