package org.example.facenack.domain.auth.dto;

public record MemberLoginResponse(Long memberId, String nickname, String accessToken) {

    @Override
    public String toString() {
        return "MemberLoginResponse[memberId=%s, nickname=%s, accessToken=[REDACTED]]"
                .formatted(memberId, nickname);
    }
}
