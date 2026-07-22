package com.example.order.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface OrderViewMapper {

    @Select("SELECT * FROM view_order_goods_statistic v WHERE v.order_oid = #{orderOid} ORDER BY v.order_time DESC LIMIT #{limit}")
    List<Map<String,Object>> findByOrderOid(@Param("orderOid") String orderOid, @Param("limit") int limit);

}
