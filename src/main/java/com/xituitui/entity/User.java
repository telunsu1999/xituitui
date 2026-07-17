package com.xituitui.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 用户表实体
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String nickname;

    @Column(nullable = false, length = 20, unique = true)
    private String phone;

    @Column(length = 512)
    private String avatar;

    @Column(length = 256)
    @Builder.Default
    private String password = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"; // "123456"

    @Column(name = "member_level", nullable = false, columnDefinition = "TINYINT DEFAULT 0")
    private Integer memberLevel;
}
