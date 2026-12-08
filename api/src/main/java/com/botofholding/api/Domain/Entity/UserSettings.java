package com.botofholding.api.Domain.Entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "user_settings")
@Builder
public class UserSettings {

    @Id
    @Column(name = "owner_id")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "owner_id")
    private Owner owner;

    @Column(name = "is_ephemeral_container")
    @Builder.Default
    private boolean ephemeralContainer = true;

    @Column(name = "is_ephemeral_user")
    @Builder.Default
    private boolean ephemeralUser = true;

    @Column(name = "is_ephemeral_item")
    @Builder.Default
    private boolean ephemeralItem = true;


}
