package com.xianmu.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xianmu.ai.entity.AiChatMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiChatMessageMapper extends BaseMapper<AiChatMessage> {
}
