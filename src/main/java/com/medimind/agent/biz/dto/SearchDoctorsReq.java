package com.medimind.agent.biz.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 医生向量检索请求。
 */
public record SearchDoctorsReq(
        /** 用户症状、诉求或自然语言查询。 */
        @NotBlank String userQuery,

        /** 返回医生数量，默认5，最大20。 */
        Integer topK,

        /** 可选科室过滤，指定后仅在该科室医生中做语义检索。 */
        String department
) {
}
