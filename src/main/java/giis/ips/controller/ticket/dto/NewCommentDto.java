package giis.ips.controller.ticket.dto;

import jakarta.validation.constraints.NotBlank;

public record NewCommentDto(
        @NotBlank String comment
) {
}
