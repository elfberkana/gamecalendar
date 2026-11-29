package com.example.gamecalendar.user;

import com.example.gamecalendar.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Role role = Role.PLAYER;

    @Column(nullable = false)
    private boolean enabled = true;
}

// Осознанно не ставим @Data — Lombok-овский equals/hashCode на JPA-сущностях ломает Set/кэш первого уровня. @Getter/@Setter достаточно