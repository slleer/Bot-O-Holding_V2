package com.botofholding.api.Domain.Entity;

import com.botofholding.api.Domain.Entity.Auditing.AuditableEntity;
import com.botofholding.api.Domain.Entity.Auditing.CreatableEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "themes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class Theme extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @Column(name = "id")
    private Long themeId;

    @EqualsAndHashCode.Include
    @Column(name = "name", length = 75)
    private String themeName;

    @Column(name = "description", length = 350)
    private String themeDescription;
}
