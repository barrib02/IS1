package com.example.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// La página principal de Shelfie es el buscador: "/" redirige a /search.html.
@Controller
public class HolaController {
	@GetMapping("/")
	public String inicio() {
		return "redirect:/search.html";
	}
}
