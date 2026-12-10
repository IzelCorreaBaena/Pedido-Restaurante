package com.izel.restaurante.security;

import com.izel.restaurante.dto.LoginResponse;
import com.izel.restaurante.model.Usuario;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

/** Emite JWT firmados con HS256. Spring Security los valida en cada petición (resource server). */
@Service
public class TokenService {

    public static final String CLAIM_ROL = "rol";

    private final JwtEncoder encoder;
    private final Duration duracion;
    private final Clock clock;

    public TokenService(JwtEncoder encoder,
                        @Value("${app.jwt.expiracion-minutos}") long minutos,
                        Clock clock) {
        this.encoder = encoder;
        this.duracion = Duration.ofMinutes(minutos);
        this.clock = clock;
    }

    public LoginResponse emitir(Usuario usuario) {
        Instant ahora = clock.instant();
        Instant expira = ahora.plus(duracion);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("pedido-restaurante")
                .subject(usuario.getUsername())
                .issuedAt(ahora)
                .expiresAt(expira)
                .claim(CLAIM_ROL, usuario.getRol().name())
                .claim("nombre", usuario.getNombre())
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
        return new LoginResponse(token, usuario.getUsername(), usuario.getNombre(), usuario.getRol(), expira);
    }
}
