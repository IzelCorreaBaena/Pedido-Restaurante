package com.izel.restaurante.repository;

import com.izel.restaurante.model.Mesa;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MesaRepository extends JpaRepository<Mesa, Long> {

    List<Mesa> findByActivaTrueOrderByNumeroAsc();

    List<Mesa> findAllByOrderByNumeroAsc();

    Optional<Mesa> findByNumeroAndActivaTrue(int numero);
}
