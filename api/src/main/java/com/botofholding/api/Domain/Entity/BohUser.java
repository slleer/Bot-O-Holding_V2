package com.botofholding.api.Domain.Entity;

import com.botofholding.api.Domain.Enum.OwnerType;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDateTime;
import java.util.Optional;



@Entity
@Table(name = "users")
@DiscriminatorValue("USER")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@PrimaryKeyJoinColumn(name = "owner_id")
@NoArgsConstructor
public class BohUser extends Owner {

    @Column(name = "username", length = 50)
    @EqualsAndHashCode.Include
    private String bohUserName;

    @Column(name = "user_tag", length = 75)
    private String bohUserTag;

    @Column(name = "global_username", length = 50)
    private String bohGlobalUserName;

    // --- Auditing Fields (Timestamps Only) ---
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime creationDateTime;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime lastModifiedDateTime;
    // --- End Auditing Fields ---

    @OneToOne(
            mappedBy = "owner",
            cascade = CascadeType.ALL,
            fetch = FetchType.LAZY,
            orphanRemoval = true
    )
    private UserSettings userSettings;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "primary_container_id", referencedColumnName = "id")
    private Container primaryContainer;

    @Column(name = "last_active_at")
    private LocalDateTime lastActive;



    @Builder
    public BohUser(Long discordId, String bohUserName, String bohUserTag, String bohGlobalUserName, Container primaryContainer) {
        super(discordId);
        this.bohUserName = bohUserName;
        this.bohUserTag = bohUserTag;
        this.bohGlobalUserName = bohGlobalUserName;
        this.primaryContainer = primaryContainer;
        this.lastActive = LocalDateTime.now();
        this.setUserSettings(new UserSettings());
    }

    public void setUserSettings(UserSettings userSettings) {
        if (userSettings == null) {
            throw new IllegalArgumentException("UserSettings cannot be null.");
        }
        this.userSettings = userSettings;
        userSettings.setOwner(this);
    }

    @Override
    public OwnerType getOwnerType() {
        return OwnerType.USER;
    }

    @Override
    public String getDisplayName() {
        return Optional.ofNullable(bohGlobalUserName).orElse(bohUserName);
    }

    @Override
    public String toString() {
        return "User: " + bohUserName
                + ", Global UserName: " + Optional.ofNullable(bohGlobalUserName).orElse("N/A")
                + ", Discord Id: " + this.getDiscordId().toString()
                + ", Last Active: " + lastActive.toString();
    }

}
