package com.stockapp.demo.dto;

import com.stockapp.demo.model.Entrepot;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Value;

import java.io.Serializable;

/**
 * DTO for {@link Entrepot}
 */
@Value
public class EntrepotDto implements Serializable {
    Long id;
    @NotNull
    @NotEmpty
    String name;
    @NotNull
    @NotEmpty
    String city;
}