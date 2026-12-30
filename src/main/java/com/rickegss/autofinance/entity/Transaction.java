package com.rickegss.autofinance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private LocalDate date;

    @Builder.Default
    @Column(name = "is_recurring", nullable = false)
    private Boolean recurring = Boolean.FALSE;

    @Column(name = "recurring_day")
    private Integer recurringDay;

    @Enumerated(EnumType.STRING)
    @Column(name = "recurring_type")
    private RecurringType recurringType;

    @Column(name = "recurring_interval_days")
    private Integer recurringIntervalDays;

    @Builder.Default
    @Column(name = "recurring_active")
    private Boolean recurringActive = Boolean.TRUE;

    @Column(name = "last_generated_date")
    private LocalDate lastGeneratedDate;

    @Column(name = "recurring_end_date")
    private LocalDate recurringEndDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;
}