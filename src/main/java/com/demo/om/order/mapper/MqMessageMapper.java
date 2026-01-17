package com.demo.om.order.mapper;

import com.demo.om.order.entity.MqMessage;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MqMessageMapper {
    int insertMessage(MqMessage mqMessage);

    int updateMessageStatus(Long messageId, int status);

    List<MqMessage> getFailCase();

    int updFailedMessage(Long messageId, String messageContent);
}
