package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The last register number handed out in one sequence ({@code project:<year>} or {@code task:<project id>}). Read and
 * written only by {@code ReferenceNumberListener}, with SQL; mapped so the schema of the tests built from the entities
 * has the table too.
 */
@Entity
@Table(name = "reference_counters")
public class ReferenceCounter {

    @Id
    @Column(name = "counter_key", length = 191)
    private String counterKey;

    @Column(name = "last_value", nullable = false)
    private int lastValue;

    protected ReferenceCounter() {}
}
