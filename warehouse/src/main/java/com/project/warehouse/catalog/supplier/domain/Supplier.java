package com.project.warehouse.catalog.supplier.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.*;

@Entity
@Table(
        name = "suppliers",
        indexes = {
                @Index(name = "idx_supplier_name", columnList = "name"),
                @Index(name = "idx_supplier_tax_id", columnList = "tax_id")
        }
)
public class Supplier extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 180)
    private String name;

    @Column(name = "tax_id", length = 32)
    private String taxId;

    @Column(length = 180)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(nullable = false)
    private Boolean active = true;

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getTaxId() { return taxId; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public Boolean getActive() { return active; }

    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setTaxId(String taxId) { this.taxId = taxId; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setActive(Boolean active) { this.active = active; }
}