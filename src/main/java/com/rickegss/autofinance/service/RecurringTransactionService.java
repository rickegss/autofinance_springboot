package com.rickegss.autofinance.service;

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
        int currentDay = today.getDayOfMonth();
        int lastDay = today.lengthOfMonth();

        List<Transaction> templates = transactionRepository.findAllActiveRecurring();
        log.info("Verificando {} templates recorrentes para o dia {}", templates.size(), today);

        for (Transaction template : templates) {
            Integer recurringDay = template.getRecurringDay();
            if (recurringDay == null || Math.min(recurringDay, lastDay) != currentDay) continue;

            boolean alreadyExists = transactionRepository.existsByUserAndDateAndAmountAndTypeAndCategory(
                    template.getUser(), today, template.getAmount(), template.getType(), template.getCategory()
            );

            if (alreadyExists) {
                log.debug("Transação recorrente já existe para o dia {}", today);
                continue;
            }

            Transaction newTransaction = Transaction.builder()
                    .description(template.getDescription())
                    .amount(template.getAmount())
                    .type(template.getType())
                    .category(template.getCategory())
                    .date(today)
                    .user(template.getUser())
                    .recurring(false)
                    .recurringDay(null)
                    .build();
            transactionRepository.save(newTransaction);
            log.info("Transação recorrente gerada: {} - {} para usuário {}, data {}",
                    template.getDescription(), newTransaction.getAmount(), template.getUser().getEmail(), today);
        }
    }
}
