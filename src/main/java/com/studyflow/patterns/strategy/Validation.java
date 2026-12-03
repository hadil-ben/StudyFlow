package com.studyflow.patterns.strategy;

import java.time.Duration;
import java.util.Objects;

final class Validation {

    private Validation() {
    }

    static Duration positive(Duration value, String name) {
        Objects.requireNonNull(value, name + " cannot be null.");
        if (value.isNegative() || value.isZero()) {
            throw new IllegalArgumentException(name + " must be positive.");
        }
        return value;
    }
}
