package com.studyflow;

import com.studyflow.model.Reminder;
import com.studyflow.repository.ReminderRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Temporary standalone runner for checking ReminderRepository CRUD operations. */
public final class ReminderRepositoryCrudCheck {

    private ReminderRepositoryCrudCheck() {
    }

    public static void main(String[] args) throws Exception {
        ReminderRepository repository = new ReminderRepository();
        UUID id = UUID.randomUUID();
        Reminder reminder = new Reminder(id, "Temporary database test " + id,
                LocalDateTime.now().plusDays(2).withNano(0), true, false);

        try {
            repository.saveReminder(reminder);
            Reminder savedReminder = repository.getReminderById(id)
                    .orElseThrow(() -> new AssertionError("SAVE failed: reminder was not found after saving."));
            verifyReminder(reminder, savedReminder);
            success("SAVE: reminder stored with its original UUID, message, trigger time, and states.");

            List<Reminder> allReminders = repository.getAllReminders();
            Reminder listedReminder = allReminders.stream()
                    .filter(candidate -> candidate.getId().equals(id))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("READ failed: reminder was not present in getAllReminders()."));
            verifyReminder(reminder, listedReminder);
            success("READ: reminder appears in getAllReminders() with all fields preserved.");

            Reminder updatedReminder = new Reminder(id, reminder.getMessage() + " updated",
                    reminder.getTriggerTime().plusHours(1), false, true);
            if (!repository.updateReminder(updatedReminder)) {
                throw new AssertionError("UPDATE failed: repository reported no reminder updated.");
            }
            Reminder retrievedUpdatedReminder = repository.getReminderById(id)
                    .orElseThrow(() -> new AssertionError("UPDATE failed: reminder was not found after updating."));
            verifyReminder(updatedReminder, retrievedUpdatedReminder);
            success("UPDATE: changed message, trigger time, triggered state, and cancelled state were stored.");

            if (!repository.deleteReminder(id)) {
                throw new AssertionError("DELETE failed: repository reported no reminder deleted.");
            }
            if (repository.getReminderById(id).isPresent()) {
                throw new AssertionError("DELETE failed: reminder is still present after deletion.");
            }
            success("DELETE: reminder removed and getReminderById() returns Optional.empty().");
        } catch (Exception | AssertionError failure) {
            System.err.println("FAILURE: " + failure.getMessage());
            throw failure;
        } finally {
            Optional<Reminder> remainingReminder = repository.getReminderById(id);
            if (remainingReminder.isPresent()) {
                repository.deleteReminder(id);
                System.out.println("CLEANUP: temporary test reminder deleted.");
            }
        }
    }

    private static void verifyReminder(Reminder expected, Reminder actual) {
        if (!expected.getId().equals(actual.getId())
                || !expected.getMessage().equals(actual.getMessage())
                || !expected.getTriggerTime().equals(actual.getTriggerTime())
                || expected.isTriggered() != actual.isTriggered()
                || expected.isCancelled() != actual.isCancelled()) {
            throw new AssertionError("Reminder fields do not match the expected values.");
        }
    }

    private static void success(String message) {
        System.out.println("SUCCESS: " + message);
    }
}
