package com.library.ui;

/**
 * The options of the main menu, declared once, in the order they are shown.
 *
 * <p>Before this enum existed the same information was written down three
 * times: a set of {@code OPT_*} int constants, the printed menu lines, and the
 * literal {@code "1-7"} in the prompt. Adding an option meant remembering all
 * three, and nothing would have complained if one was missed. Now the code, the
 * label and the accepted range all come from here.
 */
enum MenuOption {

    ADD(1, "Add a new book"),
    LIST(2, "List all books"),
    FIND(3, "Find a book by ISBN"),
    SEARCH(4, "Search by title or author"),
    UPDATE(5, "Update a book"),
    DELETE(6, "Delete a book"),
    EXIT(7, "Exit");

    /**
     * values() copies its array on every call, and the menu asks for it once
     * per loop, so the copy is made once here instead.
     */
    private static final MenuOption[] ALL = values();

    private final int code;
    private final String label;

    MenuOption(int code, String label) {
        this.code = code;
        this.label = label;
    }

    /** @return the number the user types to choose this option */
    int code() {
        return code;
    }

    /** @return the text shown next to the number */
    String label() {
        return label;
    }

    /** @return every option, in menu order; the array must not be modified */
    static MenuOption[] all() {
        return ALL;
    }

    /** @return the smallest number the menu accepts */
    static int lowestCode() {
        return ALL[0].code;
    }

    /** @return the largest number the menu accepts */
    static int highestCode() {
        return ALL[ALL.length - 1].code;
    }

    /**
     * Translates a typed number into the option it selects.
     *
     * @throws IllegalArgumentException if no option carries that code, which
     *         cannot happen while the caller reads the number through
     *         {@code readIntInRange(lowestCode(), highestCode())}
     */
    static MenuOption fromCode(int code) {
        for (MenuOption option : ALL) {
            if (option.code == code) {
                return option;
            }
        }
        throw new IllegalArgumentException("No menu option with code " + code);
    }
}
