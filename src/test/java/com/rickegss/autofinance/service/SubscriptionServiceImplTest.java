package com.rickegss.autofinance.service;

import com.rickegss.autofinance.dto.SubscriptionDTO;
import com.rickegss.autofinance.entity.*;
import com.rickegss.autofinance.repository.TransactionRepository;
import com.rickegss.autofinance.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SubscriptionServiceImplTest {

    @Autowired SubscriptionService subscriptionService;
    @Autowired UserRepository userRepository;
    @Autowired TransactionRepository transactionRepository;

    private static final String EMAIL = "sub-test@autofinance.com";

    @BeforeEach
    void setUp() {
        userRepository.findByEmail(EMAIL).orElseGet(() ->
            userRepository.save(User.builder()
                .email(EMAIL).password("encoded").name("Sub Test").build()));
    }

    private SubscriptionDTO fixedDto(Integer day) {
        return new SubscriptionDTO(null, "Aluguel", new BigDecimal("1500.00"),
            TransactionType.DESPESA, "Aluguel",
            RecurringType.FIXED_DAY, day, null,
            LocalDate.of(2025, 1, 1), null, true);
    }

    private SubscriptionDTO intervalDto(Integer days) {
        return new SubscriptionDTO(null, "Streaming", new BigDecimal("39.90"),
            TransactionType.DESPESA, "Assinaturas",
            RecurringType.INTERVAL, null, days,
            LocalDate.of(2025, 1, 1), null, true);
    }

    // ---------- CREATE ----------

    @Test
    void create_fixedDay_ok() {
        SubscriptionDTO created = subscriptionService.create(EMAIL, fixedDto(5));
        assertNotNull(created.id());
        assertEquals(RecurringType.FIXED_DAY, created.recurringType());
        assertEquals(5, created.recurringDay());
        assertNull(created.recurringIntervalDays());
        assertTrue(created.active());

        Transaction t = transactionRepository.findById(created.id()).orElseThrow();
        assertTrue(t.getRecurring());
        assertEquals(EMAIL, t.getUser().getEmail());
    }

    @Test
    void create_interval_ok() {
        SubscriptionDTO created = subscriptionService.create(EMAIL, intervalDto(30));
        assertEquals(RecurringType.INTERVAL, created.recurringType());
        assertEquals(30, created.recurringIntervalDays());
        assertNull(created.recurringDay());
    }

    @Test
    void create_fixedDay_semDia_falha() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> subscriptionService.create(EMAIL, fixedDto(null)));
        assertTrue(ex.getMessage().toLowerCase().contains("dia"));
    }

    @Test
    void create_interval_semIntervalo_falha() {
        assertThrows(IllegalArgumentException.class,
            () -> subscriptionService.create(EMAIL, intervalDto(null)));
    }

    @Test
    void create_endDateAntesDoStart_falha() {
        SubscriptionDTO dto = new SubscriptionDTO(null, "X", new BigDecimal("10"),
            TransactionType.DESPESA, "Outros",
            RecurringType.FIXED_DAY, 1, null,
            LocalDate.of(2025, 6, 1), LocalDate.of(2025, 5, 1), true);
        assertThrows(IllegalArgumentException.class,
            () -> subscriptionService.create(EMAIL, dto));
    }

    // ---------- UPDATE / TOGGLE / DELETE ----------

    @Test
    void update_descricaoEValor_preservaAgenda() {
        SubscriptionDTO created = subscriptionService.create(EMAIL, fixedDto(10));
        SubscriptionDTO updated = subscriptionService.update(created.id(), EMAIL,
            new SubscriptionDTO(null, "Aluguel novo", new BigDecimal("1600.00"),
                TransactionType.DESPESA, "Aluguel",
                RecurringType.FIXED_DAY, 10, null,
                LocalDate.of(2025, 1, 1), null, true));
        assertEquals("Aluguel novo", updated.description());
        assertEquals(new BigDecimal("1600.00"), updated.amount());
        assertEquals(10, updated.recurringDay());
    }

    @Test
    void update_agendaResetaLastGeneratedDate() {
        SubscriptionDTO created = subscriptionService.create(EMAIL, fixedDto(10));
        Transaction t = transactionRepository.findById(created.id()).orElseThrow();
        t.setLastGeneratedDate(LocalDate.of(2025, 3, 10));
        transactionRepository.save(t);

        subscriptionService.update(created.id(), EMAIL, fixedDto(15));

        Transaction after = transactionRepository.findById(created.id()).orElseThrow();
        assertNull(after.getLastGeneratedDate());
        assertEquals(15, after.getRecurringDay());
    }

    @Test
    void toggle_alternaEstado() {
        SubscriptionDTO created = subscriptionService.create(EMAIL, fixedDto(1));
        assertTrue(subscriptionService.toggleActive(created.id(), EMAIL).active() == false);
        assertTrue(subscriptionService.toggleActive(created.id(), EMAIL).active());
    }

    @Test
    void delete_removeTemplate() {
        SubscriptionDTO created = subscriptionService.create(EMAIL, fixedDto(1));
        subscriptionService.delete(created.id(), EMAIL);
        assertTrue(transactionRepository.findById(created.id()).isEmpty());
    }

    @Test
void outroUsuario_naoAcessa() {
    SubscriptionDTO created = subscriptionService.create(EMAIL, fixedDto(1));

    String outroEmail = "outro@test.com";
    userRepository.findByEmail(outroEmail).orElseGet(() ->
        userRepository.save(User.builder()
            .email(outroEmail)
            .password("x")
            .name("Outro")
            .build()));

    assertThrows(AccessDeniedException.class,
        () -> subscriptionService.toggleActive(created.id(), outroEmail));
    assertThrows(AccessDeniedException.class,
        () -> subscriptionService.delete(created.id(), outroEmail));
}
}