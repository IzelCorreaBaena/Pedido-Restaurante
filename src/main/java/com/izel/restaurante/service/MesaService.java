package com.izel.restaurante.service;

import com.izel.restaurante.dto.MesasResponse;
import com.izel.restaurante.model.Mesa;
import com.izel.restaurante.repository.MesaRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MesaService {

    private final MesaRepository mesas;

    public MesaService(MesaRepository mesas) {
        this.mesas = mesas;
    }

    public MesasResponse listarActivas() {
        return new MesasResponse(mesas.findByActivaTrueOrderByNumeroAsc().stream().map(Mesa::getNumero).toList());
    }

    /**
     * Deja activas exactamente las mesas 1..n. Las que sobran se desactivan
     * (no se borran porque pueden tener pedidos en el historial).
     */
    @Transactional
    public MesasResponse configurar(int n) {
        Map<Integer, Mesa> existentes = mesas.findAllByOrderByNumeroAsc().stream()
                .collect(Collectors.toMap(Mesa::getNumero, Function.identity()));
        for (int numero = 1; numero <= n; numero++) {
            Mesa mesa = existentes.get(numero);
            if (mesa == null) {
                mesas.save(new Mesa(numero));
            } else {
                mesa.setActiva(true);
            }
        }
        existentes.values().stream().filter(m -> m.getNumero() > n).forEach(m -> m.setActiva(false));
        return new MesasResponse(java.util.stream.IntStream.rangeClosed(1, n).boxed().toList());
    }

    public List<Mesa> todas() {
        return mesas.findAll();
    }
}
