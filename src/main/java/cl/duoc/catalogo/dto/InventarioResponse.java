package cl.duoc.catalogo.dto;

import java.util.List;

// Respuesta de una reserva de stock. Incluye una "foto" de cada producto
// (nombre, categoría, precio vigente e imagen) para que Ventas guarde la boleta
// completa sin tener que volver a consultar al catálogo después.
public record InventarioResponse(boolean aprobada, String motivo, List<ItemReservado> items) {
  public record ItemReservado(
    String codigo,
    String nombre,
    String categoria,
    String categoriaNombre,
    Integer precioUnitario,
    Integer cantidad,
    String imagen
  ) {}
}
