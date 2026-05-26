package com.hydro.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 需求数据查询 Mapper（订单模块自用，避免循环依赖 hydro-market）
 * 直接映射 biz_demand 表，仅查询不写入
 */
@Mapper
public interface BizDemandOrderMapper extends BaseMapper<Map<String, Object>> {

    @Select("SELECT id, demand_no, tenant_id, goods_type, start_address, end_address, " +
            "start_lng_lat, end_lng_lat, budget_amount, quantity, status " +
            "FROM biz_demand WHERE id = #{id} AND del_flag = 0")
    Map<String, Object> selectDemandById(Long id);
}
