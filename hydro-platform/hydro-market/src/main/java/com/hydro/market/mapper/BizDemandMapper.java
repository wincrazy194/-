package com.hydro.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hydro.market.entity.BizDemand;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BizDemandMapper extends BaseMapper<BizDemand> {

    /**
     * 行锁查询需求（FOR UPDATE），防止 TOCTOU：读状态→插报价之间的竞态
     */
    @Select("SELECT * FROM biz_demand WHERE id = #{id} FOR UPDATE")
    BizDemand selectByIdForUpdate(@Param("id") Long id);

    /**
     * 原子更新需求状态为已中标，仅当 status=0 时生效
     * 利用数据库行锁防止并发竞标超卖
     */
    @Update("UPDATE biz_demand SET status = 1, update_time = NOW() WHERE id = #{id} AND status = 0")
    int lockAndBid(@Param("id") Long id);

    /**
     * 确认中标后更新需求状态为已达成，仅当 status=1(选标中)时生效
     */
    @Update("UPDATE biz_demand SET status = 2, update_time = NOW() WHERE id = #{id} AND status = 1")
    int updateStatusToBidding(@Param("id") Long id);

    /**
     * 草稿发布：仅当 status=-1(草稿) 时转为公开
     */
    @Update("UPDATE biz_demand SET status = 0, update_time = NOW() WHERE id = #{id} AND status = -1")
    int publishDraft(@Param("id") Long id);

    /**
     * 撤回需求：仅当 status=0(公开) 时退回草稿
     */
    @Update("UPDATE biz_demand SET status = -1, update_time = NOW() WHERE id = #{id} AND status = 0")
    int withdrawToDraft(@Param("id") Long id);
}
