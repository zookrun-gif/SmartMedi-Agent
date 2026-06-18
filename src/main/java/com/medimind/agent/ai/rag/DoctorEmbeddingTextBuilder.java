package com.medimind.agent.ai.rag;

import com.medimind.agent.biz.entity.Doctor;

/**
 * 医生向量文本构建器，将结构化医生资料转换为适合Embedding模型理解的自然语言文本。
 */
public final class DoctorEmbeddingTextBuilder {

    private DoctorEmbeddingTextBuilder() {
    }

    public static String build(Doctor doctor) {
        StringBuilder text = new StringBuilder();
        append(text, "姓名", doctor.getName(), "，");
        append(text, "科室", doctor.getDepartment(), "，");
        append(text, "职称", doctor.getTitle(), "。");
        append(text, "擅长主治", doctor.getSpecialty(), "。");
        append(text, "出诊时间", doctor.getAvailableSlots(), "。");
        return text.toString();
    }

    private static void append(StringBuilder text, String label, String value, String suffix) {
        if (value == null || value.isBlank()) {
            return;
        }
        text.append(label).append("：").append(value.trim()).append(suffix);
    }
}
