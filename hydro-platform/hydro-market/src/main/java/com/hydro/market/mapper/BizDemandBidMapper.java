package com.hydro.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hydro.market.entity.BizDemandBid;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BizDemandBidMapper extends BaseMapper<BizDemandBid> {

    /**
     * 原子批量拒绝同一需求的其他待确认报价（一行 SQL 完成）
     */
    @Update("UPDATE biz_demand_bid SET status = 2, update_time = NOW() WHERE demand_id = #{demandId} AND status = 0 AND id != #{excludeBidId}")
    int rejectOtherBids(@Param("demandId") Long demandId, @Param("excludeBidId") Long excludeBidId);

    /**
     * 带行锁查询报价，防止并发接受同一需求的多个报价
     */
    @Select("SELECT * FROM biz_demand_bid WHERE id = #{id} FOR UPDATE")
    BizDemandBid selectByIdForUpdate(@Param("id") Long id);
}
