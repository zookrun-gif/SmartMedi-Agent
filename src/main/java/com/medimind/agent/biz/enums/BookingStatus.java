package com.medimind.agent.biz.enums;

import com.medimind.agent.common.exception.BusinessException;
import com.medimind.agent.common.exception.GlobalErrorCode;

public enum BookingStatus {

    HOLD("HOLD", "预占中"),
    CONFIRMED("CONFIRMED", "已确认"),
    CANCELLED("CANCELLED", "已取消"),
    EXPIRED("EXPIRED", "已过期");

    private final String code;
    private final String label;

    BookingStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public static BookingStatus fromCode(String code) {
        for (BookingStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "未知预约状态：" + code);
    }
}
