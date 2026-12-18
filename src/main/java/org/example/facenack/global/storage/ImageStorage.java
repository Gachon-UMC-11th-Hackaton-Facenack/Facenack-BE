package org.example.facenack.global.storage;

import java.io.IOException;

/**
 * 이미지 저장소. facenack.storage.type 으로 고른다: local(LocalImageStorage, 기본) / s3(S3ImageStorage, 운영).
 *
 * <p>초기 데이터 이미지(과자 사진, 스타일 참고 이미지)는 DB에 <b>경로</b>만 둔다 (예: {@code /snacks/ace.jpg}).
 * 같은 경로가 로컬에서는 {@code resources/static/snacks/ace.jpg}, 운영에서는 S3 객체 {@code snacks/ace.jpg} 를 가리킨다.
 */
public interface ImageStorage {

    /**
     * 생성 결과 이미지를 저장한다.
     *
     * @param jpeg JPEG 바이트
     * @param dir  저장할 하위 폴더 (예: generations)
     * @return 브라우저에서 바로 열 수 있는 URL (DB에 그대로 저장)
     */
    String saveJpeg(byte[] jpeg, String dir) throws IOException;

    /** 경로(예: /snacks/ace.jpg)를 브라우저에서 열 수 있는 URL로 바꾼다. */
    String urlOf(String path);

    /** 경로의 이미지를 읽는다 (AI 입력용). 없거나 못 읽으면 IOException. */
    byte[] read(String path) throws IOException;

    /** "/snacks/ace.jpg" → "snacks/ace.jpg". 상위 폴더 이동이나 이상한 문자는 거부한다. */
    static String toKey(String path) {
        String key = path.startsWith("/") ? path.substring(1) : path;
        if (!key.matches("[A-Za-z0-9._-]+(/[A-Za-z0-9._-]+)*") || key.contains("..")) {
            throw new IllegalArgumentException("잘못된 이미지 경로: " + path);
        }
        return key;
    }
}
