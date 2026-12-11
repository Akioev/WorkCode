package com.example.workcode;

/** Контейнер причины отказа YouTube: строковый аргумент в Java не изменить из метода. */
final class YtStreamReason {

    private String value = "";

    void set(String text) {
        if (text != null && !text.isEmpty()) value = text;
    }

    String get() {
        return value;
    }
}
