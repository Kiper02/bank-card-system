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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.criteria.Predicate;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;

    @Transactional
    public CardResponseDTO create(CardCreateDTO dto, UUID userId) {
        if (cardRepository.existsByCardNumber(encryptionService.encrypt(dto.getCardNumber()))) {
            throw new ConflictException("Card with this number already exists: " + dto.getCardNumber());
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));

        String encryptedNumber = encryptionService.encrypt(dto.getCardNumber());

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/yy");
        YearMonth yearMonth = YearMonth.parse(dto.getExpiryDate(), formatter);
        LocalDate expiryDate = yearMonth.atEndOfMonth();

        Card card = Card.builder()
                .cardNumber(encryptedNumber)
                .cardHolder(dto.getCardHolder())
                .expiryDate(expiryDate)
                .status(CardStatus.ACTIVE)
                .balance(dto.getInitialBalance() != null ? dto.getInitialBalance() : BigDecimal.ZERO)
                .owner(user)
                .build();

        Card savedCard = cardRepository.save(card);
        return mapToDTO(savedCard);
    }

    @Transactional
    public CardResponseDTO update(CardUpdateDTO updateDTO, User currentUser) {
        Card card = cardRepository.findById(updateDTO.getCardId())
                .orElseThrow(() -> new NotFoundException("Card not found with id: " + updateDTO.getCardId()));

        UUID ownerId = card.getOwner().getId();

        if (!ownerId.equals(currentUser.getId()) && isNotAdmin(currentUser)) {
            throw new ForbiddenException("You don't have permission to update this card");
        }

        if (updateDTO.getCardHolder() != null) {
            card.setCardHolder(updateDTO.getCardHolder());
        }

        if (updateDTO.getCardNumber() != null) {
            if (cardRepository.existsByCardNumber(encryptionService.encrypt(updateDTO.getCardNumber()))) {
                throw new ConflictException("Card with this number already exists: " + updateDTO.getCardNumber());
            }
            card.setCardNumber(encryptionService.encrypt(updateDTO.getCardNumber()));
        }

        if (updateDTO.getExpiryDate() != null) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/yy");
                YearMonth yearMonth = YearMonth.parse(updateDTO.getExpiryDate(), formatter);
                card.setExpiryDate(yearMonth.atEndOfMonth());
            } catch (Exception e) {
                throw new BadRequestException("Invalid expiry date format. Use MM/yy");
            }
        }

        if (updateDTO.getBalance() != null) {
            if (isNotAdmin(currentUser)) {
                throw new ForbiddenException("Only admin can update balance");
            }
            card.setBalance(updateDTO.getBalance());
        }

        if (updateDTO.getIsRequestBlock() != null) {
            card.setIsRequestBlock(updateDTO.getIsRequestBlock());
        }

        if (updateDTO.getStatus() != null) {
            if (isNotAdmin(currentUser)) {
                throw new ForbiddenException("Only admin can update card status");
            }
            card.setStatus(updateDTO.getStatus());
        }

        Card updatedCard = cardRepository.save(card);
        return mapToDTO(updatedCard);
    }

    @Transactional
    public Boolean transfer(TransferRequestDTO transferDTO, User currentUser) {
        if (transferDTO.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Transfer amount must be positive");
        }

        Card fromCard = cardRepository.findById(transferDTO.getFromCardId())
                .orElseThrow(() -> new NotFoundException("Source card not found with id: " + transferDTO.getFromCardId()));

        Card toCard = cardRepository.findById(transferDTO.getToCardId())
                .orElseThrow(() -> new NotFoundException("Destination card not found with id: " + transferDTO.getToCardId()));

        UUID ownerId = currentUser.getId();

        if (!fromCard.getOwner().getId().equals(ownerId) || !toCard.getOwner().getId().equals(ownerId)) {
            throw new ForbiddenException("You can only transfer between your own cards");
        }

        if (fromCard.getStatus() != CardStatus.ACTIVE) {
            throw new BadRequestException("Source card is not active");
        }

        if (toCard.getStatus() != CardStatus.ACTIVE) {
            throw new BadRequestException("Destination card is not active");
        }

        if (fromCard.getId().equals(toCard.getId())) {
            throw new BadRequestException("Cannot transfer to the same card");
        }

        if (fromCard.getBalance().compareTo(transferDTO.getAmount()) < 0) {
            throw new BadRequestException(
                    String.format("Insufficient balance. Available: %s, requested: %s",
                            fromCard.getBalance(), transferDTO.getAmount())
            );
        }

        fromCard.setBalance(fromCard.getBalance().subtract(transferDTO.getAmount()));
        toCard.setBalance(toCard.getBalance().add(transferDTO.getAmount()));

        cardRepository.save(fromCard);
        cardRepository.save(toCard);

        return true;
    }

    public PaginatedResponseDTO<CardResponseDTO> findAll(CardsQueryDTO query) {
        Specification<Card> spec = buildWhere(query);

        Pageable pageable = PageRequest.of(
                query.getPage() - 1,
                query.getLimit(),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<Card> cardPage = cardRepository.findAll(spec, pageable);

        List<CardResponseDTO> cardsDTO = cardPage.getContent().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());

        PaginationMetaDTO meta = PaginationMetaDTO.of(
                query.getPage(),
                query.getLimit(),
                cardPage.getTotalElements()
        );

        return PaginatedResponseDTO.of(cardsDTO, meta);
    }

    public CardResponseDTO findById(UUID cardId, User user) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new NotFoundException("Card not found with id: " + cardId));

        if (!card.getOwner().getId().equals(user.getId()) && !isNotAdmin(user)) {
            throw new ForbiddenException("You don't have permission to view this card");
        }

        return mapToDTO(card);
    }

    @Transactional
    public void deleteCard(UUID cardId, User admin) {
        if (isNotAdmin(admin)) {
            throw new ForbiddenException("Only admin can delete cards");
        }

        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new NotFoundException("Card not found with id: " + cardId));

        cardRepository.delete(card);
    }

    private Specification<Card> buildWhere(CardsQueryDTO query) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (query.getStatus() != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), query.getStatus()));
            }

            if (query.getOwnerId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("owner").get("id"), query.getOwnerId()));
            }

            if (query.getCreatedFrom() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                        root.get("createdAt"),
                        query.getCreatedFrom().atStartOfDay()
                ));
            }

            if (query.getCreatedTo() != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                        root.get("createdAt"),
                        query.getCreatedTo().atTime(23, 59, 59)
                ));
            }

            if (query.getMinBalance() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                        root.get("balance"),
                        query.getMinBalance()
                ));
            }

            if (query.getMaxBalance() != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                        root.get("balance"),
                        query.getMaxBalance()
                ));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private boolean isNotAdmin(User user) {
        return user.getRole() != Role.ROLE_ADMIN;
    }

    private CardResponseDTO mapToDTO(Card card) {
        CardResponseDTO dto = new CardResponseDTO();
        dto.setId(card.getId());
        dto.setCardNumber(encryptionService.maskCardNumber(encryptionService.decrypt(card.getCardNumber())));
        dto.setCardHolder(card.getCardHolder());
        dto.setExpiryDate(card.getExpiryDate());
        dto.setStatus(card.getStatus());
        dto.setBalance(card.getBalance());
        dto.setIsRequestBlock(card.getIsRequestBlock());
        return dto;
    }
}