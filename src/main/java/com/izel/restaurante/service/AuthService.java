package com.izel.restaurante.service;

import com.izel.restaurante.dto.LoginRequest;
import com.izel.restaurante.dto.LoginResponse;
import com.izel.restaurante.model.Usuario;
import com.izel.restaurante.repository.UsuarioRepository;
import com.izel.restaurante.security.TokenService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    public LoginResponse login(LoginRequest req) {
        Usuario usuario = usuarios.findByUsername(req.username().trim())
                .filter(Usuario::isActivo)
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Credenciales incorrectas"));
        return tokens.emitir(usuario);
    }
}
