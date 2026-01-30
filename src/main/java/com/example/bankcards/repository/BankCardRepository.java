package com.example.bankcards.repository;


import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BankCardRepository extends JpaRepository<BankCard, Long> {

    Optional<BankCard> findByMaskedCardNumber(String maskedCardNumber);

    @Query("SELECT c FROM BankCard c WHERE c.owner.id = :ownerId")
    Page<BankCard> findByOwnerId(@Param("ownerId") Long ownerId, Pageable pageable);

    @Query("SELECT c FROM BankCard c WHERE c.owner.id = :ownerId")
    List<BankCard> findAllByOwnerId(@Param("ownerId") Long ownerId);

    @Query("SELECT c FROM BankCard c WHERE c.owner.id = :ownerId AND c.status = :status")
    Page<BankCard> findByOwnerIdAndStatus(@Param("ownerId") Long ownerId,
                                          @Param("status") CardStatus status,
                                          Pageable pageable);

    @Query("SELECT c FROM BankCard c WHERE c.status = :status")
    Page<BankCard> findByStatus(@Param("status") CardStatus status, Pageable pageable);

    @Query("SELECT c FROM BankCard c LEFT JOIN FETCH c.owner WHERE c.id = :id")
    Optional<BankCard> findByIdWithOwner(@Param("id") Long id);

    @Query("SELECT COUNT(c) FROM BankCard c WHERE c.owner.id = :ownerId")
    long countByOwnerId(@Param("ownerId") Long ownerId);

    boolean existsByCardNumber(String cardNumber);
}
