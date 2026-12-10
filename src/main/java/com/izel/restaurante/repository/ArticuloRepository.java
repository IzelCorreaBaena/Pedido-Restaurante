package com.izel.restaurante.repository;

import com.izel.restaurante.model.Articulo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticuloRepository extends JpaRepository<Articulo, Long> {

    List<Articulo> findByActivoTrue();

    Optional<Articulo> findByIdAndActivoTrue(Long id);
}
