package cl.duoc.catalogo.service;

import cl.duoc.catalogo.dto.InventarioRequest;
import cl.duoc.catalogo.dto.InventarioResponse;
import cl.duoc.catalogo.dto.InventarioResponse.ItemReservado;
import cl.duoc.catalogo.exception.RecursoNoEncontradoException;
import cl.duoc.catalogo.exception.StockInsuficienteException;
import cl.duoc.catalogo.model.Producto;
import cl.duoc.catalogo.repository.ProductoRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Inventario: lo usa SOLO el microservicio de Ventas (con su clave de servicio).
// El catálogo es el único dueño del stock; Ventas nunca toca esta base de datos.
@Service
public class InventarioService {
  private final ProductoRepository productos;

  public InventarioService(ProductoRepository productos) {
    this.productos = productos;
  }

  /*
   * Reserva = revisar y descontar stock en una sola transacción.
   * 1. Agrupa los ítems repetidos y busca cada producto (404 si no existe).
   * 2. Arma la foto de cada producto con su precio vigente (oferta si existe).
   * 3. Si algún producto no tiene stock suficiente, responde aprobada = false
   *    con el motivo y no descuenta nada.
   * 4. Si alcanza, descuenta con un UPDATE atómico. Si otra compra se adelantó,
   *    lanza StockInsuficienteException y la transacción se deshace completa.
   */
  @Transactional
  public InventarioResponse reservar(InventarioRequest request) {
    Map<String, Integer> cantidades = agrupar(request);
    List<ItemReservado> items = new ArrayList<>();
    String motivo = null;
    for (Map.Entry<String, Integer> entrada : cantidades.entrySet()) {
      Producto producto = buscar(entrada.getKey());
      int cantidad = entrada.getValue();
      items.add(new ItemReservado(producto.getCodigo(), producto.getNombre(),
        producto.getCategoria().getId(), producto.getCategoria().getNombre(),
        producto.precioVigente(), cantidad, producto.getImagen()));
      if (motivo == null && producto.getStock() < cantidad) {
        motivo = "Stock insuficiente para " + producto.getNombre() + ".";
      }
    }
    if (motivo != null) {
      return new InventarioResponse(false, motivo, items);
    }
    for (ItemReservado item : items) {
      if (productos.descontarStock(item.codigo(), item.cantidad()) == 0) {
        throw new StockInsuficienteException("Stock insuficiente para " + item.nombre() + ".", items);
      }
    }
    return new InventarioResponse(true, null, items);
  }

  // Devuelve unidades al inventario: pago rechazado o venta anulada.
  @Transactional
  public void devolver(InventarioRequest request) {
    for (Map.Entry<String, Integer> entrada : agrupar(request).entrySet()) {
      if (productos.reponerStock(entrada.getKey(), entrada.getValue()) == 0) {
        throw new RecursoNoEncontradoException("Producto no encontrado: " + entrada.getKey());
      }
    }
  }

  private Producto buscar(String codigo) {
    return productos.findById(codigo)
      .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado: " + codigo));
  }

  private static Map<String, Integer> agrupar(InventarioRequest request) {
    Map<String, Integer> cantidades = new LinkedHashMap<>();
    for (InventarioRequest.Item item : request.items()) {
      cantidades.merge(item.codigo().trim().toUpperCase(), item.cantidad(), Integer::sum);
    }
    return cantidades;
  }
}
