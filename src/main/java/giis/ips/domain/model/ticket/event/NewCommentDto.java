package giis.ips.domain.model.ticket.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NewCommentDto(
        @NotNull Long ticketid,
        @NotBlank String comment
) {
}
