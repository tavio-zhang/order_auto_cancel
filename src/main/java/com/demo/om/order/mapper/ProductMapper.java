package com.demo.om.order.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductMapper {
    /**
     * 扣减库存（下单时调用）
     */
    int reduceStock(@Param("productId") long productId);

    /**
     * 恢复库存（订单取消时调用）
     */
    int restoreStock(@Param("productId") long productId);
}
