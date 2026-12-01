package cl.duoc.catalogo.exception;

import cl.duoc.catalogo.dto.InventarioResponse;
import java.util.List;

// Se lanza cuando otra compra se llevó las últimas unidades entre la revisión
// y el descuento. Al salir de la transacción, se deshacen los descuentos ya hechos.
public class StockInsuficienteException extends RuntimeException {
  private final transient List<InventarioResponse.ItemReservado> items;

  public StockInsuficienteException(String mensaje, List<InventarioResponse.ItemReservado> items) {
    super(mensaje);
    this.items = items;
  }

  public List<InventarioResponse.ItemReservado> getItems() {
    return items;
  }
}
