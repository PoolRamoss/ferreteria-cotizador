package com.ferrecotiza.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(name = "code_prefix", nullable = false, unique = true)
    private String codePrefix;

    protected Category() {
    }

    public Category(String name, String codePrefix) {
        this.name = name;
        this.codePrefix = codePrefix;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCodePrefix() { return codePrefix; }
}
