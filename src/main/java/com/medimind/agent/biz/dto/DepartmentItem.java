package com.medimind.agent.biz.dto;

public record DepartmentItem(
        Long id,
        String deptCode,
        String deptName,
        String description,
        String location
) {
}
