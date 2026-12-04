
package com.example.demo.service;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public CloudinaryService(
            @Value("${cloudinary.cloud-name}") String cloudName,
            @Value("${cloudinary.api-key}") String apiKey,
            @Value("${cloudinary.api-secret}") String apiSecret) {

        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true
        ));
    }

    public String subirImagen(MultipartFile archivo, String carpeta)
            throws IOException {

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes seleccionar una imagen");
        }

        if (archivo.getContentType() == null ||
                !archivo.getContentType().startsWith("image/")) {
            throw new IllegalArgumentException(
                    "El archivo debe ser una imagen");
        }

        Map<?, ?> resultado = cloudinary.uploader().upload(
                archivo.getBytes(),
                ObjectUtils.asMap("folder", carpeta)
        );

        return (String) resultado.get("secure_url");
    }
    
 // Formatos permitidos para las portadas de obras.
 // No admitimos SVG porque puede contener scripts.
 private static final Set<String> FORMATOS_OBRA = Set.of("image/jpeg", "image/png", "image/webp");

 // Tamaño máximo de una portada: 5 MB.
 private static final long MAX_BYTES_OBRA = 5L * 1024 * 1024;

 // Igual que subirImagen, pero limitando formato y tamaño.
 public String subirImagenObra(MultipartFile archivo, String carpeta) throws IOException {

     if (archivo == null || archivo.isEmpty()) {
         throw new IllegalArgumentException("Debes seleccionar una imagen");
     }

     // Comprobamos el tipo contra una lista cerrada (no solo "empieza por image/").
     if (!FORMATOS_OBRA.contains(archivo.getContentType())) {
         throw new IllegalArgumentException("La imagen debe ser JPG, PNG o WEBP");
     }

     // Comprobamos el tamaño real recibido por el servidor.
     if (archivo.getSize() > MAX_BYTES_OBRA) {
         throw new IllegalArgumentException("La imagen no puede superar los 5 MB");
     }

     // Reutilizamos la subida existente.
     return subirImagen(archivo, carpeta);
 }
}
