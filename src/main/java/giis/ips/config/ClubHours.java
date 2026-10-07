package giis.ips.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

import java.time.LocalTime;

@ConfigurationProperties(prefix = "club.schedule")
public record ClubHours(
        @Name("opening-time") LocalTime opening,
        @Name("closing-time") LocalTime closing
) {
}
