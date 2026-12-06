package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CompletionException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EjecutorBusquedaExternaTest {

	private final EjecutorBusquedaExterna ejecutor = new EjecutorBusquedaExterna();

	@AfterEach
	void cerrar() {

		ejecutor.cerrar();
	}

	@Test
	void debeEjecutarConsulta() throws Exception {

		assertEquals("resultado", ejecutor.ejecutar(() -> "resultado").get(5, TimeUnit.SECONDS));
	}

	@Test
	void debePropagarErrorDeConsulta() {

		CompletableFuture<String> futuro = ejecutor.ejecutar(() -> {
			throw new IllegalStateException("Error API");
		});

		assertThrows(CompletionException.class, futuro::join);
	}

	@Test
	void debeEjecutarConsultasEnParalelo() throws Exception {

		CountDownLatch iniciadas = new CountDownLatch(2);

		CountDownLatch continuar = new CountDownLatch(1);

		try {

			CompletableFuture<Integer> primera = ejecutor.ejecutar(() -> {

				iniciadas.countDown();
				esperar(continuar);

				return 1;
			});

			CompletableFuture<Integer> segunda = ejecutor.ejecutar(() -> {

				iniciadas.countDown();
				esperar(continuar);

				return 2;
			});

			assertTrue(iniciadas.await(5, TimeUnit.SECONDS));

			continuar.countDown();

			assertEquals(1, primera.get(5, TimeUnit.SECONDS));

			assertEquals(2, segunda.get(5, TimeUnit.SECONDS));

		} finally {

			continuar.countDown();
		}
	}

	@Test
	void debeRechazarConsultasTrasCerrar() {

		ejecutor.cerrar();

		assertThrows(CompletionException.class, () -> ejecutor.ejecutar(() -> "resultado").join());
	}

	private void esperar(CountDownLatch latch) {

		try {

			if (!latch.await(5, TimeUnit.SECONDS)) {

				throw new IllegalStateException("Tiempo de espera agotado");
			}

		} catch (InterruptedException error) {

			Thread.currentThread().interrupt();

			throw new IllegalStateException(error);
		}
	}
}