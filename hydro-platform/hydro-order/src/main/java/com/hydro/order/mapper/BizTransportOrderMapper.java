package com.hydro.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hydro.order.entity.BizTransportOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BizTransportOrderMapper extends BaseMapper<BizTransportOrder> {

    @Select("SELECT real_name FROM sys_user WHERE id = #{id}")
    String lookupDriverName(@Param("id") Long userId);

    @Select("SELECT plate_no FROM biz_vehicle WHERE id = #{id}")
    String lookupPlateNo(@Param("id") Long vehicleId);
}
