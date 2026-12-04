package com.example.demo.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.demo.dto.SancionResponse;
import com.example.demo.entity.*;
import com.example.demo.repository.*;

@Service
public class ModeracionUsuariosService {

    private final UsuarioRepository usuarios;
    private final SancionUsuarioRepository sanciones;

    public ModeracionUsuariosService(
            UsuarioRepository usuarios,
            SancionUsuarioRepository sanciones) {

        this.usuarios = usuarios;
        this.sanciones = sanciones;
    }

    public void suspender(
            Long usuarioId,
            Long moderadorId,
            String motivo) {

        Usuario usuario =
                usuarios.findById(usuarioId)
                .orElseThrow();

        usuario.setSuspendido(true);

        usuarios.save(usuario);

        sanciones.save(
                new SancionUsuario(
                        usuarioId,
                        moderadorId,
                        motivo,
                        true));
    }

    public void restaurar(
            Long usuarioId,
            Long moderadorId,
            String motivo) {

        Usuario usuario =
                usuarios.findById(usuarioId)
                .orElseThrow();

        usuario.setSuspendido(false);

        usuarios.save(usuario);

        sanciones.save(
                new SancionUsuario(
                        usuarioId,
                        moderadorId,
                        motivo,
                        false));
    }

    public List<SancionResponse>
    historial(Long usuarioId) {

        return sanciones
                .findByUsuarioIdOrderByFechaDesc(
                        usuarioId)
                .stream()
                .map(s -> new SancionResponse(
                        s.getId(),
                        s.getMotivo(),
                        s.isSuspension(),
                        s.getFecha()))
                .toList();
    }
    
    public List<Usuario> listarUsuarios() {

        return usuarios.findAll();
    }
    
    public List<SancionResponse>
    historialCompleto() {

        return sanciones
                .findAllByOrderByFechaDesc()
                .stream()
                .map(s -> new SancionResponse(
                        s.getId(),
                        s.getMotivo(),
                        s.isSuspension(),
                        s.getFecha()))
                .toList();
    }
    
}