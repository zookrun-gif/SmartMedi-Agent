package com.medimind.agent.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medimind.agent.biz.entity.Doctor;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DoctorMapper extends BaseMapper<Doctor> {
}
