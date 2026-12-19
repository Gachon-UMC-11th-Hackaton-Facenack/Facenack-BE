package org.example.facenack.global.security;

import java.security.Principal;

public record AuthenticatedMember(Long memberId) implements Principal {

    @Override
    public String getName() {
        return memberId.toString();
    }
}
