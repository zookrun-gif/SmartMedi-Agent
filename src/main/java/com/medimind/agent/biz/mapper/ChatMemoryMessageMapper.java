package com.medimind.agent.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medimind.agent.biz.entity.ChatMemoryMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatMemoryMessageMapper extends BaseMapper<ChatMemoryMessage> {
}
