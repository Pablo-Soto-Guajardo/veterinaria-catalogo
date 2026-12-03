package cl.duoc.catalogo.controller;

import cl.duoc.catalogo.dto.InventarioRequest;
import cl.duoc.catalogo.dto.InventarioResponse;
import cl.duoc.catalogo.exception.StockInsuficienteException;
import cl.duoc.catalogo.service.InventarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventario")
@Tag(name = "Inventario (interno)", description = "Reserva y devolución de stock. Solo microservicio de Ventas")
@SecurityRequirement(name = "servicioApiKey")
public class InventarioController {
  private final InventarioService service;
  public InventarioController(InventarioService service) { this.service = service; }

  @PostMapping("/reservas")
  @Operation(summary = "Revisa y descuenta stock; devuelve el precio vigente de cada producto")
  public InventarioResponse reservar(@Valid @RequestBody InventarioRequest request) {
    try {
      return service.reservar(request);
    } catch (StockInsuficienteException e) {
      return new InventarioResponse(false, e.getMessage(), e.getItems());
    }
  }

  @PostMapping("/devoluciones")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "Devuelve unidades al stock (pago rechazado o venta anulada)")
  public void devolver(@Valid @RequestBody InventarioRequest request) {
    service.devolver(request);
  }
}