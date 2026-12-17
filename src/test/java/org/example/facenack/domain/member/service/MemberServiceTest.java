package org.example.facenack.domain.member.service;

import org.example.facenack.domain.member.dto.MemberSignupRequest;
import org.example.facenack.domain.member.dto.MemberSignupResponse;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.SQLException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    private PasswordEncoder passwordEncoder;
    private MemberService memberService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        memberService = new MemberService(memberRepository, passwordEncoder);
    }

    @Test
    void signupSavesMemberWithBcryptPassword() {
        MemberSignupRequest request = new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true);
        Member savedMember = mock(Member.class);
        when(savedMember.getMemberId()).thenReturn(1L);
        when(memberRepository.saveAndFlush(any(Member.class))).thenReturn(savedMember);

        MemberSignupResponse response = memberService.signup(request);

        ArgumentCaptor<Member> memberCaptor = ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).saveAndFlush(memberCaptor.capture());
        Member member = memberCaptor.getValue();
        assertThat(response.memberId()).isEqualTo(1L);
        assertThat(member.getLoginId()).isEqualTo(request.loginId());
        assertThat(member.getNickname()).isEqualTo(request.nickname());
        assertThat(member.getPassword()).isNotEqualTo(request.password()).hasSize(60).startsWith("$2");
        assertThat(passwordEncoder.matches(request.password(), member.getPassword())).isTrue();
        assertThat(passwordEncoder.matches("differentPassword!", member.getPassword())).isFalse();
    }

    @Test
    void signupRejectsExistingLoginIdBeforeSaving() {
        when(memberRepository.existsByLoginId("facenack01")).thenReturn(true);

        assertThatThrownBy(() -> memberService.signup(
                new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true)))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getBaseCode()).isEqualTo(ErrorCode.DUPLICATE_LOGIN_ID));

        verify(memberRepository, never()).saveAndFlush(any(Member.class));
        verify(memberRepository, never()).existsByNickname(anyString());
    }

    @Test
    void signupRejectsExistingNicknameBeforeSaving() {
        when(memberRepository.existsByNickname("에코")).thenReturn(true);

        assertThatThrownBy(() -> memberService.signup(
                new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true)))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getBaseCode()).isEqualTo(ErrorCode.DUPLICATE_NICKNAME));

        verify(memberRepository, never()).saveAndFlush(any(Member.class));
    }

    @ParameterizedTest
    @MethodSource("passwordsAtByteLimit")
    void signupHashesPasswordsAtBcryptByteLimit(String password) {
        Member savedMember = mock(Member.class);
        when(savedMember.getMemberId()).thenReturn(1L);
        when(memberRepository.saveAndFlush(any(Member.class))).thenReturn(savedMember);

        memberService.signup(new MemberSignupRequest("facenack01", password, password, "에코", true, true, true, true));

        ArgumentCaptor<Member> memberCaptor = ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).saveAndFlush(memberCaptor.capture());
        assertThat(passwordEncoder.matches(password, memberCaptor.getValue().getPassword())).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"uk_member_login_id", "member.uk_member_login_id", "UK_MEMBER_LOGIN_ID"})
    void signupTranslatesLoginIdUniqueViolationAfterPrecheck(String constraintName) {
        ConstraintViolationException constraintViolation = new ConstraintViolationException(
                "Duplicate login ID", new SQLException("Duplicate entry", "23000", 1062), constraintName);
        when(memberRepository.saveAndFlush(any(Member.class)))
                .thenThrow(new DataIntegrityViolationException("Insert failed", constraintViolation));

        assertThatThrownBy(() -> memberService.signup(
                new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true)))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getBaseCode()).isEqualTo(ErrorCode.DUPLICATE_LOGIN_ID));
    }

    @ParameterizedTest
    @ValueSource(strings = {"uk_member_nickname", "member.uk_member_nickname", "UK_MEMBER_NICKNAME",
            "facenack.member.uk_member_nickname", "`member`.`uk_member_nickname`"})
    void signupTranslatesNicknameUniqueViolationAfterPrecheck(String constraintName) {
        ConstraintViolationException constraintViolation = new ConstraintViolationException(
                "Duplicate nickname", new SQLException("Duplicate entry", "23000", 1062), constraintName);
        when(memberRepository.saveAndFlush(any(Member.class)))
                .thenThrow(new DataIntegrityViolationException("Insert failed", constraintViolation));

        assertThatThrownBy(() -> memberService.signup(
                new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true)))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getBaseCode()).isEqualTo(ErrorCode.DUPLICATE_NICKNAME));
    }

    @ParameterizedTest
    @MethodSource("h2UniqueConstraints")
    void signupDistinguishesH2UniqueConstraints(String constraintName, ErrorCode expectedError) {
        ConstraintViolationException constraintViolation = new ConstraintViolationException(
                "Unique index violation", new SQLException("Unique index violation", "23505", 23505), constraintName);
        when(memberRepository.saveAndFlush(any(Member.class)))
                .thenThrow(new DataIntegrityViolationException("Insert failed", constraintViolation));

        assertThatThrownBy(() -> memberService.signup(
                new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true)))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getBaseCode()).isEqualTo(expectedError));
    }

    @ParameterizedTest
    @MethodSource("unrelatedConstraintViolations")
    void signupDoesNotTranslateUnrelatedDatabaseErrors(String constraintName, String sqlState, int errorCode) {
        ConstraintViolationException constraintViolation = new ConstraintViolationException(
                "uk_member_nickname in unrelated error", new SQLException("Database error", sqlState, errorCode),
                constraintName);
        DataIntegrityViolationException failure = new DataIntegrityViolationException("Insert failed", constraintViolation);
        when(memberRepository.saveAndFlush(any(Member.class))).thenThrow(failure);

        assertThatThrownBy(() -> memberService.signup(
                new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true))).isSameAs(failure);
    }

    @Test
    void signupDoesNotTranslateUnrelatedUniqueViolation() {
        ConstraintViolationException constraintViolation = new ConstraintViolationException(
                "Other constraint", new SQLException("Duplicate entry", "23000", 1062), "another_constraint");
        DataIntegrityViolationException failure = new DataIntegrityViolationException("Insert failed", constraintViolation);
        when(memberRepository.saveAndFlush(any(Member.class))).thenThrow(failure);

        assertThatThrownBy(() -> memberService.signup(
                new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true))).isSameAs(failure);
    }

    @Test
    void signupDoesNotTranslateUnknownIntegrityViolation() {
        DataIntegrityViolationException failure = new DataIntegrityViolationException("Unknown integrity violation");
        when(memberRepository.saveAndFlush(any(Member.class))).thenThrow(failure);

        assertThatThrownBy(() -> memberService.signup(
                new MemberSignupRequest("facenack01", "password123!", "password123!", "에코", true, true, true, true))).isSameAs(failure);
    }

    @Test
    void loginIdIsAvailableWhenItDoesNotExist() {
        assertThat(memberService.isLoginIdAvailable("available01")).isTrue();
        verify(memberRepository).existsByLoginId("available01");
    }

    @Test
    void loginIdIsUnavailableWhenItExists() {
        when(memberRepository.existsByLoginId("facenack01")).thenReturn(true);

        assertThat(memberService.isLoginIdAvailable("facenack01")).isFalse();
    }

    private static Stream<String> passwordsAtByteLimit() {
        return Stream.of("a".repeat(72), "가".repeat(24), "😀".repeat(18), "a".repeat(68) + "😀");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void checkNicknameReturnsOppositeOfExistence(boolean exists) {
        when(memberRepository.existsByNickname("과자왕")).thenReturn(exists);

        assertThat(memberService.isNicknameAvailable("과자왕")).isEqualTo(!exists);
        verify(memberRepository).existsByNickname("과자왕");
    }

    private static Stream<Arguments> h2UniqueConstraints() {
        return Stream.of(
                Arguments.of("PUBLIC.UK_MEMBER_LOGIN_ID_INDEX_8", ErrorCode.DUPLICATE_LOGIN_ID),
                Arguments.of("PUBLIC.UK_MEMBER_LOGIN_ID_INDEX_A ON PUBLIC.MEMBER(LOGIN_ID NULLS FIRST)",
                        ErrorCode.DUPLICATE_LOGIN_ID),
                Arguments.of("PUBLIC.UK_MEMBER_NICKNAME_INDEX_8", ErrorCode.DUPLICATE_NICKNAME),
                Arguments.of("PUBLIC.UK_MEMBER_NICKNAME_INDEX_8C ON PUBLIC.MEMBER(NICKNAME NULLS FIRST) "
                        + "VALUES ( /* 1 */ '에코' )", ErrorCode.DUPLICATE_NICKNAME),
                Arguments.of("\"PUBLIC\".\"UK_MEMBER_NICKNAME_INDEX_A\"", ErrorCode.DUPLICATE_NICKNAME),
                Arguments.of("PUBLIC.UK_MEMBER_NICKNAME", ErrorCode.DUPLICATE_NICKNAME)
        );
    }

    private static Stream<Arguments> unrelatedConstraintViolations() {
        return Stream.of(
                Arguments.of("member.uk_member_nickname_backup", "23000", 1062),
                Arguments.of("member.uk_member_nickname_index_8", "23000", 1062),
                Arguments.of("PUBLIC.ANOTHER_INDEX_8 ON PUBLIC.MEMBER(NICKNAME NULLS FIRST) "
                        + "VALUES ( /* 1 */ 'uk_member_nickname' )", "23505", 23505),
                Arguments.of("PUBLIC.UK_MEMBER_NICKNAME_INDEX_8_BACKUP", "23505", 23505),
                Arguments.of("uk_member_nickname", "23000", 1048),
                Arguments.of("uk_member_login_id", "23000", 1452),
                Arguments.of("uk_member_nickname", "23502", 23502),
                Arguments.of(null, "23000", 1062)
        );
    }
}
