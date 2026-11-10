package giis.ips.service.facility;

import giis.ips.config.ClubHours;
import giis.ips.domain.model.facility.timeline.FacilityTimeline;
import giis.ips.domain.model.facility.timeline.TimelineSlot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FacilityTimelineServiceImpl implements FacilityTimelineService {

    private final List<FacilityOccupancySource> sources;
    private final ClubHours clubHours;

    @Override
    public FacilityTimeline getWeek(long facilityId, LocalDate date, boolean forAdmin) {
        LocalDate monday = FacilityTimeline.weekOf(date);
        List<TimelineSlot> slots = sources.stream()
                .flatMap(source -> source.slots(facilityId, monday, monday.plusDays(6), forAdmin).stream())
                .toList();
        return FacilityTimeline.of(monday, slots, clubHours.opening(), clubHours.closing(), clubHours::isOpenOn);
    }
}
