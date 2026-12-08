package com.botofholding.api.Domain.Entity;

import com.botofholding.api.Domain.Entity.Auditing.AuditableEntity;
import com.botofholding.api.Domain.Enum.OwnerType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@Table(name = "containers")
@Entity
@Getter
@Setter
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
public class Container extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @EqualsAndHashCode.Include
    private Long containerId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private Owner owner;

    @Column(name = "name", length = 75)
    @EqualsAndHashCode.Include
    private String containerName;

    @Column(name = "description", length = 250)
    private String containerDescription;

    @OneToMany(mappedBy = "container", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<ContainerItem> containerItems;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "container_type_id")
    private ContainerType containerType;

    @Column(name = "last_active_at")
    private LocalDateTime lastActiveDateTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "theme_id")
    private Theme theme;

    public Container() {
        this.lastActiveDateTime = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return "Container: " + containerName + " (Type: " + (containerType != null ? containerType.getContainerTypeName() : "N/A")
                + ", " + (owner.getOwnerType() == OwnerType.USER ? "User" : "Guild") + ": "
                + (owner != null ? owner.getDisplayName() : "N/A")
                + ")";
    }

}
