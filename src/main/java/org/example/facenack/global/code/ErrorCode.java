package org.example.facenack.global.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode implements BaseCode {

    // 공통
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "COMMON400", "잘못된 요청입니다."),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "COMMON400_1", "입력값이 올바르지 않습니다."),
    INVALID_TYPE_VALUE(HttpStatus.BAD_REQUEST, "COMMON400_2", "요청 값의 타입이 올바르지 않습니다."),
    MISSING_PARAMETER(HttpStatus.BAD_REQUEST, "COMMON400_3", "필수 요청 파라미터가 누락되었습니다."),
    INVALID_JSON(HttpStatus.BAD_REQUEST, "COMMON400_4", "요청 본문을 읽을 수 없습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "COMMON401", "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "COMMON403", "접근 권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "COMMON404", "요청한 리소스를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "COMMON405", "지원하지 않는 HTTP 메서드입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON500", "서버 내부 오류가 발생했습니다."),

    // 회원
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "MEMBER404", "존재하지 않는 회원입니다."),
    DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "MEMBER409", "이미 사용 중인 아이디입니다."),
    DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "MEMBER409_2", "이미 사용 중인 닉네임입니다."),
    INVALID_PASSWORD(HttpStatus.UNAUTHORIZED, "MEMBER401", "아이디 또는 비밀번호가 일치하지 않습니다."),

    // 과자
    SNACK_NOT_FOUND(HttpStatus.NOT_FOUND, "SNACK404", "존재하지 않는 과자입니다."),

    // 생성 결과
    GENERATION_NOT_FOUND(HttpStatus.NOT_FOUND, "GEN404", "존재하지 않는 생성 결과입니다."),
    GENERATION_FORBIDDEN(HttpStatus.FORBIDDEN, "GEN403", "본인의 생성 결과가 아닙니다."),
    ALREADY_POSTED(HttpStatus.CONFLICT, "GEN409", "이미 게시글로 작성된 생성 결과입니다."),
    FACE_NOT_DETECTED(HttpStatus.BAD_REQUEST, "GEN400", "얼굴을 인식할 수 없습니다."),
    IMAGE_GENERATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "GEN500", "이미지 생성에 실패했습니다."),

    // 게시글
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "POST404", "존재하지 않는 게시글입니다."),
    POST_BLINDED(HttpStatus.NOT_FOUND, "POST404_1", "신고가 많이 들어와 숨겨진 게시물이에요."),
    POST_FORBIDDEN(HttpStatus.FORBIDDEN, "POST403", "게시글에 대한 권한이 없습니다."),

    // 댓글
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "COMMENT404", "존재하지 않는 댓글입니다."),
    COMMENT_FORBIDDEN(HttpStatus.FORBIDDEN, "COMMENT403", "댓글에 대한 권한이 없습니다."),

    // 좋아요
    ALREADY_LIKED(HttpStatus.CONFLICT, "LIKE409", "이미 좋아요를 누른 게시글입니다."),
    LIKE_NOT_FOUND(HttpStatus.NOT_FOUND, "LIKE404", "좋아요를 누르지 않은 게시글입니다."),

    DUPLICATE_REPORT(HttpStatus.CONFLICT, "REPORT409", "이미 신고한 대상입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
