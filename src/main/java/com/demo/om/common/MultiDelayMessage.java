package com.demo.om.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MultiDelayMessage<T> implements Serializable {
    private T data;

    private List<Long> delayMillis;

    public static <T> MultiDelayMessage<T> of(T data, Long... delayMillis) {
        return new MultiDelayMessage<>(data, new ArrayList<>(List.of(delayMillis)));
    }


    /**
     * 获取并移除下一个延迟时间
     * @return 下一个延迟时间，若无则返回 null
     */
    public Long removeNextDelay() {
        if (delayMillis == null || delayMillis.isEmpty()) {
            return null;
        }
        return delayMillis.removeFirst();
    }
}
