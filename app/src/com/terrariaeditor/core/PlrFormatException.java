package com.terrariaeditor.core;

/** A readable error raised for an invalid or unsupported Terraria player file. */
public class PlrFormatException extends Exception {
    public PlrFormatException(String message) {
        super(message);
    }

    public PlrFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
