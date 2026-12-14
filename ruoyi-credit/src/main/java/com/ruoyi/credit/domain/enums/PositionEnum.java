package com.ruoyi.credit.domain.enums;

import java.util.Optional;

/** 申报人在项目中的角色。 */
public enum PositionEnum {

    LEADER("负责人"),
    MEMBER("团队成员");

    private final String label;

    PositionEnum(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Optional<PositionEnum> ofLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        // 兼容旧申报和旧版客户端提交的角色值。
        if (LEADER.label.equals(label) || "负责人/第一作者".equals(label)) {
            return Optional.of(LEADER);
        }
        if (MEMBER.label.equals(label) || "队员/参与".equals(label) || label.matches("第[二三四五六七八]+作者")) {
            return Optional.of(MEMBER);
        }
        return Optional.empty();
    }

    public static String displayLabel(String label) {
        return ofLabel(label).map(PositionEnum::label).orElse(label);
    }
}
