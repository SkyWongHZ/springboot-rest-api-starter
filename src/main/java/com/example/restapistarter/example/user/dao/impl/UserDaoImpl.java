package com.example.restapistarter.example.user.dao.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.restapistarter.example.user.dao.UserDao;
import com.example.restapistarter.example.user.mapper.UserMapper;
import com.example.restapistarter.example.user.model.domain.UserDO;
import org.springframework.stereotype.Repository;

@Repository
public class UserDaoImpl extends ServiceImpl<UserMapper, UserDO> implements UserDao {

    @Override
    public boolean existsUsernameIncludingDeleted(String username, Long excludeId) {
        return baseMapper.countByUsernameIncludingDeleted(username, excludeId) > 0;
    }
}
