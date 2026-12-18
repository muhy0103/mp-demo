package com.itheima.mp.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum UserStatus {
    NOMAL(1,"正常"),
    FREEZE(2,"冻结");
    @EnumValue
    private final int value;
    @JsonValue
    private final String decs;
    UserStatus(int value, String decs) {
        this.value = value;
        this.decs = decs;
    }
}
