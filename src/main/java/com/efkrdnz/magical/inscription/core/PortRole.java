package com.efkrdnz.magical.inscription.core;

/** What one side of a mark is for. */
public enum PortRole {
    NONE,
    /** Plain metal. */
    JOIN,
    IN,
    /** The way out; a junction's preferred way. */
    OUT,
    /** A junction's other way. */
    OTHER,
    /** A gap's control. */
    CONTROL
}
