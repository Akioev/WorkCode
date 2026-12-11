package com.example.workcode;

import androidx.media3.common.PlaybackException;
import androidx.media3.datasource.HttpDataSource;

import java.io.IOException;

/** Понятный текст ошибки воспроизведения: HTTP-код, сообщение или имя кода. */
final class PlaybackErrorText {

    private PlaybackErrorText() {
    }

    static String describe(PlaybackException error) {
        if (error == null) return "неизвестная ошибка";
        for (Throwable cause = error.getCause(); cause != null; cause = cause.getCause()) {
            if (cause instanceof HttpDataSource.InvalidResponseCodeException) {
                int code = ((HttpDataSource.InvalidResponseCodeException) cause).responseCode;
                return "HTTP " + code;
            }
            if (cause instanceof IOException) {
                String message = cause.getMessage();
                if (message != null && !message.trim().isEmpty()) return message;
            }
        }
        String message = error.getMessage();
        if (message != null && !message.trim().isEmpty()) return message;
        return error.getErrorCodeName();
    }
}
