package com.magicbaits.web.images;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class ImageStorageTest {

	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10 };

	@TempDir
	Path folder;

	private MockMultipartFile file(String name, byte[] content) {
		return new MockMultipartFile("productImage", name, "image/png", content);
	}

	@Test
	void storesAndDeletesARealImage() throws IOException {
		ImageStorage storage = new ImageStorage(folder.toString());
		String name = storage.store(file("foto.PNG", PNG));
		assertTrue(Files.exists(folder.resolve(name)));
		storage.delete(name);
		assertFalse(Files.exists(folder.resolve(name)));
	}

	@Test
	void rejectsContentThatIsNotAnImage() {
		ImageStorage storage = new ImageStorage(folder.toString());
		assertThrows(IllegalArgumentException.class, () -> storage.store(file("x.png", "<html>".getBytes())));
		assertThrows(IllegalArgumentException.class, () -> storage.store(file("x.svg", PNG)));
	}

	@Test
	void neverDeletesOutsideItsFolder() throws IOException {
		Path images = Files.createDirectory(folder.resolve("images"));
		Path outside = Files.writeString(folder.resolve("secreto.txt"), "x");
		new ImageStorage(images.toString()).delete("../secreto.txt");
		assertTrue(Files.exists(outside));
	}
}
