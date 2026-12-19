package org.example.facenack.global.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * 로컬 개발용 저장소 (facenack.storage.type=local, 기본값). 운영은 S3ImageStorage.
 * <ul>
 *   <li>생성 결과: 서버 폴더(./uploads)에 UUID 이름으로 저장하고 /images/** 로 서빙</li>
 *   <li>초기 데이터 이미지(과자 사진·스타일 참고 이미지): resources/static 에서 읽고 그대로 서빙</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "facenack.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalImageStorage implements ImageStorage, WebMvcConfigurer {

    public static final String URL_PREFIX = "/images/";

    private final Path root;

    public LocalImageStorage(@Value("${facenack.storage.local-dir:./uploads}") String localDir) {
        this.root = Path.of(localDir).toAbsolutePath().normalize();
    }

    @Override
    public String saveJpeg(byte[] jpeg, String dir) throws IOException {
        Path folder = root.resolve(dir).normalize();
        if (!folder.startsWith(root)) {
            throw new IllegalArgumentException("잘못된 저장 폴더: " + dir);
        }
        Files.createDirectories(folder);
        String fileName = UUID.randomUUID() + ".jpg";
        Files.write(folder.resolve(fileName), jpeg);
        return URL_PREFIX + dir + "/" + fileName;
    }

    /** 로컬은 resources/static 이 그대로 서빙되므로 경로가 곧 URL이다. */
    @Override
    public String urlOf(String path) {
        return "/" + ImageStorage.toKey(path);
    }

    /** resources/static 아래에서 읽는다 (예: /snacks/ace.jpg → static/snacks/ace.jpg). */
    @Override
    public byte[] read(String path) throws IOException {
        var file = new ClassPathResource("static/" + ImageStorage.toKey(path));
        if (!file.exists()) {
            throw new IOException("이미지 없음: " + path);
        }
        try (var in = file.getInputStream()) {
            return in.readAllBytes();
        }
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(URL_PREFIX + "**")
                .addResourceLocations(root.toUri().toString());
    }
}
