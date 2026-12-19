package org.example.facenack.domain.auth.service;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.auth.dto.MemberLoginRequest;
import org.example.facenack.domain.auth.dto.MemberLoginResponse;
import org.example.facenack.domain.member.dto.MemberMeResponse;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.example.facenack.global.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public MemberLoginResponse login(MemberLoginRequest request) {
        Member member = memberRepository.findByLoginId(request.loginId())
                .orElseThrow(() -> new CustomException(ErrorCode.INVALID_PASSWORD));
        if (!passwordEncoder.matches(request.password(), member.getPassword())) {
            throw new CustomException(ErrorCode.INVALID_PASSWORD);
        }
        return new MemberLoginResponse(member.getMemberId(), member.getNickname(),
                jwtTokenProvider.createAccessToken(member.getMemberId()));
    }

    public MemberMeResponse getMe(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new CustomException(ErrorCode.UNAUTHORIZED));
        return new MemberMeResponse(member.getMemberId(), member.getLoginId(), member.getNickname());
    }
}
