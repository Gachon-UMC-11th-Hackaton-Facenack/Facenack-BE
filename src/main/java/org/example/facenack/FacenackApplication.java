package org.example.facenack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class FacenackApplication {

    public static void main(String[] args) {
        // createdAt·updatedAt 은 @CreatedDate 가 LocalDateTime.now() 로 채우므로 JVM 기본
        // 타임존을 따른다. 실행 환경의 기본값에 끌려가지 않도록 컨텍스트가 뜨기 전에 고정한다.
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));
        SpringApplication.run(FacenackApplication.class, args);
    }

}
