package cl.duoc.catalogo.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Autenticación entre microservicios: si la solicitud trae el header X-Api-Key
// con la clave compartida (SERVICIO_API_KEY), se registra como ROLE_SERVICIO.
@Component
public class ServicioApiKeyFilter extends OncePerRequestFilter {
  public static final String HEADER = "X-Api-Key";
  private final byte[] clave;

  public ServicioApiKeyFilter(@Value("${app.servicio.api-key:}") String clave) {
    this.clave = clave.getBytes(StandardCharsets.UTF_8);
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request,
      HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String recibida = request.getHeader(HEADER);
    // MessageDigest.isEqual compara en tiempo constante (no revela cuántos caracteres coinciden).
    if (clave.length > 0 && recibida != null
        && MessageDigest.isEqual(clave, recibida.getBytes(StandardCharsets.UTF_8))) {
      var auth = new UsernamePasswordAuthenticationToken("veterinaria-ventas", null,
        List.of(new SimpleGrantedAuthority("ROLE_SERVICIO")));
      SecurityContextHolder.getContext().setAuthentication(auth);
    }
    chain.doFilter(request, response);
  }
}
