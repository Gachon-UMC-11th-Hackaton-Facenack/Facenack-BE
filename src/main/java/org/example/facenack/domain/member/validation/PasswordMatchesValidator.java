package org.example.facenack.domain.member.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.example.facenack.domain.member.dto.MemberSignupRequest;

public class PasswordMatchesValidator implements ConstraintValidator<PasswordMatches, MemberSignupRequest> {

    @Override
    public boolean isValid(MemberSignupRequest request, ConstraintValidatorContext context) {
        if (request == null || request.password() == null || request.passwordConfirm() == null
                || request.passwordConfirm().isBlank() || request.password().equals(request.passwordConfirm())) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("passwordConfirm")
                .addConstraintViolation();
        return false;
    }
}
