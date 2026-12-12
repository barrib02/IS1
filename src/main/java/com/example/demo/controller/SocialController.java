package com.example.demo.controller;

import java.util.List;
import com.example.demo.dto.FavoritoResponse;
import com.example.demo.dto.ListaResponse;
import com.example.demo.dto.NivelResponse;
import com.example.demo.service.FavoritoService;
import com.example.demo.service.ListaService;
import com.example.demo.service.NivelService;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.SocialDTOs;
import com.example.demo.dto.UsuarioBusquedaDTO;
import com.example.demo.service.SocialService;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.demo.dto.InsigniaResponse;
import com.example.demo.service.InsigniaService;
@RestController
@RequestMapping("/api")
public class SocialController {

	private final SocialService social;
	private final FavoritoService favoritoService;
	private final ListaService listaService;
	
	@Autowired
	private InsigniaService insigniaService;
	
	@Autowired
	private NivelService nivelService;

	
	
	public SocialController(SocialService social, FavoritoService favoritoService, ListaService listaService) {
		this.social = social;
		this.favoritoService = favoritoService;
		this.listaService = listaService;
	}

	// ----- Ver el perfil de otro usuario -----

	@GetMapping("/vista-usuario/{id}")
	public SocialDTOs.Vista vista(@PathVariable Long id, Authentication auth) {
		return social.vista(auth.getName(), id);
	}

	@GetMapping("/vista-usuario/{id}/seguidores")
	public List<UsuarioBusquedaDTO> seguidores(@PathVariable Long id, Authentication auth) {
		return social.seguidores(auth.getName(), id);
	}

	@GetMapping("/vista-usuario/{id}/seguidos")
	public List<UsuarioBusquedaDTO> seguidos(@PathVariable Long id, Authentication auth) {
		return social.seguidos(auth.getName(), id);
	}

	@GetMapping("/vista-usuario/{id}/favoritos")
	public List<FavoritoResponse> favoritosDe(@PathVariable Long id, Authentication auth) {
		social.comprobarAcceso(auth.getName(), id);
		return favoritoService.favoritosDeUsuario(id);
	}

	@GetMapping("/vista-usuario/{id}/listas")
	public List<ListaResponse> listasDe(@PathVariable Long id, Authentication auth) {
		social.comprobarAcceso(auth.getName(), id);
		return listaService.listasPublicasDeUsuario(id);
	}
	
	// Insignias de otro usuario: mismo control de acceso que favoritos y listas.
	@GetMapping("/vista-usuario/{id}/insignias")
	public List<InsigniaResponse> insigniasDe(@PathVariable Long id, Authentication auth) {
		social.comprobarAcceso(auth.getName(), id);
		return insigniaService.insigniasDeUsuario(id);
	}

	@GetMapping("/vista-usuario/{id}/nivel")
	public NivelResponse nivelDe(@PathVariable Long id, Authentication auth) {
		social.comprobarAcceso(auth.getName(), id);
		return nivelService.nivelDe(id);
	}
	
	// ----- Seguir / dejar de seguir -----

	@PostMapping("/seguimiento/{id}")
	public Map<String, String> seguir(@PathVariable Long id, Authentication auth) {
		return Map.of("relacion", social.seguir(auth.getName(), id));
	}

	@DeleteMapping("/seguimiento/{id}")
	public Map<String, String> dejarDeSeguir(@PathVariable Long id, Authentication auth) {
		return Map.of("relacion", social.dejarDeSeguir(auth.getName(), id));
	}

	// ----- Solicitudes recibidas -----

	@GetMapping("/seguimiento/solicitudes")
	public List<SocialDTOs.Solicitud> solicitudes(Authentication auth) {
		return social.solicitudesRecibidas(auth.getName());
	}

	@PostMapping("/seguimiento/solicitudes/{id}/aceptar")
	public Map<String, String> aceptar(@PathVariable Long id, Authentication auth) {
		social.aceptar(auth.getName(), id);
		return Map.of("estado", "ACEPTADA");
	}

	@PostMapping("/seguimiento/solicitudes/{id}/rechazar")
	public Map<String, String> rechazar(@PathVariable Long id, Authentication auth) {
		social.rechazar(auth.getName(), id);
		return Map.of("estado", "RECHAZADA");
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String manejarError(IllegalArgumentException error) {
		return error.getMessage();
	}
}
