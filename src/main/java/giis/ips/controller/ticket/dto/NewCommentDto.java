package giis.ips.controller.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NewCommentDto(
        @NotNull Long ticketId,
        @NotBlank String comment
) {
}
