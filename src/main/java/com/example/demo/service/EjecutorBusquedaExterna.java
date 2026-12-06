package com.example.demo.service;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import jakarta.annotation.PreDestroy;

@Component
public class EjecutorBusquedaExterna {

	private final ExecutorService executor = new ThreadPoolExecutor(4, 8, 30, TimeUnit.SECONDS,
			new ArrayBlockingQueue<>(32), new ThreadPoolExecutor.AbortPolicy());

	public <T> CompletableFuture<T> ejecutar(Supplier<T> consulta) {

		try {

			return CompletableFuture.supplyAsync(consulta, executor);

		} catch (RuntimeException error) {

			return CompletableFuture.failedFuture(error);
		}
	}

	@PreDestroy
	public void cerrar() {
		executor.shutdownNow();

	}
}