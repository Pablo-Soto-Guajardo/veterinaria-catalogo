package cl.duoc.catalogo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

// Lo que envía el microservicio de Ventas para reservar o devolver unidades.
public record InventarioRequest(@NotEmpty @Valid List<Item> items) {
  public record Item(@NotBlank String codigo, @NotNull @Min(1) Integer cantidad) {}
}
