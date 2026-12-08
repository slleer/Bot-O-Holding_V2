package com.botofholding.api.Domain.Entity;

import com.botofholding.api.Domain.Entity.Auditing.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Table(name = "items")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
public class Item extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @EqualsAndHashCode.Include
    private Long itemId;

    @Column(name = "name", length = 75)
    @EqualsAndHashCode.Include
    private String itemName;

    @Column(name = "description")
    @Lob
    private String itemDescription;

    @Column(name = "weight")
    private Float weight;

    @Column(name = "weight_unit", length = 25)
    private String weightUnit;

    @Column(name = "item_value")
    private Float value;

    @Column(name = "value_unit", length = 25)
    private String valueUnit;

    @Column(name = "is_parent")
    private boolean parent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "theme_id")
    private Theme theme;

    @Override
    public String toString() {
        return "Item: " + itemName + " Description: " + itemDescription;
    }

    
}
