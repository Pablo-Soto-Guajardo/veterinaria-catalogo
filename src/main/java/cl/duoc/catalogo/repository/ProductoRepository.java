package cl.duoc.catalogo.repository;

import cl.duoc.catalogo.model.Producto;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, String> {
  List<Producto> findByCategoriaId(String categoriaId);
  long countByCategoriaId(String categoriaId);
  
  @Query("update Producto p set p.stock = p.stock - :cantidad, p.conVentas = true "
    + "where p.codigo = :codigo and p.stock >= :cantidad")
  int descontarStock(@Param("codigo") String codigo, @Param("cantidad") int cantidad);

  @Modifying(flushAutomatically = true)
  @Query("update Producto p set p.stock = p.stock + :cantidad where p.codigo = :codigo")
  int reponerStock(@Param("codigo") String codigo, @Param("cantidad") int cantidad);
}
