package com.studyflow.patterns.strategy;

/** Logical sound identifiers. A null cue in {@link DisplayOptions} means "silent". */
public enum SoundCue {
    NORMAL("normal.wav"),
    POPUP("popup.wav"),
    IMPORTANT("important.wav"),
    EMERGENCY("emergency.wav"),
    CRITICAL_ALERT("critical.wav");

    private final String fileName;

    SoundCue(String fileName) {
        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName;
    }
}
