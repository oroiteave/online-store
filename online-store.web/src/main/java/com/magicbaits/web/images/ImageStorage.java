package com.magicbaits.web.images;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/** Guarda y borra las imagenes de productos comprobando que de verdad sean imagenes. */
@Component
public class ImageStorage {

	private static final Logger LOG = LoggerFactory.getLogger(ImageStorage.class);

	private final Path directory;

	public ImageStorage(@Value("${app.images.dir:../product-images}") String directory) {
		this.directory = Path.of(directory).toAbsolutePath().normalize();
	}

	/** @return el nombre con el que se guardo */
	public String store(MultipartFile file) throws IOException {
		String name = String.valueOf(file.getOriginalFilename());
		String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
		byte[] content = file.getBytes();
		if (!matches(extension, content)) {
			throw new IllegalArgumentException("El archivo no es una imagen jpg, png, gif o webp valida");
		}
		String stored = UUID.randomUUID() + "." + extension;
		Files.createDirectories(directory);
		Files.write(directory.resolve(stored), content);
		return stored;
	}

	public void delete(String name) {
		if (name == null || name.isBlank()) {
			return;
		}
		Path file = directory.resolve(name).normalize();
		if (!directory.equals(file.getParent())) {
			LOG.warn("Nombre de imagen fuera de la carpeta, no se borra: {}", name);
			return;
		}
		try {
			Files.deleteIfExists(file);
		} catch (IOException e) {
			LOG.warn("No se pudo borrar la imagen {}", file, e);
		}
	}

	/** La extension y los primeros bytes del contenido deben coincidir. */
	private static boolean matches(String extension, byte[] content) {
		return switch (extension) {
			case "jpg", "jpeg", "jfif" -> startsWith(content, 0, new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF });
			case "png" -> startsWith(content, 0, new byte[] { (byte) 0x89, 'P', 'N', 'G' });
			case "gif" -> startsWith(content, 0, "GIF8".getBytes(StandardCharsets.US_ASCII));
			case "webp" -> startsWith(content, 0, "RIFF".getBytes(StandardCharsets.US_ASCII))
					&& startsWith(content, 8, "WEBP".getBytes(StandardCharsets.US_ASCII));
			default -> false;
		};
	}

	private static boolean startsWith(byte[] content, int offset, byte[] expected) {
		return content.length >= offset + expected.length
				&& Arrays.equals(content, offset, offset + expected.length, expected, 0, expected.length);
	}
}
