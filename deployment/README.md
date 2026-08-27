# Library Inventory Management System — Deployment Package

This folder is the whole application as it is handed over. It contains the
runnable program and the two scripts that start it. There is nothing to
install and nothing to configure.

```
deployment/
├── inventory-management-system.jar   the application
├── run.bat                           start it on Windows
├── run.sh                            start it on macOS / Linux
└── README.md                         this file
```

## Prerequisite

A Java **17 or newer** runtime. A JDK works too, but only the runtime is
needed to run the packaged application. Check what you have:

```bash
java -version
```

If that prints a version of 17 or above, you are ready. If the command is not
found, install a Java runtime (for example Eclipse Temurin) and try again.

## Start the application

### Windows

```bat
run.bat
```

Or without the script:

```bat
java -jar inventory-management-system.jar
```

### macOS / Linux

```bash
chmod +x run.sh
```

```bash
./run.sh
```

Or without the script:

```bash
java -jar inventory-management-system.jar
```

## Options

| Option | Effect |
|---|---|
| *(none)* | Start with an empty inventory |
| `--seed` | Start with three sample books already on the shelf |
| `--help` | Print the usage text and exit |

Arguments given to the scripts are passed straight through, so
`run.bat --seed` and `./run.sh --seed` both work.

## Using it

The application is menu driven. Type the number of an option and press Enter.

```
 1. Add a new book          5. Update a book
 2. List all books          6. Delete a book
 3. Find a book by ISBN     7. Exit
 4. Search by title or author
```

Notes for whoever is operating it:

- **Leaving a field blank cancels** the current operation and returns to the menu.
- **ISBNs are checked properly.** A number with a wrong check digit is rejected,
  and hyphens are optional — `978-0-13-468599-1` and `9780134685991` are treated
  as the same book.
- **Deleting asks for confirmation** and shows the record first.
- **Ending the input stream** (Ctrl+Z on Windows, Ctrl+D on macOS/Linux) closes
  the application cleanly.

## Important: data is not saved

The inventory is held in memory for the lifetime of the process. **Closing the
application discards every book that was entered.** This is by design for the
current version; adding persistence is listed as a future enhancement in the
developer documentation.

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `java: command not found` / `'java' is not recognized` | No Java runtime on the PATH. Install Java 17+ and reopen the terminal. |
| `Unsupported class file major version` or `UnsupportedClassVersionError` | The Java runtime is older than 17. Check with `java -version` and upgrade. |
| `inventory-management-system.jar is missing from this folder` | The jar was not copied across. Rebuild it in the project with `scripts/build.sh` (or `scripts\build.bat`), which stages this folder again. |
| `no main manifest attribute` | The jar is not the one produced by this project's build. Rebuild and copy it again. |
| Permission denied running `./run.sh` | Run `chmod +x run.sh` first. |

## Where this came from

This package is produced from the project's source by:

```bash
mvn clean package
```

which compiles the code, runs the 82 unit tests, and writes
`target/inventory-management-system.jar`. The build script then copies that jar
here. Full build, test and architecture notes are in the project's `README.md`
and `docs/Developer_Documentation.docx`.
