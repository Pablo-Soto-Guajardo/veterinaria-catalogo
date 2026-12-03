package cl.duoc.catalogo.dto;

import cl.duoc.catalogo.model.Categoria;

public record CategoriaResponse(String id, String nombre, String descripcion, String imagen) {
  public static CategoriaResponse desde(Categoria c) {
    return new CategoriaResponse(c.getId(), c.getNombre(), c.getDescripcion(), c.getImagen());
  }
}