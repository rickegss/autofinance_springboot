package com.rickegss.autofinance.service;

import com.rickegss.autofinance.dto.SubscriptionDTO;
import com.rickegss.autofinance.entity.*;
import com.rickegss.autofinance.repository.TransactionRepository;
import com.rickegss.autofinance.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RecurringTransactionServiceTest {

    @Autowired RecurringTransactionService recurringService;
    @Autowired SubscriptionService subscriptionService;
    @Autowired UserRepository userRepository;
    @Autowired TransactionRepository transactionRepository;

    private static final String EMAIL = "sched-test@autofinance.com";

    @BeforeEach
    void setUp() {
        userRepository.findByEmail(EMAIL).orElseGet(() ->
            userRepository.save(User.builder()
                .email(EMAIL).password("x").name("Sched").build()));
    }

    private SubscriptionDTO fixed(Integer day, LocalDate start, LocalDate end, boolean active) {
        return new SubscriptionDTO(null, "Assinatura", new BigDecimal("100.00"),
            TransactionType.DESPESA, "Assinaturas",
            RecurringType.FIXED_DAY, day, null, start, end, active);
    }

    private SubscriptionDTO interval(Integer days, LocalDate start, LocalDate end, boolean active) {
        return new SubscriptionDTO(null, "Assinatura", new BigDecimal("100.00"),
            TransactionType.DESPESA, "Assinaturas",
            RecurringType.INTERVAL, null, days, start, end, active);
    }

    private long countGenerated(LocalDate date) {
        return transactionRepository.findAll().stream()
            .filter(t -> !t.getRecurring())
            .filter(t -> t.getDate().equals(date))
            .count();
    }

    // ---------- FIXED_DAY ----------

    @Test
    void fixedDay_geraNoDiaCorreto() {
        subscriptionService.create(EMAIL, fixed(10, LocalDate.of(2025,1,1), null, true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 10));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 10)));
    }

    @Test
    void fixedDay_naoGeraOutroDia() {
        subscriptionService.create(EMAIL, fixed(10, LocalDate.of(2025,1,1), null, true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 11));
        assertEquals(0, countGenerated(LocalDate.of(2025, 3, 11)));
    }

    @Test
    void fixedDay_dia31_emFevereiro_geraDia28() {
        subscriptionService.create(EMAIL, fixed(31, LocalDate.of(2025,1,1), null, true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 2, 28));
        assertEquals(1, countGenerated(LocalDate.of(2025, 2, 28)));
    }

    @Test
    void fixedDay_inativa_naoGera() {
        subscriptionService.create(EMAIL, fixed(10, LocalDate.of(2025,1,1), null, false));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 10));
        assertEquals(0, countGenerated(LocalDate.of(2025, 3, 10)));
    }

    @Test
    void fixedDay_aposEndDate_naoGera() {
        subscriptionService.create(EMAIL, fixed(10, LocalDate.of(2025,1,1),
            LocalDate.of(2025, 2, 28), true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 10));
        assertEquals(0, countGenerated(LocalDate.of(2025, 3, 10)));
    }

    @Test
    void fixedDay_naoDuplica() {
        subscriptionService.create(EMAIL, fixed(10, LocalDate.of(2025,1,1), null, true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 10));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 10));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 10)));
    }

    // ---------- INTERVAL ----------

    @Test
    void interval_geraNaDataDeInicio() {
        subscriptionService.create(EMAIL, interval(7, LocalDate.of(2025, 3, 1), null, true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 1));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 1)));
    }

    @Test
    void interval_geraACada7Dias() {
        subscriptionService.create(EMAIL, interval(7, LocalDate.of(2025, 3, 1), null, true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 1));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 8));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 15));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 1)));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 8)));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 15)));
    }

    @Test
    void interval_catchUp_quandoDataPassada() {
        // Início 01/03, intervalo 7 dias, hoje 20/03 → gera 01, 08, 15
        subscriptionService.create(EMAIL, interval(7, LocalDate.of(2025, 3, 1), null, true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 20));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 1)));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 8)));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 15)));
        assertEquals(0, countGenerated(LocalDate.of(2025, 3, 22)));
    }

    @Test
    void interval_respeitaEndDate() {
        subscriptionService.create(EMAIL, interval(7,
            LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 10), true));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 20));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 1)));
        assertEquals(1, countGenerated(LocalDate.of(2025, 3, 8)));
        assertEquals(0, countGenerated(LocalDate.of(2025, 3, 15)));
    }

    @Test
    void interval_inativa_naoGera() {
        subscriptionService.create(EMAIL, interval(7, LocalDate.of(2025, 3, 1), null, false));
        recurringService.generateRecurringTransactions(LocalDate.of(2025, 3, 20));
        assertEquals(0, countGenerated(LocalDate.of(2025, 3, 1)));
    }
}