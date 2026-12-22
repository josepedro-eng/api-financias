package com.josepedro.financas.auth;

public record TokenResponse(String token, String tipo, long expiraEmSegundos, String nome) {
}
