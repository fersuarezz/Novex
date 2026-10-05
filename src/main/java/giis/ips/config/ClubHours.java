package giis.ips.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalTime;

@ConfigurationProperties(prefix = "club.hours")
public record ClubHours(LocalTime opening, LocalTime closing) {
}
