package org.example.facenack.domain.member.service;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.member.dto.MemberSignupRequest;
import org.example.facenack.domain.member.dto.MemberSignupResponse;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public MemberSignupResponse signup(MemberSignupRequest request) {
        if (memberRepository.existsByLoginId(request.loginId())) {
            throw new CustomException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        if (memberRepository.existsByNickname(request.nickname())) {
            throw new CustomException(ErrorCode.DUPLICATE_NICKNAME);
        }

        Member member = new Member(
                request.loginId(),
                passwordEncoder.encode(request.password()),
                request.nickname()
        );

        try {
            Member savedMember = memberRepository.saveAndFlush(member);
            return new MemberSignupResponse(savedMember.getMemberId());
        } catch (DataIntegrityViolationException exception) {
            ErrorCode duplicateError = findDuplicateError(exception);
            if (duplicateError != null) {
                throw new CustomException(duplicateError);
            }
            throw exception;
        }
    }

    public boolean isLoginIdAvailable(String loginId) {
        return !memberRepository.existsByLoginId(loginId);
    }

    public boolean isNicknameAvailable(String nickname) {
        return !memberRepository.existsByNickname(nickname);
    }

    private ErrorCode findDuplicateError(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation && isUniqueViolation(violation)) {
                if (matchesConstraint(violation, "uk_member_login_id")) {
                    return ErrorCode.DUPLICATE_LOGIN_ID;
                }
                if (matchesConstraint(violation, "uk_member_nickname")) {
                    return ErrorCode.DUPLICATE_NICKNAME;
                }
            }
            cause = cause.getCause();
        }
        return null;
    }

    private boolean isUniqueViolation(ConstraintViolationException violation) {
        SQLException sqlException = violation.getSQLException();
        return (sqlException.getErrorCode() == 1062 && "23000".equals(sqlException.getSQLState()))
                || (sqlException.getErrorCode() == 23505 && "23505".equals(sqlException.getSQLState()));
    }

    private boolean matchesConstraint(ConstraintViolationException violation, String expectedName) {
        String constraintName = violation.getConstraintName();
        if (constraintName == null) {
            return false;
        }

        String normalizedName = constraintName.toLowerCase(Locale.ROOT);
        int descriptionIndex = normalizedName.indexOf(" on ");
        if (descriptionIndex >= 0) {
            normalizedName = normalizedName.substring(0, descriptionIndex);
        }
        normalizedName = normalizedName.replace("\"", "").replace("`", "").trim();
        normalizedName = normalizedName.substring(normalizedName.lastIndexOf('.') + 1);

        return normalizedName.equals(expectedName)
                || (violation.getSQLException().getErrorCode() == 23505
                && normalizedName.matches(expectedName + "_index_[0-9a-f]+"));
    }
}
