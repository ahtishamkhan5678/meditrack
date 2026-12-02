package com.airtribe.meditrack.interfaces;

/**
 * Implemented by entities that can be found by keyword search.
 * (Package is "interfaces" because "interface" is a reserved Java keyword.)
 */
public interface Searchable {

    /** Text that keyword searches should match against (e.g. name + specialization). */
    String getSearchableText();

    /** Default case-insensitive "contains" match; implementers may override. */
    default boolean matches(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return false;
        }
        return getSearchableText().toLowerCase().contains(keyword.trim().toLowerCase());
    }
}
