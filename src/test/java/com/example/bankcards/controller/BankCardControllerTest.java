package com.example.bankcards.controller;


import com.example.bankcards.dto.BankCardDTO;
import com.example.bankcards.dto.CreateCardRequest;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.CardType;
import com.example.bankcards.service.BankCardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BankCardController.class)
@AutoConfigureMockMvc(addFilters = false) // Disable security for tests
class BankCardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BankCardService cardService;

    private BankCardDTO cardDTO;
    private CreateCardRequest createCardRequest;

    @BeforeEach
    void setUp() {
        cardDTO = BankCardDTO.builder()
                .id(1L)
                .maskedCardNumber("**** **** **** 1234")
                .cardHolderName("John Doe")
                .expiryDate(LocalDate.now().plusYears(2))
                .status(CardStatus.ACTIVE)
                .balance(BigDecimal.valueOf(10000))
                .cardType(CardType.DEBIT)
                .ownerUsername("testuser")
                .ownerId(2L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        createCardRequest = CreateCardRequest.builder()
                .cardNumber("1234567890123456")
                .cardHolderName("John Doe")
                .expiryDate(LocalDate.now().plusYears(2))
                .cardType(CardType.DEBIT)
                .cvv("123")
                .initialBalance(BigDecimal.valueOf(10000))
                .ownerId(2L)
                .build();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_Success() throws Exception {
        // Given
        when(cardService.createCard(any(CreateCardRequest.class))).thenReturn(cardDTO);

        // When & Then
        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.maskedCardNumber").value("**** **** **** 1234"))
                .andExpect(jsonPath("$.cardHolderName").value("John Doe"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(10000.00))
                .andExpect(jsonPath("$.cardType").value("DEBIT"));

        verify(cardService, times(1)).createCard(any(CreateCardRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_InvalidCardNumber_BadRequest() throws Exception {
        // Given
        createCardRequest.setCardNumber("123"); // Invalid - too short

        // When & Then
        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(cardService, never()).createCard(any(CreateCardRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_NullCardHolderName_BadRequest() throws Exception {
        // Given
        createCardRequest.setCardHolderName(null);

        // When & Then
        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(cardService, never()).createCard(any(CreateCardRequest.class));
    }

    @Test
    @WithMockUser(username = "testuser")
    void getCard_Success() throws Exception {
        // Given
        when(cardService.getCardById(anyLong(), anyString())).thenReturn(cardDTO);

        // When & Then
        mockMvc.perform(get("/api/cards/1"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.maskedCardNumber").value("**** **** **** 1234"));

        verify(cardService, times(1)).getCardById(1L, "testuser");
    }

    @Test
    @WithMockUser(username = "testuser")
    void getMyCards_Success() throws Exception {
        // Given
        List<BankCardDTO> cards = Arrays.asList(cardDTO);
        when(cardService.getMyCards(anyString())).thenReturn(cards);

        // When & Then
        mockMvc.perform(get("/api/cards/my-cards"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].maskedCardNumber").value("**** **** **** 1234"));

        verify(cardService, times(1)).getMyCards("testuser");
    }

    @Test
    @WithMockUser(username = "testuser")
    void getUserCards_WithPagination_Success() throws Exception {
        // Given
        Page<BankCardDTO> page = new PageImpl<>(Arrays.asList(cardDTO), PageRequest.of(0, 10), 1);
        when(cardService.getUserCards(anyLong(), any(), any())).thenReturn(page);

        // When & Then
        mockMvc.perform(get("/api/cards/user/2")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        verify(cardService, times(1)).getUserCards(eq(2L), any(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllCards_Success() throws Exception {
        // Given
        Page<BankCardDTO> page = new PageImpl<>(Arrays.asList(cardDTO), PageRequest.of(0, 10), 1);
        when(cardService.getAllCards(any(), any())).thenReturn(page);

        // When & Then
        mockMvc.perform(get("/api/cards")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(cardService, times(1)).getAllCards(any(), any());
    }

    @Test
    @WithMockUser(username = "testuser")
    void blockCard_Success() throws Exception {
        // Given
        cardDTO.setStatus(CardStatus.BLOCKED);
        cardDTO.setBlockedReason("Lost card");
        when(cardService.blockCard(anyLong(), anyString(), anyString())).thenReturn(cardDTO);

        // When & Then
        mockMvc.perform(put("/api/cards/1/block")
                        .with(csrf())
                        .param("reason", "Lost card"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"))
                .andExpect(jsonPath("$.blockedReason").value("Lost card"));

        verify(cardService, times(1)).blockCard(1L, "Lost card", "testuser");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void activateCard_Success() throws Exception {
        // Given
        when(cardService.activateCard(anyLong())).thenReturn(cardDTO);

        // When & Then
        mockMvc.perform(put("/api/cards/1/activate")
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(cardService, times(1)).activateCard(1L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteCard_Success() throws Exception {
        // Given
        doNothing().when(cardService).deleteCard(anyLong());

        // When & Then
        mockMvc.perform(delete("/api/cards/1")
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isNoContent());

        verify(cardService, times(1)).deleteCard(1L);
    }

    @Test
    @WithMockUser(username = "testuser")
    void getUserCards_WithStatusFilter_Success() throws Exception {
        // Given
        Page<BankCardDTO> page = new PageImpl<>(Arrays.asList(cardDTO), PageRequest.of(0, 10), 1);
        when(cardService.getUserCards(anyLong(), eq(CardStatus.ACTIVE), any())).thenReturn(page);

        // When & Then
        mockMvc.perform(get("/api/cards/user/2")
                        .param("status", "ACTIVE")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"));

        verify(cardService, times(1)).getUserCards(eq(2L), eq(CardStatus.ACTIVE), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_NegativeBalance_BadRequest() throws Exception {
        // Given
        createCardRequest.setInitialBalance(BigDecimal.valueOf(-100));

        // When & Then
        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(cardService, never()).createCard(any(CreateCardRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_PastExpiryDate_BadRequest() throws Exception {
        // Given
        createCardRequest.setExpiryDate(LocalDate.now().minusDays(1));

        // When & Then
        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(cardService, never()).createCard(any(CreateCardRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_InvalidCVV_BadRequest() throws Exception {
        // Given
        createCardRequest.setCvv("12"); // Only 2 digits

        // When & Then
        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(cardService, never()).createCard(any(CreateCardRequest.class));
    }
}