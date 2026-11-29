package com.example.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.Creador;

public interface CreadorRepository extends JpaRepository<Creador, Long> {

    Optional<Creador> findFirstByNombreIgnoreCase(String nombre);

    List<Creador> findTop6ByNombreContainingIgnoreCase(String nombre);
}