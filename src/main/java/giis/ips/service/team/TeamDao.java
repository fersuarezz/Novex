package giis.ips.service.team;

import giis.ips.domain.model.team.TeamDto;

import java.util.List;
import java.util.Optional;

public interface TeamDao {
    List<TeamDto> getAll();

    boolean existsByName(String name);

    long create(String name);

    void assignMembers(long teamId, List<Long> userIds);

    void assignFacilities(long teamId, List<Long> facilityIds);

    Optional<TeamDto> findById(long id);
}