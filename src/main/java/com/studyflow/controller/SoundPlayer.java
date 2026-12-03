package com.studyflow.controller;

import com.studyflow.patterns.strategy.SoundCue;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Plays notification sounds with the JDK's built-in javax.sound (no extra library needed).
 * This is the single place where sound is produced, and it only plays when a cue is given: a
 * silent display (null cue) can therefore never make noise. Missing, unreadable or unplayable
 * sounds are ignored after one message on the console.
 */
final class SoundPlayer {

    private static final String SOUND_FOLDER = "/com/studyflow/sounds/";

    private final Map<SoundCue, Clip> clips = new EnumMap<>(SoundCue.class);
    private final Set<SoundCue> unavailable = EnumSet.noneOf(SoundCue.class);

    void play(SoundCue cue) {
        if (cue == null || unavailable.contains(cue)) {
            return;
        }
        Clip clip = clips.get(cue);
        if (clip == null) {
            clip = load(cue);
            if (clip == null) {
                unavailable.add(cue);
                return;
            }
            clips.put(cue, clip);
        }
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }

    void stopAll() {
        clips.values().forEach(clip -> {
            clip.stop();
            clip.close();
        });
        clips.clear();
    }

    private Clip load(SoundCue cue) {
        URL resource = SoundPlayer.class.getResource(SOUND_FOLDER + cue.getFileName());
        if (resource == null) {
            System.err.println("Notification sound not found: " + cue.getFileName());
            return null;
        }
        try (InputStream stream = new BufferedInputStream(resource.openStream());
             AudioInputStream audio = AudioSystem.getAudioInputStream(stream)) {
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (Exception exception) {
            System.err.println("Notification sound could not be played (" + cue.getFileName()
                    + "): " + exception.getMessage());
            return null;
        }
    }
}
