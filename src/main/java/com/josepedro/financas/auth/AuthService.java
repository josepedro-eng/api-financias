package com.josepedro.financas.auth;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.josepedro.financas.categoria.CategoriaService;
import com.josepedro.financas.comum.RegraDeNegocioException;
import com.josepedro.financas.usuario.Usuario;
import com.josepedro.financas.usuario.UsuarioRepository;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final CategoriaService categoriaService;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
                       TokenService tokenService, CategoriaService categoriaService) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.categoriaService = categoriaService;
    }

    @Transactional
    public TokenResponse cadastrar(CadastroRequest dados) {
        String email = normalizar(dados.email());
        if (usuarios.existsByEmail(email)) {
            throw new RegraDeNegocioException("Já existe uma conta com este e-mail.", HttpStatus.CONFLICT);
        }

        Usuario usuario = usuarios.save(new Usuario(dados.nome().trim(), email, passwordEncoder.encode(dados.senha())));
        categoriaService.criarCategoriasPadrao(usuario);
        return tokenService.gerar(usuario);
    }

    @Transactional(readOnly = true)
    public TokenResponse entrar(LoginRequest dados) {
        Usuario usuario = usuarios.findByEmail(normalizar(dados.email()))
                .filter(u -> passwordEncoder.matches(dados.senha(), u.getSenhaHash()))
                .orElseThrow(() -> new RegraDeNegocioException("E-mail ou senha incorretos.", HttpStatus.UNAUTHORIZED));
        return tokenService.gerar(usuario);
    }

    private String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
