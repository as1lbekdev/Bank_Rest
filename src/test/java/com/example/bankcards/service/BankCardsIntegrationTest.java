package com.example.bankcards.service;



import com.example.bankcards.dto.*;
import com.example.bankcards.entity.CardType;
import com.example.bankcards.entity.Role;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BankCardsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static String adminToken;
    private static String userToken;
    private static Long createdCardId;
    private static String referenceNumber;

    @Test
    @Order(1)
    void testCompleteFlow_RegisterAndLogin() throws Exception {
        // 1. Register new user
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username("integrationuser")
                .email("integration@test.com")
                .password("test123")
                .firstName("Integration")
                .lastName("Test")
                .phoneNumber("+998901111111")
                .build();

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.username").value("integrationuser"))
                .andReturn();

        String registerResponse = registerResult.getResponse().getContentAsString();
        AuthenticationResponse authResponse = objectMapper.readValue(registerResponse, AuthenticationResponse.class);
        userToken = authResponse.getToken();


        AuthenticationRequest loginRequest = AuthenticationRequest.builder()
                .username("admin")
                .password("admin123")
                .build();

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andReturn();

        String loginResponse = loginResult.getResponse().getContentAsString();
        authResponse = objectMapper.readValue(loginResponse, AuthenticationResponse.class);
        adminToken = authResponse.getToken();
    }

    @Test
    @Order(2)
    void testCreateCard_AsAdmin() throws Exception {
        CreateCardRequest createCardRequest = CreateCardRequest.builder()
                .cardNumber("4111111111111111")
                .cardHolderName("Integration Test")
                .expiryDate(LocalDate.now().plusYears(2))
                .cardType(CardType.DEBIT)
                .cvv("123")
                .initialBalance(BigDecimal.valueOf(5000))
                .ownerId(2L) // user ID
                .build();

        MvcResult result = mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.maskedCardNumber").exists())
                .andExpect(jsonPath("$.balance").value(5000.00))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        BankCardDTO cardDTO = objectMapper.readValue(response, BankCardDTO.class);
        createdCardId = cardDTO.getId();
    }

    @Test
    @Order(3)
    void testGetMyCards_AsUser() throws Exception {
        mockMvc.perform(get("/api/cards/my-cards")
                        .header("Authorization", "Bearer " + userToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @Order(4)
    void testCreateSecondCard_ForTransfer() throws Exception {
        CreateCardRequest createCardRequest = CreateCardRequest.builder()
                .cardNumber("5555555555554444")
                .cardHolderName("Integration Test 2")
                .expiryDate(LocalDate.now().plusYears(2))
                .cardType(CardType.DEBIT)
                .cvv("456")
                .initialBalance(BigDecimal.valueOf(1000))
                .ownerId(2L)
                .build();

        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isCreated());
    }

    @Test
    @Order(5)
    void testTransfer_BetweenCards() throws Exception {
        TransferRequest transferRequest = TransferRequest.builder()
                .fromCardId(createdCardId)
                .toCardId(createdCardId + 1) // Second card
                .amount(BigDecimal.valueOf(500))
                .description("Integration test transfer")
                .build();

        MvcResult result = mockMvc.perform(post("/api/transactions/transfer")
                        .with(csrf())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(500.00))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.referenceNumber").exists())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        TransactionDTO transactionDTO = objectMapper.readValue(response, TransactionDTO.class);
        referenceNumber = transactionDTO.getReferenceNumber();
    }

    @Test
    @Order(6)
    void testGetTransactionByReference() throws Exception {
        mockMvc.perform(get("/api/transactions/reference/" + referenceNumber)
                        .header("Authorization", "Bearer " + userToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceNumber").value(referenceNumber))
                .andExpect(jsonPath("$.amount").value(500.00));
    }

    @Test
    @Order(7)
    void testGetMyTransactions() throws Exception {
        mockMvc.perform(get("/api/transactions/my-transactions")
                        .param("page", "0")
                        .param("size", "10")
                        .header("Authorization", "Bearer " + userToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @Order(8)
    void testBlockCard_AsUser() throws Exception {
        mockMvc.perform(put("/api/cards/" + createdCardId + "/block")
                        .with(csrf())
                        .param("reason", "Lost card")
                        .header("Authorization", "Bearer " + userToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"))
                .andExpect(jsonPath("$.blockedReason").value("Lost card"));
    }

    @Test
    @Order(9)
    void testActivateCard_AsAdmin() throws Exception {
        mockMvc.perform(put("/api/cards/" + createdCardId + "/activate")
                        .with(csrf())
                        .header("Authorization", "Bearer " + adminToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @Order(10)
    void testGetAllUsers_AsAdmin() throws Exception {
        mockMvc.perform(get("/api/users")
                        .param("page", "0")
                        .param("size", "10")
                        .header("Authorization", "Bearer " + adminToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @Order(11)
    void testRefreshToken() throws Exception {
        // First login to get refresh token
        AuthenticationRequest loginRequest = AuthenticationRequest.builder()
                .username("admin")
                .password("admin123")
                .build();

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andReturn();

        String loginResponse = loginResult.getResponse().getContentAsString();
        AuthenticationResponse authResponse = objectMapper.readValue(loginResponse, AuthenticationResponse.class);
        String refreshToken = authResponse.getRefreshToken();

        // Now refresh
        mockMvc.perform(post("/api/auth/refresh")
                        .with(csrf())
                        .param("refreshToken", refreshToken))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.refreshToken").exists());
    }

    @Test
    @Order(12)
    void testUnauthorizedAccess_WithoutToken() throws Exception {
        mockMvc.perform(get("/api/cards/my-cards"))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(13)
    void testForbiddenAccess_UserTryingAdminEndpoint() throws Exception {
        CreateCardRequest createCardRequest = CreateCardRequest.builder()
                .cardNumber("3782822463100005")
                .cardHolderName("Should Fail")
                .expiryDate(LocalDate.now().plusYears(2))
                .cardType(CardType.DEBIT)
                .cvv("789")
                .initialBalance(BigDecimal.valueOf(1000))
                .ownerId(2L)
                .build();

        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(14)
    void testInvalidCardNumber_Validation() throws Exception {
        CreateCardRequest createCardRequest = CreateCardRequest.builder()
                .cardNumber("123") // Invalid - too short
                .cardHolderName("Test")
                .expiryDate(LocalDate.now().plusYears(2))
                .cardType(CardType.DEBIT)
                .cvv("123")
                .initialBalance(BigDecimal.valueOf(1000))
                .ownerId(2L)
                .build();

        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCardRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }

    @Test
    @Order(15)
    void testTransfer_InsufficientBalance() throws Exception {
        TransferRequest transferRequest = TransferRequest.builder()
                .fromCardId(createdCardId)
                .toCardId(createdCardId + 1)
                .amount(BigDecimal.valueOf(999999)) // More than balance
                .description("Should fail")
                .build();

        mockMvc.perform(post("/api/transactions/transfer")
                        .with(csrf())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }
}