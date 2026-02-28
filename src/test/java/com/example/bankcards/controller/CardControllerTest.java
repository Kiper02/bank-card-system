package com.example.bankcards.controller;

import com.example.bankcards.dto.*;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.CardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CardControllerTest {

    private MockMvc mockMvc;

    @Mock
    private CardService cardService;

    @InjectMocks
    private CardController cardController;

    private ObjectMapper objectMapper;
    private User user;
    private User admin;
    private UUID userId;
    private UUID adminId;
    private UUID cardId;
    private CardCreateDTO cardCreateDTO;
    private CardResponseDTO cardResponseDTO;
    private CardUpdateDTO cardUpdateDTO;
    private TransferRequestDTO transferRequestDTO;
    private CardsQueryDTO cardsQueryDTO;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(cardController).build();
        objectMapper = new ObjectMapper();

        userId = UUID.randomUUID();
        adminId = UUID.randomUUID();
        cardId = UUID.randomUUID();

        user = new User();
        user.setId(userId);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setRole(Role.ROLE_USER);

        admin = new User();
        admin.setId(adminId);
        admin.setUsername("admin");
        admin.setEmail("admin@example.com");
        admin.setRole(Role.ROLE_ADMIN);

        cardCreateDTO = new CardCreateDTO();
        cardCreateDTO.setCardHolder("John Doe");
        cardCreateDTO.setCardNumber("1234567890123456");
        cardCreateDTO.setExpiryDate("12/25");
        cardCreateDTO.setInitialBalance(new BigDecimal("1000.00"));

        cardResponseDTO = new CardResponseDTO();
        cardResponseDTO.setId(cardId);
        cardResponseDTO.setCardNumber("**** **** **** 3456");
        cardResponseDTO.setCardHolder("John Doe");
        cardResponseDTO.setExpiryDate(LocalDate.of(2025, 12, 31));
        cardResponseDTO.setStatus(CardStatus.ACTIVE);
        cardResponseDTO.setBalance(new BigDecimal("1000.00"));
        cardResponseDTO.setOwnerId(userId);
        cardResponseDTO.setOwnerEmail("test@example.com");
        cardResponseDTO.setIsRequestBlock(false);
        cardResponseDTO.setCreatedAt(LocalDateTime.now());

        cardUpdateDTO = new CardUpdateDTO();
        cardUpdateDTO.setCardId(cardId);
        cardUpdateDTO.setCardHolder("Jane Doe");
        cardUpdateDTO.setCardNumber("9876543210987654");
        cardUpdateDTO.setExpiryDate("11/26");
        cardUpdateDTO.setBalance(new BigDecimal("2000.00"));
        cardUpdateDTO.setStatus(CardStatus.BLOCKED);
        cardUpdateDTO.setIsRequestBlock(true);

        transferRequestDTO = new TransferRequestDTO();
        transferRequestDTO.setFromCardId(UUID.randomUUID());
        transferRequestDTO.setToCardId(UUID.randomUUID());
        transferRequestDTO.setAmount(new BigDecimal("500.00"));
    }

    @Test
    void createCard_ShouldReturnCreatedCard() throws Exception {
        when(cardService.create(any(CardCreateDTO.class), eq(userId))).thenReturn(cardResponseDTO);

        mockMvc.perform(post("/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardCreateDTO))
                        .principal(() -> userId.toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(cardId.toString()))
                .andExpect(jsonPath("$.cardHolder").value(cardResponseDTO.getCardHolder()))
                .andExpect(jsonPath("$.cardNumber").value(cardResponseDTO.getCardNumber()))
                .andExpect(jsonPath("$.status").value(cardResponseDTO.getStatus().toString()))
                .andExpect(jsonPath("$.balance").value(cardResponseDTO.getBalance().intValue()))
                .andExpect(jsonPath("$.ownerId").value(userId.toString()))
                .andExpect(jsonPath("$.isRequestBlock").value(false));

        verify(cardService).create(any(CardCreateDTO.class), eq(userId));
    }

    @Test
    void updateCard_AsOwner_ShouldReturnUpdatedCard() throws Exception {
        when(cardService.update(any(CardUpdateDTO.class), any(User.class))).thenReturn(cardResponseDTO);

        mockMvc.perform(put("/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardUpdateDTO))
                        .principal(() -> userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cardId.toString()))
                .andExpect(jsonPath("$.cardHolder").value(cardResponseDTO.getCardHolder()))
                .andExpect(jsonPath("$.status").value(cardResponseDTO.getStatus().toString()));

        verify(cardService).update(any(CardUpdateDTO.class), any(User.class));
    }

    @Test
    void deleteCard_AsAdmin_ShouldReturnNoContent() throws Exception {
        doNothing().when(cardService).deleteCard(eq(cardId), any(User.class));

        mockMvc.perform(delete("/cards/{id}", cardId)
                        .principal(() -> adminId.toString()))
                .andExpect(status().isNoContent());

        verify(cardService).deleteCard(eq(cardId), any(User.class));
    }

    @Test
    void findMyCards_ShouldReturnPaginatedCards() throws Exception {
        PaginationMetaDTO meta = PaginationMetaDTO.of(1, 10, 1L);
        PaginatedResponseDTO<CardResponseDTO> response = PaginatedResponseDTO.of(
                List.of(cardResponseDTO), meta
        );

        when(cardService.findAll(any(CardsQueryDTO.class))).thenReturn(response);

        mockMvc.perform(get("/cards/my")
                        .param("page", "1")
                        .param("limit", "10")
                        .param("status", "ACTIVE")
                        .principal(() -> userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(cardId.toString()))
                .andExpect(jsonPath("$.meta.page").value(1));

        verify(cardService).findAll(any(CardsQueryDTO.class));
    }

    @Test
    void transfer_ShouldReturnSuccessResponse() throws Exception {
        when(cardService.transfer(any(TransferRequestDTO.class), any(User.class))).thenReturn(true);

        mockMvc.perform(post("/cards/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequestDTO))
                        .principal(() -> userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Transfer completed successfully"))
                .andExpect(jsonPath("$.timestamp").exists());

        verify(cardService).transfer(any(TransferRequestDTO.class), any(User.class));
    }

    @Test
    void findById_ShouldReturnCard() throws Exception {
        when(cardService.findById(eq(cardId), any(User.class))).thenReturn(cardResponseDTO);

        mockMvc.perform(get("/cards/{id}", cardId)
                        .principal(() -> userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cardId.toString()))
                .andExpect(jsonPath("$.cardHolder").value(cardResponseDTO.getCardHolder()));

        verify(cardService).findById(eq(cardId), any(User.class));
    }
}