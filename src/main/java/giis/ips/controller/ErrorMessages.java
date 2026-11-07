package giis.ips.controller;

import java.util.Locale;

import org.springframework.context.MessageSource;

import giis.ips.domain.exception.ApplicationException;
import org.springframework.context.MessageSourceResolvable;


class ErrorMessages {
    static final String PREFIX = "error.";

    private final MessageSource messageSource;

    ErrorMessages(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    String of(ApplicationException e, Locale locale) {
        return of(e.getKey(), locale, e.getArgs());
    }

    String of(MessageSourceResolvable resolvable, Locale locale) {
        return messageSource.getMessage(resolvable, locale);
    }


    String of(String key, Locale locale, Object... args) {
        String fallback = messageSource.getMessage(PREFIX + "unexpected", null, key, locale);
        return messageSource.getMessage(PREFIX + key, DateFormats.localize(args, locale), fallback, locale);
    }
}