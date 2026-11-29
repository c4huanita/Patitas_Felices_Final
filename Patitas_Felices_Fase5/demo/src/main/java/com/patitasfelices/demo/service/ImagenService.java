package com.patitasfelices.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;


@Service
public class ImagenService {

    private static final Logger log = LoggerFactory.getLogger(ImagenService.class);
    private static final String PREFIJO_WEB = "/Img/";

    private final Path directorio;

    public ImagenService(@Value("${app.upload-dir:${user.home}/patitas-felices/uploads}") String carpeta) {
        this.directorio = Paths.get(carpeta).toAbsolutePath().normalize();
        try {
            Files.createDirectories(directorio);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear la carpeta de imágenes: " + directorio, e);
        }
    }

    public Path getDirectorio() {
        return directorio;
    }

    public boolean esImagenValida(MultipartFile file) {
        return extensionReal(file) != null;
    }

    public String guardar(MultipartFile file) throws IOException {
        String extension = extensionReal(file);
        if (extension == null) {
            throw new IllegalArgumentException("La foto debe ser un archivo PNG o JPG");
        }
        String original = file.getOriginalFilename() == null ? "foto" : file.getOriginalFilename();
        int punto = original.lastIndexOf('.');
        String base = (punto > 0 ? original.substring(0, punto) : original).replaceAll("[^a-zA-Z0-9_-]", "_");
        if (base.length() > 40) {
            base = base.substring(0, 40);
        }
        String nombreArchivo = System.currentTimeMillis() + "_" + base + extension;

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, directorio.resolve(nombreArchivo), StandardCopyOption.REPLACE_EXISTING);
        }
        return PREFIJO_WEB + nombreArchivo;
    }

    public void eliminar(String rutaWeb) {
        if (rutaWeb == null || !rutaWeb.startsWith(PREFIJO_WEB)) {
            return;
        }
        Path archivo = directorio.resolve(rutaWeb.substring(PREFIJO_WEB.length())).normalize();
        if (!archivo.startsWith(directorio)) {
            return; 
        }
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            log.warn("No se pudo borrar la foto {}", archivo, e);
        }
    }

    private String extensionReal(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try (InputStream in = file.getInputStream()) {
            byte[] c = in.readNBytes(8);
            boolean png = c.length >= 8 && (c[0] & 0xFF) == 0x89 && c[1] == 'P' && c[2] == 'N' && c[3] == 'G'
                    && c[4] == 0x0D && c[5] == 0x0A && c[6] == 0x1A && c[7] == 0x0A;
            if (png) {
                return ".png";
            }
            boolean jpg = c.length >= 3 && (c[0] & 0xFF) == 0xFF && (c[1] & 0xFF) == 0xD8 && (c[2] & 0xFF) == 0xFF;
            if (jpg) {
                return ".jpg";
            }
        } catch (IOException e) {
            log.warn("No se pudo leer el archivo subido", e);
        }
        return null;
    }
}
