package com.rickegss.autofinance.service;

import com.rickegss.autofinance.dto.SubscriptionDTO;
import com.rickegss.autofinance.entity.RecurringType;
import com.rickegss.autofinance.entity.Transaction;
import com.rickegss.autofinance.entity.User;
import com.rickegss.autofinance.repository.TransactionRepository;
import com.rickegss.autofinance.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
    }

    @Override
    public List<SubscriptionDTO> findAllByUser(String userEmail) {
        User user = findUser(userEmail);
        return transactionRepository.findByUserAndRecurringTrueOrderByDescriptionAsc(user)
                .stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public SubscriptionDTO create(String userEmail, SubscriptionDTO dto) {
        User user = findUser(userEmail);
        validate(dto);

        Transaction t = Transaction.builder()
                .description(dto.description())
                .amount(dto.amount())
                .type(dto.type())
                .category(dto.category())
                .date(dto.startDate())
                .recurring(true)
                .recurringType(dto.recurringType())
                .recurringDay(dto.recurringType() == RecurringType.FIXED_DAY ? dto.recurringDay() : null)
                .recurringIntervalDays(dto.recurringType() == RecurringType.INTERVAL ? dto.recurringIntervalDays() : null)
                .recurringEndDate(dto.recurringEndDate())
                .recurringActive(dto.active() == null ? Boolean.TRUE : dto.active())
                .lastGeneratedDate(null)
                .user(user)
                .build();

        return toDto(transactionRepository.save(t));
    }

    @Override
    @Transactional
    public SubscriptionDTO update(Long id, String userEmail, SubscriptionDTO dto) {
        User user = findUser(userEmail);
        Transaction t = transactionRepository.findByIdAndUserAndRecurringTrue(id, user)
                .orElseThrow(() -> new AccessDeniedException("Assinatura não encontrada ou acesso negado"));

        validate(dto);

        boolean scheduleChanged =
                !Objects.equals(t.getRecurringType(), dto.recurringType())
                || !Objects.equals(t.getRecurringDay(), dto.recurringDay())
                || !Objects.equals(t.getRecurringIntervalDays(), dto.recurringIntervalDays())
                || !Objects.equals(t.getDate(), dto.startDate());

        t.setDescription(dto.description());
        t.setAmount(dto.amount());
        t.setType(dto.type());
        t.setCategory(dto.category());
        t.setDate(dto.startDate());
        t.setRecurringType(dto.recurringType());
        t.setRecurringDay(dto.recurringType() == RecurringType.FIXED_DAY ? dto.recurringDay() : null);
        t.setRecurringIntervalDays(dto.recurringType() == RecurringType.INTERVAL ? dto.recurringIntervalDays() : null);
        t.setRecurringEndDate(dto.recurringEndDate());
        if (dto.active() != null) {
            t.setRecurringActive(dto.active());
        }
        if (scheduleChanged) {
            // Recalcula a próxima geração a partir da nova data/regra
            t.setLastGeneratedDate(null);
        }

        return toDto(transactionRepository.save(t));
    }

    @Override
    @Transactional
    public SubscriptionDTO toggleActive(Long id, String userEmail) {
        User user = findUser(userEmail);
        Transaction t = transactionRepository.findByIdAndUserAndRecurringTrue(id, user)
                .orElseThrow(() -> new AccessDeniedException("Assinatura não encontrada ou acesso negado"));

        boolean current = t.getRecurringActive() == null || t.getRecurringActive();
        t.setRecurringActive(!current);
        return toDto(transactionRepository.save(t));
    }

    @Override
    @Transactional
    public void delete(Long id, String userEmail) {
        User user = findUser(userEmail);
        Transaction t = transactionRepository.findByIdAndUserAndRecurringTrue(id, user)
                .orElseThrow(() -> new AccessDeniedException("Assinatura não encontrada ou acesso negado"));
        transactionRepository.delete(t);
    }

    private void validate(SubscriptionDTO dto) {
        if (dto.recurringType() == RecurringType.FIXED_DAY) {
            if (dto.recurringDay() == null || dto.recurringDay() < 1 || dto.recurringDay() > 31) {
                throw new IllegalArgumentException("Para recorrência por dia fixo, informe um dia entre 1 e 31");
            }
        } else if (dto.recurringType() == RecurringType.INTERVAL) {
            if (dto.recurringIntervalDays() == null || dto.recurringIntervalDays() < 1) {
                throw new IllegalArgumentException("Para recorrência por intervalo, informe um número de dias maior que zero");
            }
        }
        if (dto.recurringEndDate() != null && dto.startDate() != null
                && dto.recurringEndDate().isBefore(dto.startDate())) {
            throw new IllegalArgumentException("A data de término não pode ser anterior à data de início");
        }
    }

    private SubscriptionDTO toDto(Transaction t) {
        return new SubscriptionDTO(
                t.getId(),
                t.getDescription(),
                t.getAmount(),
                t.getType(),
                t.getCategory(),
                t.getRecurringType() != null ? t.getRecurringType() : RecurringType.FIXED_DAY,
                t.getRecurringDay(),
                t.getRecurringIntervalDays(),
                t.getDate(),
                t.getRecurringEndDate(),
                t.getRecurringActive() == null ? Boolean.TRUE : t.getRecurringActive()
        );
    }
}