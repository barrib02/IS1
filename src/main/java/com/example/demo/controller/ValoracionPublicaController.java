package com.example.demo.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.ValoracionPublicaResponse;
import com.example.demo.service.ValoracionPublicaService;

@RestController
@RequestMapping("/api/obras")
public class ValoracionPublicaController {

	private final ValoracionPublicaService service;

	public ValoracionPublicaController(ValoracionPublicaService service) {

		this.service = service;
	}

	@GetMapping("/{obraId}/resenas")
	public List<ValoracionPublicaResponse> obtenerResenas(@PathVariable Long obraId) {

		return service.obtenerPorObra(obraId);
	}
}