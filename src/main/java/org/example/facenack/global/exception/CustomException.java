package org.example.facenack.global.exception;

import lombok.Getter;
import org.example.facenack.global.code.BaseCode;

@Getter
public class CustomException extends RuntimeException {

    private final BaseCode baseCode;

    public CustomException(BaseCode baseCode) {
        super(baseCode.getMessage());
        this.baseCode = baseCode;
    }
}
