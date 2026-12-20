package com.coffeehub.vo.common;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of every PATCH /{id}/status endpoint: {@code { "active": false }} deactivates, {@code true} brings it back. */
@Getter
@Setter
@NoArgsConstructor
public class StatusRequest {

    @NotNull(message = "Choose true or false.")
    private Boolean active;
}
