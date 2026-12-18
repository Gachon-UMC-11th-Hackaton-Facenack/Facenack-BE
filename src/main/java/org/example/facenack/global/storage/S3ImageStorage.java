package org.example.facenack.global.storage;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * S3 저장소 (facenack.storage.type=s3, 운영). 버킷은 전체 공개 읽기라 돌려주는 URL을 프론트가 바로 렌더링한다.
 * <ul>
 *   <li>생성 결과: generations/{uuid}.jpg 로 올리고 전체 URL을 돌려준다 (DB에 그대로 저장)</li>
 *   <li>초기 데이터 이미지: DB 경로 /snacks/ace.jpg = S3 객체 snacks/ace.jpg. 읽은 것은 메모리에 캐시 (37장, 수 MB)</li>
 * </ul>
 * 인증은 AWS SDK 기본 순서를 따른다: 환경변수 AWS_ACCESS_KEY_ID/AWS_SECRET_ACCESS_KEY → EC2 IAM 역할.
 */
@Component
@ConditionalOnProperty(name = "facenack.storage.type", havingValue = "s3")
public class S3ImageStorage implements ImageStorage, DisposableBean {

    private final S3Client s3;
    private final String bucket;
    private final String publicBaseUrl;
    private final Map<String, byte[]> readCache = new ConcurrentHashMap<>();

    @Autowired
    public S3ImageStorage(
            @Value("${facenack.storage.s3.bucket}") String bucket,
            @Value("${facenack.storage.s3.region}") String region) {
        this(S3Client.builder().region(Region.of(region)).build(), bucket, region);
    }

    /** 테스트용: S3Client를 직접 넣는다 */
    S3ImageStorage(S3Client s3, String bucket, String region) {
        this.s3 = s3;
        this.bucket = bucket;
        this.publicBaseUrl = "https://" + bucket + ".s3." + region + ".amazonaws.com/";
    }

    @Override
    public String saveJpeg(byte[] jpeg, String dir) throws IOException {
        if (!dir.matches("[a-z0-9-]+(/[a-z0-9-]+)*")) {
            throw new IllegalArgumentException("잘못된 저장 폴더: " + dir);
        }
        String key = dir + "/" + UUID.randomUUID() + ".jpg";
        try {
            s3.putObject(PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType("image/jpeg")
                            .cacheControl("public, max-age=31536000, immutable") // UUID 이름이라 내용이 바뀌지 않음
                            .build(),
                    RequestBody.fromBytes(jpeg));
        } catch (SdkException e) {
            throw new IOException("S3 업로드 실패: " + key, e);
        }
        return publicBaseUrl + key;
    }

    @Override
    public String urlOf(String path) {
        return publicBaseUrl + ImageStorage.toKey(path);
    }

    @Override
    public byte[] read(String path) throws IOException {
        String key = ImageStorage.toKey(path);
        byte[] cached = readCache.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            byte[] bytes = s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(key).build()).asByteArray();
            readCache.put(key, bytes);
            return bytes;
        } catch (SdkException e) {
            throw new IOException("S3 읽기 실패: " + key, e);
        }
    }

    @Override
    public void destroy() {
        s3.close();
    }
}
