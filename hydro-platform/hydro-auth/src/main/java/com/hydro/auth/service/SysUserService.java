package com.hydro.auth.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.auth.entity.SysUser;

public interface SysUserService extends IService<SysUser> {
    String login(String username, String password);
    void logout(String token);
}
