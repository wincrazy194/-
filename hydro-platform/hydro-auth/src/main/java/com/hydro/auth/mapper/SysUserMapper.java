package com.hydro.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hydro.auth.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
