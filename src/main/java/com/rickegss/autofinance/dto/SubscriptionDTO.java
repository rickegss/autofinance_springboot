package com.rickegss.autofinance.dto;

import com.rickegss.autofinance.entity.RecurringType;
import com.rickegss.autofinance.entity.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SubscriptionDTO(
        Long id,
        String description,

        @NotNull(message = "O valor é obrigatório")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        BigDecimal amount,

        @NotNull(message = "O tipo é obrigatório")
        TransactionType type,

        @NotNull(message = "A categoria é obrigatória")
        String category,

        @NotNull(message = "O tipo de recorrência é obrigatório")
        RecurringType recurringType,

        @Min(value = 1, message = "O dia deve estar entre 1 e 31")
        @Max(value = 31, message = "O dia deve estar entre 1 e 31")
        Integer recurringDay,

        @Min(value = 1, message = "O intervalo deve ser de pelo menos 1 dia")
        Integer recurringIntervalDays,

        @NotNull(message = "A data de início é obrigatória")
        LocalDate startDate,

        LocalDate recurringEndDate,

        Boolean active
) {}