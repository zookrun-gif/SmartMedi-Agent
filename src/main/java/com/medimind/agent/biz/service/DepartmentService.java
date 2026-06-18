package com.medimind.agent.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.medimind.agent.biz.dto.DepartmentItem;
import com.medimind.agent.biz.entity.Department;
import com.medimind.agent.biz.mapper.DepartmentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentMapper departmentMapper;

    public List<DepartmentItem> listActiveDepartments() {
        LambdaQueryWrapper<Department> query = new LambdaQueryWrapper<Department>()
                .eq(Department::getStatus, 1)
                .orderByAsc(Department::getSortOrder)
                .orderByAsc(Department::getId);

        return departmentMapper.selectList(query).stream()
                .map(this::toItem)
                .toList();
    }

    public Department findById(Long deptId) {
        return departmentMapper.selectById(deptId);
    }

    private DepartmentItem toItem(Department department) {
        return new DepartmentItem(
                department.getId(),
                department.getDeptCode(),
                department.getDeptName(),
                department.getDescription(),
                department.getLocation()
        );
    }
}
