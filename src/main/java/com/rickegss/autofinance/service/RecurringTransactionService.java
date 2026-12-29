package com.rickegss.autofinance.service;

import com.rickegss.autofinance.entity.RecurringType;
import com.rickegss.autofinance.entity.Transaction;
import com.rickegss.autofinance.repository.TransactionRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecurringTransactionService {

    private final TransactionRepository transactionRepository;

    @Transactional
    public void generateRecurringTransactions() {
        generateRecurringTransactions(LocalDate.now());
    }

    @Transactional
    public void generateRecurringTransactions(LocalDate today) {
        List<Transaction> templates = transactionRepository.findAllActiveRecurring();
        log.info("Verificando {} templates recorrentes para o dia {}", templates.size(), today);

        for (Transaction template : templates) {
            if (Boolean.FALSE.equals(template.getRecurringActive())) continue;

            RecurringType type = template.getRecurringType();
            if (type == null) type = RecurringType.FIXED_DAY;

            if (type == RecurringType.FIXED_DAY) {
                generateFixedDay(template, today);
            } else {
                generateInterval(template, today);
            }
        }
    }

    // ---------------- FIXED_DAY ----------------
    private void generateFixedDay(Transaction template, LocalDate today) {
        int currentDay = today.getDayOfMonth();
        int lastDay = today.lengthOfMonth();
        Integer recurringDay = template.getRecurringDay();

        if (recurringDay == null || Math.min(recurringDay, lastDay) != currentDay) return;
        if (template.getDate() != null && today.isBefore(template.getDate())) return;
        if (template.getRecurringEndDate() != null && today.isAfter(template.getRecurringEndDate())) return;

        boolean alreadyExists = transactionRepository.existsByUserAndDateAndAmountAndTypeAndCategoryAndRecurringFalse(
                template.getUser(), today, template.getAmount(), template.getType(), template.getCategory()
        );
        if (alreadyExists) {
            log.debug("Transação recorrente já existe para o dia {}", today);
            return;
        }

        createGeneratedTransaction(template, today);
    }

    // ---------------- INTERVAL ----------------
    private void generateInterval(Transaction template, LocalDate today) {
        Integer intervalDays = template.getRecurringIntervalDays();
        if (intervalDays == null || intervalDays <= 0) return;

        LocalDate startDate = template.getDate() != null ? template.getDate() : today;
        LocalDate endDate = template.getRecurringEndDate();

        LocalDate nextDate = template.getLastGeneratedDate() != null
                ? template.getLastGeneratedDate().plusDays(intervalDays)
                : startDate;

        while (!nextDate.isAfter(today)) {
            if (endDate != null && nextDate.isAfter(endDate)) break;

            boolean alreadyExists = transactionRepository.existsByUserAndDateAndAmountAndTypeAndCategoryAndRecurringFalse(
                    template.getUser(), nextDate, template.getAmount(), template.getType(), template.getCategory()
            );
            if (!alreadyExists) {
                createGeneratedTransaction(template, nextDate);
            }
            template.setLastGeneratedDate(nextDate);
            nextDate = nextDate.plusDays(intervalDays);
        }

        transactionRepository.save(template);
    }

    private void createGeneratedTransaction(Transaction template, LocalDate date) {
        Transaction newTransaction = Transaction.builder()
                .description(template.getDescription())
                .amount(template.getAmount())
                .type(template.getType())
                .category(template.getCategory())
                .date(date)
                .user(template.getUser())
                .recurring(false)
                .recurringDay(null)
                .recurringType(null)
                .recurringIntervalDays(null)
                .recurringEndDate(null)
                .build();
        transactionRepository.save(newTransaction);
        log.info("Transação recorrente gerada: {} - {} para usuário {}, data {}",
                template.getDescription(), newTransaction.getAmount(),
                template.getUser().getEmail(), date);
    }
}