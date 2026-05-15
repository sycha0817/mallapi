package org.zerock.mallapi.controller.formatter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.format.Formatter;
import org.springframework.lang.NonNull;

@SuppressWarnings("null")
public class LocalDateFormatter implements Formatter<LocalDate> {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public @NonNull LocalDate parse(@NonNull String text, @NonNull Locale locale) {

        return LocalDate.parse(text, FORMATTER);
    }

    @Override
    public @NonNull String print(@NonNull LocalDate object, @NonNull Locale locale) {

        return FORMATTER.format(object);
    }
}