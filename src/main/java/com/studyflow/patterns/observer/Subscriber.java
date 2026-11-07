package com.studyflow.patterns.observer;

import com.studyflow.model.Reminder;

public interface Subscriber {

    void update(Reminder reminder);

}