package com.medimind.agent.biz.dto;

/**
 * 医生向量导入结果。
 */
public record DoctorVectorImportResult(
        /** 是否导入成功。 */
        boolean success,

        /** 中文提示信息。 */
        String message
) {
}
