package com.example.restapistarter.example.user.dao;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.restapistarter.example.user.model.domain.UserDO;

public interface UserDao extends IService<UserDO> {

    boolean existsUsernameIncludingDeleted(String username, Long excludeId);
}
