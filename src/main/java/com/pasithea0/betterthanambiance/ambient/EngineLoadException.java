package com.pasithea0.betterthanambiance.ambient;

/**
 * Thrown when an ambient engine definition cannot be loaded: a listed file is missing, a name in a file resolves to
 * nothing, or a required field is absent. Every problem is a startup error rather than a silently skipped definition,
 * so a typo in the data files surfaces immediately instead of as missing ambience.
 */
public class EngineLoadException extends Exception {
	public EngineLoadException(String message) {
		super(message);
	}

	public EngineLoadException(String message, Throwable cause) {
		super(message, cause);
	}
}
