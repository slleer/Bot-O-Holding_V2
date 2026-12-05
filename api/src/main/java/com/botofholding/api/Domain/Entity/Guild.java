package com.botofholding.api.Domain.Entity;

import com.botofholding.api.Domain.Enum.OwnerType;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDateTime;

@Entity
@Table(name = "guilds") // Table for guild-specific columns
@DiscriminatorValue("GUILD")
@Getter
@Setter
@PrimaryKeyJoinColumn(name = "owner_id")
public class Guild extends Owner {

    @Column(name = "name", length = 75)
    private String guildName;


    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime creationDateTime;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime lastModifiedDateTime;

    @CreatedBy
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id", updatable = false)
    protected Owner createdBy;

    @LastModifiedBy
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by_id")
    protected Owner lastModifiedBy;
    // --- End Auditing Fields ---

    public Guild() {
        super(null);
    }

    @Builder
    public Guild(Long discordId, String guildName) {
        super(discordId);
        this.guildName = guildName;
    }

    @Override
    public OwnerType getOwnerType() {
        return OwnerType.GUILD;
    }

    @Override
    public String getDisplayName() {
        return this.guildName != null ? this.guildName : "NA";
    }
}