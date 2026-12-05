package com.botofholding.api.Domain.Entity;

import com.botofholding.api.Domain.Enum.OwnerType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;

@Entity
@Getter
@DiscriminatorValue("SYSTEM")
@Table(name = "system_owners")
@PrimaryKeyJoinColumn(name = "owner_id")
public class SystemOwner extends Owner{

    public static final Long SYSTEM_OWNER_DISCORD_ID = -1L;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime creationDateTime;

    public SystemOwner() {
        super(null);
    }

    private SystemOwner(Long discordId) {
        super(discordId);
    }

    public static SystemOwner createInstance() {
        return new SystemOwner(SYSTEM_OWNER_DISCORD_ID);
    }

    @Override
    public OwnerType getOwnerType() {
        return OwnerType.SYSTEM;
    }

    @Override
    public String getDisplayName() {
        return "System";
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_BOT"));
    }
}
