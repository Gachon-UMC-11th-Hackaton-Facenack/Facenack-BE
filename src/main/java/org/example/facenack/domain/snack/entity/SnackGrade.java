package org.example.facenack.domain.snack.entity;

/** 과자 등급. DB 에는 이름 그대로(VARCHAR 20) 저장한다. */
public enum SnackGrade {
    /** 일반 */
    NORMAL,
    /** 레어 */
    RARE,
    /** 꽝 (봉지 속 질소) */
    BLANK
}
