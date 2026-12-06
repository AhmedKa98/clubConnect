package fss.clubconnect.model;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Convertit LocalDateTime en texte ISO-8601 (2026-12-05T14:00:00) pour JAXB (SOAP et XML). */
public class LocalDateTimeAdapter extends XmlAdapter<String, LocalDateTime> {
    @Override
    public LocalDateTime unmarshal(String v) {
        return v == null || v.isBlank() ? null : LocalDateTime.parse(v.trim());
    }

    @Override
    public String marshal(LocalDateTime v) {
        return v == null ? null : DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(v.withNano(0));
    }
}
