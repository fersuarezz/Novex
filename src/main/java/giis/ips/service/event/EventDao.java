package giis.ips.service.event;

import giis.ips.domain.model.event.EventDto;

import java.time.LocalDate;
import java.util.List;

public interface EventDao {
    List<EventDto> getCoursesOn(LocalDate day);
}
