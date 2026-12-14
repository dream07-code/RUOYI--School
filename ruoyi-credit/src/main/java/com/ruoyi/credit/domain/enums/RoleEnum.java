package com.ruoyi.credit.domain.enums;

import java.util.Arrays;

/**
 * 五大角色（SPEC.md 3.1）；与 user.role 枚举一一对应。
 * <p>03-api.md 权限列中的 {@code AFFAIRS} / {@code SYSTEM} 为本枚举的简写别名。
 */
public enum RoleEnum {

    STUDENT("学生"),
    TEACHER("班主任"),
    COLLEGE_ADMIN("学院管理员"),
    STUDENT_AFFAIRS_ADMIN("学生处管理员"),
    SYSTEM_ADMIN("系统管理员");

    private final String label;

    RoleEnum(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static RoleEnum of(String name) {
        return Arrays.stream(values())
                .filter(r -> r.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知角色: " + name));
    }
}
