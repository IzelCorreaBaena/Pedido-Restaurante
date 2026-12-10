package com.izel.restaurante.dto;

import com.izel.restaurante.model.Rol;
import java.time.Instant;

public record LoginResponse(String token, String username, String nombre, Rol rol, Instant expiraEn) {
}
