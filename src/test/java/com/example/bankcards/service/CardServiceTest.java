package com.example.bankcards.service;

import com.example.bankcards.dto.*;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.*;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.EncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EncryptionService encryptionService;

    @InjectMocks
    private CardService cardService;

    @Captor
    private ArgumentCaptor<Card> cardCaptor;

    private UUID userId;
    private UUID cardId;
    private UUID fromCardId;
    private UUID toCardId;
    private User user;
    private User admin;
    private User otherUser;
    private Card card;
    private Card fromCard;
    private Card toCard;
    private CardCreateDTO cardCreateDTO;
    private CardUpdateDTO cardUpdateDTO;
    private TransferRequestDTO transferRequestDTO;
    private CardsQueryDTO cardsQueryDTO;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        cardId = UUID.randomUUID();
        fromCardId = UUID.randomUUID();
        toCardId = UUID.randomUUID();

        user = new User();
        user.setId(userId);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setRole(Role.ROLE_USER);

        admin = new User();
        admin.setId(UUID.randomUUID());
        admin.setUsername("admin");
        admin.setEmail("admin@example.com");
        admin.setRole(Role.ROLE_ADMIN);

        otherUser = new User();
        otherUser.setId(UUID.randomUUID());
        otherUser.setUsername("other");
        otherUser.setEmail("other@example.com");
        otherUser.setRole(Role.ROLE_USER);

        card = new Card();
        card.setId(cardId);
        card.setCardNumber("encrypted-1234567890123456");
        card.setCardHolder("John Doe");
        card.setExpiryDate(LocalDate.of(2025, 12, 31));
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(new BigDecimal("1000.00"));
        card.setOwner(user);
        card.setIsRequestBlock(false);
        card.setCreatedAt(LocalDateTime.now());

        fromCard = new Card();
        fromCard.setId(fromCardId);
        fromCard.setCardNumber("encrypted-from-card");
        fromCard.setCardHolder("John Doe");
        fromCard.setExpiryDate(LocalDate.of(2025, 12, 31));
        fromCard.setStatus(CardStatus.ACTIVE);
        fromCard.setBalance(new BigDecimal("1000.00"));
        fromCard.setOwner(user);
        fromCard.setIsRequestBlock(false);

        toCard = new Card();
        toCard.setId(toCardId);
        toCard.setCardNumber("encrypted-to-card");
        toCard.setCardHolder("John Doe");
        toCard.setExpiryDate(LocalDate.of(2025, 12, 31));
        toCard.setStatus(CardStatus.ACTIVE);
        toCard.setBalance(new BigDecimal("500.00"));
        toCard.setOwner(user);
        toCard.setIsRequestBlock(false);

        cardCreateDTO = new CardCreateDTO();
        cardCreateDTO.setCardHolder("John Doe");
        cardCreateDTO.setCardNumber("1234567890123456");
        cardCreateDTO.setExpiryDate("12/25");
        cardCreateDTO.setInitialBalance(new BigDecimal("1000.00"));

        cardUpdateDTO = new CardUpdateDTO();
        cardUpdateDTO.setCardId(cardId);
        cardUpdateDTO.setCardHolder("Jane Doe");
        cardUpdateDTO.setCardNumber("9876543210987654");
        cardUpdateDTO.setExpiryDate("11/26");
        cardUpdateDTO.setBalance(new BigDecimal("2000.00"));
        cardUpdateDTO.setStatus(CardStatus.BLOCKED);
        cardUpdateDTO.setIsRequestBlock(true);

        transferRequestDTO = new TransferRequestDTO();
        transferRequestDTO.setFromCardId(fromCardId);
        transferRequestDTO.setToCardId(toCardId);
        transferRequestDTO.setAmount(new BigDecimal("500.00"));
    }

    @Test
    void create_ShouldCreateNewCard() {
        when(encryptionService.encrypt(anyString())).thenReturn("encrypted-1234567890123456");
        when(cardRepository.existsByCardNumber("encrypted-1234567890123456")).thenReturn(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(cardRepository.save(any(Card.class))).thenReturn(card);
        when(encryptionService.decrypt(anyString())).thenReturn("1234567890123456");
        when(encryptionService.maskCardNumber(anyString())).thenReturn("**** **** **** 3456");

        CardResponseDTO result = cardService.create(cardCreateDTO, userId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(cardId);
        assertThat(result.getCardHolder()).isEqualTo("John Doe");
        assertThat(result.getCardNumber()).isEqualTo("**** **** **** 3456");
        assertThat(result.getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(result.getBalance()).isEqualTo(new BigDecimal("1000.00"));
        assertThat(result.getIsRequestBlock()).isFalse();
        assertThat(result.getOwnerId()).isEqualTo(userId);

        verify(encryptionService).encrypt("1234567890123456");
        verify(cardRepository).existsByCardNumber("encrypted-1234567890123456");
        verify(userRepository).findById(userId);
        verify(cardRepository).save(any(Card.class));
    }

    @Test
    void create_WhenCardNumberExists_ShouldThrowConflictException() {
        when(encryptionService.encrypt(anyString())).thenReturn("encrypted-1234567890123456");
        when(cardRepository.existsByCardNumber("encrypted-1234567890123456")).thenReturn(true);

        assertThatThrownBy(() -> cardService.create(cardCreateDTO, userId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Card with this number already exists");

        verify(encryptionService).encrypt("1234567890123456");
        verify(cardRepository).existsByCardNumber("encrypted-1234567890123456");
        verify(userRepository, never()).findById(any());
        verify(cardRepository, never()).save(any());
    }

    @Test
    void create_WhenUserNotFound_ShouldThrowNotFoundException() {
        when(encryptionService.encrypt(anyString())).thenReturn("encrypted-1234567890123456");
        when(cardRepository.existsByCardNumber("encrypted-1234567890123456")).thenReturn(false);
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.create(cardCreateDTO, userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("User not found");

        verify(encryptionService).encrypt("1234567890123456");
        verify(cardRepository).existsByCardNumber("encrypted-1234567890123456");
        verify(userRepository).findById(userId);
        verify(cardRepository, never()).save(any());
    }

    @Test
    void create_WithNullInitialBalance_ShouldSetZeroBalance() {
        cardCreateDTO.setInitialBalance(null);

        when(encryptionService.encrypt(anyString())).thenReturn("encrypted-1234567890123456");
        when(cardRepository.existsByCardNumber("encrypted-1234567890123456")).thenReturn(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(cardRepository.save(any(Card.class))).thenReturn(card);
        when(encryptionService.decrypt(anyString())).thenReturn("1234567890123456");
        when(encryptionService.maskCardNumber(anyString())).thenReturn("**** **** **** 3456");

        CardResponseDTO result = cardService.create(cardCreateDTO, userId);

        assertThat(result).isNotNull();
        verify(cardRepository).save(argThat(savedCard ->
                savedCard.getBalance().compareTo(BigDecimal.ZERO) == 0
        ));
    }

    @Test
    void update_AsOwner_ShouldUpdateCard() {
        CardUpdateDTO updateDTO = new CardUpdateDTO();
        updateDTO.setCardId(cardId);
        updateDTO.setCardHolder("Jane Doe");
        updateDTO.setExpiryDate("11/26");
        updateDTO.setIsRequestBlock(true);

        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenReturn(card);
        when(encryptionService.decrypt(anyString())).thenReturn("1234567890123456");
        when(encryptionService.maskCardNumber(anyString())).thenReturn("**** **** **** 3456");

        CardResponseDTO result = cardService.update(updateDTO, user);

        assertThat(result).isNotNull();
        assertThat(card.getCardHolder()).isEqualTo("Jane Doe");
        assertThat(card.getIsRequestBlock()).isTrue();

        verify(cardRepository).findById(cardId);
        verify(cardRepository).save(any(Card.class));
    }

    @Test
    void update_WhenCardNotFound_ShouldThrowNotFoundException() {
        when(cardRepository.findById(cardId)).thenReturn(Optional.empty());

        CardUpdateDTO updateDTO = new CardUpdateDTO();
        updateDTO.setCardId(cardId);

        assertThatThrownBy(() -> cardService.update(updateDTO, user))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Card not found");

        verify(cardRepository).findById(cardId);
        verify(cardRepository, never()).save(any());
    }

    @Test
    void update_WhenNotOwnerAndNotAdmin_ShouldThrowForbiddenException() {
        CardUpdateDTO updateDTO = new CardUpdateDTO();
        updateDTO.setCardId(cardId);
        updateDTO.setCardHolder("Jane Doe");

        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.update(updateDTO, otherUser))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("You don't have permission to update this card");

        verify(cardRepository).findById(cardId);
        verify(cardRepository, never()).save(any());
    }

    @Test
    void update_AsAdmin_ShouldUpdateAllFields() {
        when(encryptionService.encrypt(anyString())).thenReturn("new-encrypted-number");
        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(cardRepository.existsByCardNumber("new-encrypted-number")).thenReturn(false);
        when(cardRepository.save(any(Card.class))).thenReturn(card);
        when(encryptionService.decrypt(anyString())).thenReturn("9876543210987654");
        when(encryptionService.maskCardNumber(anyString())).thenReturn("**** **** **** 7654");

        CardResponseDTO result = cardService.update(cardUpdateDTO, admin);

        assertThat(result).isNotNull();
        assertThat(card.getBalance()).isEqualTo(new BigDecimal("2000.00"));
        assertThat(card.getStatus()).isEqualTo(CardStatus.BLOCKED);

        verify(cardRepository).findById(cardId);
        verify(cardRepository).save(any(Card.class));
    }

    @Test
    void update_WhenCardNumberExists_ShouldThrowConflictException() {
        CardUpdateDTO updateDTO = new CardUpdateDTO();
        updateDTO.setCardId(cardId);
        updateDTO.setCardNumber("9876543210987654");
        updateDTO.setBalance(null);
        updateDTO.setStatus(null);

        when(encryptionService.encrypt(anyString())).thenReturn("new-encrypted-number");
        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(cardRepository.existsByCardNumber("new-encrypted-number")).thenReturn(true);

        assertThatThrownBy(() -> cardService.update(updateDTO, user))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Card with this number already exists");

        verify(encryptionService).encrypt("9876543210987654");
        verify(cardRepository).findById(cardId);
        verify(cardRepository).existsByCardNumber("new-encrypted-number");
        verify(cardRepository, never()).save(any());
    }

    @Test
    void transfer_ShouldTransferAmount() {
        when(cardRepository.findById(fromCardId)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(toCardId)).thenReturn(Optional.of(toCard));
        when(cardRepository.save(any(Card.class))).thenReturn(fromCard, toCard);

        Boolean result = cardService.transfer(transferRequestDTO, user);

        assertThat(result).isTrue();
        assertThat(fromCard.getBalance()).isEqualTo(new BigDecimal("500.00"));
        assertThat(toCard.getBalance()).isEqualTo(new BigDecimal("1000.00"));

        verify(cardRepository, times(2)).save(any(Card.class));
    }

    @Test
    void transfer_WhenAmountIsZero_ShouldThrowBadRequestException() {
        transferRequestDTO.setAmount(BigDecimal.ZERO);

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Transfer amount must be positive");

        verify(cardRepository, never()).findById(any());
    }

    @Test
    void transfer_WhenAmountIsNegative_ShouldThrowBadRequestException() {
        transferRequestDTO.setAmount(new BigDecimal("-100.00"));

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Transfer amount must be positive");

        verify(cardRepository, never()).findById(any());
    }

    @Test
    void transfer_WhenFromCardNotFound_ShouldThrowNotFoundException() {
        when(cardRepository.findById(fromCardId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Source card not found");

        verify(cardRepository).findById(fromCardId);
        verify(cardRepository, never()).findById(toCardId);
    }

    @Test
    void transfer_WhenToCardNotFound_ShouldThrowNotFoundException() {
        when(cardRepository.findById(fromCardId)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(toCardId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Destination card not found");

        verify(cardRepository).findById(fromCardId);
        verify(cardRepository).findById(toCardId);
    }

    @Test
    void transfer_WhenCardsBelongToDifferentUsers_ShouldThrowForbiddenException() {
        User otherUser = new User();
        otherUser.setId(UUID.randomUUID());
        toCard.setOwner(otherUser);

        when(cardRepository.findById(fromCardId)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(toCardId)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("You can only transfer between your own cards");

        verify(cardRepository, never()).save(any());
    }

    @Test
    void transfer_WhenFromCardNotActive_ShouldThrowBadRequestException() {
        fromCard.setStatus(CardStatus.BLOCKED);

        when(cardRepository.findById(fromCardId)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(toCardId)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Source card is not active");

        verify(cardRepository, never()).save(any());
    }

    @Test
    void transfer_WhenToCardNotActive_ShouldThrowBadRequestException() {
        toCard.setStatus(CardStatus.BLOCKED);

        when(cardRepository.findById(fromCardId)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(toCardId)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Destination card is not active");

        verify(cardRepository, never()).save(any());
    }

    @Test
    void transfer_WhenSameCard_ShouldThrowBadRequestException() {
        transferRequestDTO.setToCardId(fromCardId);

        when(cardRepository.findById(fromCardId)).thenReturn(Optional.of(fromCard));

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot transfer to the same card");

        verify(cardRepository, never()).save(any());
    }

    @Test
    void transfer_WhenInsufficientBalance_ShouldThrowBadRequestException() {
        transferRequestDTO.setAmount(new BigDecimal("1500.00"));

        when(cardRepository.findById(fromCardId)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(toCardId)).thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> cardService.transfer(transferRequestDTO, user))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Insufficient balance");

        verify(cardRepository, never()).save(any());
    }

    @Test
    void findById_AsOwner_ShouldReturnCard() {
        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(encryptionService.decrypt(anyString())).thenReturn("1234567890123456");
        when(encryptionService.maskCardNumber(anyString())).thenReturn("**** **** **** 3456");

        CardResponseDTO result = cardService.findById(cardId, user);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(cardId);
        assertThat(result.getOwnerId()).isEqualTo(userId);

        verify(cardRepository).findById(cardId);
    }

    @Test
    void findById_WhenCardNotFound_ShouldThrowNotFoundException() {
        when(cardRepository.findById(cardId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.findById(cardId, user))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Card not found");

        verify(cardRepository).findById(cardId);
    }

    @Test
    void findById_WhenNotOwnerAndNotAdmin_ShouldThrowForbiddenException() {
        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.findById(cardId, otherUser))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("You don't have permission to view this card");

        verify(cardRepository).findById(cardId);
    }

    @Test
    void findById_AsAdmin_ShouldReturnCard() {
        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(encryptionService.decrypt(anyString())).thenReturn("1234567890123456");
        when(encryptionService.maskCardNumber(anyString())).thenReturn("**** **** **** 3456");

        CardResponseDTO result = cardService.findById(cardId, admin);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(cardId);

        verify(cardRepository).findById(cardId);
    }

    @Test
    void deleteCard_AsAdmin_ShouldDeleteCard() {
        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        doNothing().when(cardRepository).delete(card);

        cardService.deleteCard(cardId, admin);

        verify(cardRepository).findById(cardId);
        verify(cardRepository).delete(card);
    }

    @Test
    void deleteCard_WhenNotAdmin_ShouldThrowForbiddenException() {
        assertThatThrownBy(() -> cardService.deleteCard(cardId, user))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Only admin can delete cards");

        verify(cardRepository, never()).findById(any());
    }

    @Test
    void deleteCard_WhenCardNotFound_ShouldThrowNotFoundException() {
        when(cardRepository.findById(cardId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.deleteCard(cardId, admin))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Card not found");

        verify(cardRepository).findById(cardId);
        verify(cardRepository, never()).delete(any(Card.class));
    }
}