package cl.duoc.catalogo;

import static org.junit.jupiter.api.Assertions.*;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogoApiIntegrationTest {
  @Value("${local.server.port}") int puerto;
  @Value("${app.jwt.secret}") String secreto;
  private final HttpClient cliente = HttpClient.newHttpClient();

  private String token(String correo, String rol, String issuer) {
    Date ahora = new Date();
    return Jwts.builder().issuer(issuer).subject(correo).claim("rol", rol)
      .issuedAt(ahora).expiration(new Date(ahora.getTime() + 60_000))
      .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secreto))).compact();
  }

  private String token(String correo, String rol) {
    return token(correo, rol, "veterinaria-auth");
  }

  private HttpResponse<String> enviar(String metodo, String ruta, String json, String token)
      throws Exception {
    return enviar(metodo, ruta, json, token, null);
  }

  private HttpResponse<String> enviar(String metodo, String ruta, String json, String token,
      String apiKey) throws Exception {
    HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
      .header("Content-Type", "application/json")
      .method(metodo, json == null ? HttpRequest.BodyPublishers.noBody()
        : HttpRequest.BodyPublishers.ofString(json));
    if (token != null) builder.header("Authorization", "Bearer " + token);
    if (apiKey != null) builder.header("X-Api-Key", apiKey);
    return cliente.send(builder.build(), HttpResponse.BodyHandlers.ofString());
  }

  private int stockDe(String codigo) throws Exception {
    String cuerpo = enviar("GET", "/api/v1/productos/" + codigo, null, null).body();
    var m = java.util.regex.Pattern.compile("\"stock\":(\\d+)").matcher(cuerpo);
    assertTrue(m.find());
    return Integer.parseInt(m.group(1));
  }

  private static final String PRODUCTO_NUEVO = """
    {"codigo":"%s","nombre":"Producto de prueba","categoria":"higiene","presentacion":"Unidad",
     "descripcion":"Solo pruebas","precio":5000,"precioOferta":null,"stock":10,"stockCritico":2,"imagen":""}
    """;

  private static final String CLAVE = "clave-de-prueba";

  private static String items(String codigo, int cantidad) {
    return "{\"items\":[{\"codigo\":\"" + codigo + "\",\"cantidad\":" + cantidad + "}]}";
  }

  @Test
  void catalogoEsPublico() throws Exception {
    var r = enviar("GET", "/api/v1/productos", null, null);
    assertEquals(200, r.statusCode());
    assertTrue(r.body().contains("ME004"));
    assertEquals(200, enviar("GET", "/api/v1/categorias", null, null).statusCode());
  }

  @Test
  void crearProductoSinTokenEntrega401() throws Exception {
    assertEquals(401, enviar("POST", "/api/v1/productos", PRODUCTO_NUEVO.formatted("PR901"), null).statusCode());
  }

  @Test
  void crearProductoComoVendedorEntrega403() throws Exception {
    String t = token("vendedor@duoc.cl", "VENDEDOR");
    assertEquals(403, enviar("POST", "/api/v1/productos", PRODUCTO_NUEVO.formatted("PR902"), t).statusCode());
  }

  @Test
  void crearProductoComoAdminEntrega201() throws Exception {
    String t = token("admin@duoc.cl", "ADMIN");
    var r = enviar("POST", "/api/v1/productos", PRODUCTO_NUEVO.formatted("PR903"), t);
    assertEquals(201, r.statusCode());
    assertEquals(200, enviar("GET", "/api/v1/productos/PR903", null, null).statusCode());
    assertEquals(204, enviar("DELETE", "/api/v1/productos/PR903", null, t).statusCode());
  }

  @Test
  void tokenDeOtroEmisorEntrega401() throws Exception {
    String falso = token("admin@duoc.cl", "ADMIN", "otro-emisor");
    assertEquals(401, enviar("POST", "/api/v1/productos", PRODUCTO_NUEVO.formatted("PR904"), falso).statusCode());
  }

  @Test
  void eliminarCategoriaConProductosEntrega409() throws Exception {
    String t = token("admin@duoc.cl", "ADMIN");
    var r = enviar("DELETE", "/api/v1/categorias/antiparasitarios", null, t);
    assertEquals(409, r.statusCode());
    assertTrue(r.body().contains("producto"));
  }

  @Test
  void inventarioSinClaveDeServicioEntrega401() throws Exception {
    assertEquals(401, enviar("POST", "/api/v1/inventario/reservas", items("HI002", 1), null).statusCode());
    assertEquals(401, enviar("POST", "/api/v1/inventario/reservas", items("HI002", 1), null, "clave-falsa").statusCode());
  }

  @Test
  void inventarioNoLoPuedeUsarUnAdminConJwt() throws Exception {
    String t = token("admin@duoc.cl", "ADMIN");
    assertEquals(403, enviar("POST", "/api/v1/inventario/reservas", items("HI002", 1), t).statusCode());
  }

  @Test
  void reservaDescuentaStockYDevolucionLoRepone() throws Exception {
    int antes = stockDe("ME006");
    var r = enviar("POST", "/api/v1/inventario/reservas", items("ME006", 2), null, CLAVE);
    assertEquals(200, r.statusCode());
    assertTrue(r.body().contains("\"aprobada\":true"));
    assertTrue(r.body().contains("\"precioUnitario\":3900"));
    assertEquals(antes - 2, stockDe("ME006"));

    assertEquals(204, enviar("POST", "/api/v1/inventario/devoluciones", items("ME006", 2), null, CLAVE).statusCode());
    assertEquals(antes, stockDe("ME006"));
  }

  @Test
  void reservaSinStockSuficienteNoDescuentaNada() throws Exception {
    var r = enviar("POST", "/api/v1/inventario/reservas", items("ME011", 1), null, CLAVE);
    assertEquals(200, r.statusCode());
    assertTrue(r.body().contains("\"aprobada\":false"));
    assertTrue(r.body().contains("Stock insuficiente"));
    assertEquals(0, stockDe("ME011"));
  }

  @Test
  void reservaDeProductoInexistenteEntrega404() throws Exception {
    assertEquals(404, enviar("POST", "/api/v1/inventario/reservas", items("NO-EXISTE", 1), null, CLAVE).statusCode());
  }

  @Test
  void productoConVentasNoSeElimina() throws Exception {
   
    var r = enviar("DELETE", "/api/v1/productos/ME004", null, token("admin@duoc.cl", "ADMIN"));
    assertEquals(409, r.statusCode());
    assertTrue(r.body().contains("ventas"));
  }
}
