package com.medimind.agent.ai.tools;

import com.medimind.agent.biz.dto.DepartmentItem;
import com.medimind.agent.biz.service.DepartmentService;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DepartmentQueryTool {

    private final DepartmentService departmentService;

    @Tool("""
            查询医院当前可预约的科室列表。当用户询问有哪些科室、不知道挂什么科、或需要选择科室时调用。
            返回值为数据库真实数据，请据此向用户展示可选项，不得编造科室。
            """)
    public String listDepartments() {
        List<DepartmentItem> departments = departmentService.listActiveDepartments();
        if (departments.isEmpty()) {
            return "当前暂无可预约科室，请引导用户稍后再试或前往人工窗口咨询。";
        }

        StringBuilder sb = new StringBuilder("当前可预约科室如下：\n");
        for (DepartmentItem dept : departments) {
            sb.append("- 科室ID=").append(dept.id())
                    .append("，名称=").append(dept.deptName());
            if (dept.location() != null && !dept.location().isBlank()) {
                sb.append("，位置=").append(dept.location());
            }
            if (dept.description() != null && !dept.description().isBlank()) {
                sb.append("，简介=").append(dept.description());
            }
            sb.append('\n');
        }
        return sb.toString().trim();
    }
}
