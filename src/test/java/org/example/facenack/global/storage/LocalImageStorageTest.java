package org.example.facenack.global.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalImageStorageTest {

    @TempDir
    Path dir;

    @Test
    void usesDbPathAsUrl() {
        assertThat(new LocalImageStorage(dir.toString()).urlOf("/snacks/ace.jpg")).isEqualTo("/snacks/ace.jpg");
    }

    @Test
    void readsSnackPhotoAndMascotFromResourcesStatic() throws IOException {
        LocalImageStorage storage = new LocalImageStorage(dir.toString());

        assertThat(storage.read("/snacks/ace.jpg")).isNotEmpty();
        assertThat(storage.read("/ai/style-reference.png")).isNotEmpty();
        assertThatThrownBy(() -> storage.read("/snacks/none.jpg")).isInstanceOf(IOException.class);
    }
}
