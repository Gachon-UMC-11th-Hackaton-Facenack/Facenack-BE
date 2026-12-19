package org.example.facenack.domain.snack.controller;

import org.example.facenack.domain.snack.dto.SnackCollectionResponse;
import org.example.facenack.domain.snack.entity.SnackGrade;
import org.example.facenack.domain.snack.service.SnackCollectionService;
import org.example.facenack.global.security.JwtConfig;
import org.example.facenack.global.security.JwtTokenProvider;
import org.example.facenack.global.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SnackCollectionController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtTokenProvider.class})
@ActiveProfiles("test")
class SnackCollectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private SnackCollectionService snackCollectionService;

    @Test
    void authenticatedRequestReturnsSnackCollectionForJwtMember() throws Exception {
        SnackCollectionResponse response = new SnackCollectionResponse(List.of(
                new SnackCollectionResponse.SnackItem(1L, "꼬깔콘", SnackGrade.NORMAL, true,
                        "https://example.com/generations/10.jpg"),
                new SnackCollectionResponse.SnackItem(2L, "콘칩", SnackGrade.NORMAL, false, null)
        ), 1, 36, 26, 10);
        when(snackCollectionService.getSnackCollection(42L)).thenReturn(response);
        String token = jwtTokenProvider.createAccessToken(42L);

        mockMvc.perform(get("/api/users/me/snack-collections").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.data.snacks.length()").value(2))
                .andExpect(jsonPath("$.data.snacks[0].snackId").value(1))
                .andExpect(jsonPath("$.data.snacks[0].name").value("꼬깔콘"))
                .andExpect(jsonPath("$.data.snacks[0].snackGrade").value("NORMAL"))
                .andExpect(jsonPath("$.data.snacks[0].collected").value(true))
                .andExpect(jsonPath("$.data.snacks[0].resultImageUrl").value("https://example.com/generations/10.jpg"))
                .andExpect(jsonPath("$.data.snacks[1].collected").value(false))
                .andExpect(jsonPath("$.data.snacks[1].resultImageUrl").isEmpty())
                .andExpect(jsonPath("$.data.collectedCount").value(1))
                .andExpect(jsonPath("$.data.totalCount").value(36))
                .andExpect(jsonPath("$.data.normalCount").value(26))
                .andExpect(jsonPath("$.data.rareCount").value(10));

        verify(snackCollectionService).getSnackCollection(42L);
    }

    @Test
    void unauthenticatedRequestReturnsCommon401WithoutCallingService() throws Exception {
        mockMvc.perform(get("/api/users/me/snack-collections"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("COMMON401"));

        verifyNoInteractions(snackCollectionService);
    }
}
